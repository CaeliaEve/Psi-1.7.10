param(
    [Parameter(Mandatory = $true)][ValidateSet('clean', 'full')][string]$Stage,
    [ValidatePattern('^[a-z0-9-]*$')][string]$EvidencePrefix = ''
)
$ErrorActionPreference = 'Stop'
$taskRoot = (Resolve-Path 'E:/codex/Psi-1.7.10').Path
if ((Get-Location).Path -ne $taskRoot) { throw 'Run from the intended project' }
$runDirectory = Join-Path $PSScriptRoot ("evidence/controller/" + $EvidencePrefix + $Stage)
if (Test-Path -LiteralPath $runDirectory) { throw "Evidence already exists: $runDirectory" }
New-Item -ItemType Directory -Path $runDirectory | Out-Null
$verificationHead = (& git rev-parse HEAD)
$verificationHead | Set-Content (Join-Path $runDirectory 'HEAD.txt')
$stageBaseline = '1131a406987aa13743c43546a8f9d6e56d572ee8'
$stageBaseline | Set-Content (Join-Path $runDirectory 'BASE.txt')
& git status --porcelain | Set-Content (Join-Path $runDirectory 'status.txt')
$changed = @(& git diff --name-only $stageBaseline -- src build.gradle.kts settings.gradle.kts gradle.properties gradle.lockfile dependencies.gradle gradle/verification-metadata.xml)
$changed += @(& git ls-files --others --exclude-standard -- src)
$changed = @($changed | Sort-Object -Unique)
foreach ($relative in $changed) {
    $source = Join-Path $taskRoot $relative
    if (Test-Path -LiteralPath $source -PathType Leaf) {
        $destination = Join-Path $runDirectory ("snapshot/" + $relative)
        New-Item -ItemType Directory -Force -Path (Split-Path $destination) | Out-Null
        Copy-Item -LiteralPath $source -Destination $destination
    }
}
$changed | Set-Content (Join-Path $runDirectory 'changed-files.txt')
$productionOutputs = @(
    'build/classes/java/main',
    'build/classes/java/legacyForgeFixtures',
    'build/tmp/downgradeMainClasses/main',
    'build/libs'
)
$env:JAVA_HOME = 'E:/codex/.tools/java/jdk-25.0.2'
$env:PATH = "$env:JAVA_HOME/bin;$env:PATH"
$env:JAVA_TOOL_OPTIONS = '-Xms8m -Xmx64m -XX:+UseSerialGC'
$env:PSI_DAMAGE_EVIDENCE = $runDirectory
if ($Stage -eq 'clean') {
    $gradleArguments = @('spotlessApply', 'clean', '--offline', '--no-daemon', '--max-workers=1')
} else {
    foreach ($relative in $productionOutputs) {
        if (Test-Path -LiteralPath (Join-Path $taskRoot $relative)) {
            throw "Production output must be absent before full verification: $relative"
        }
    }
    $productionOutputs | Set-Content (Join-Path $runDirectory 'absent-before-full.txt')
    $gradleArguments = @('test', '--rerun', 'build', '--offline', '--no-daemon', '--max-workers=1')
}
@(
    "cwd=$taskRoot",
    "JAVA_HOME=$env:JAVA_HOME",
    "JAVA_TOOL_OPTIONS=$env:JAVA_TOOL_OPTIONS",
    "PATH=$env:PATH",
    "PSI_DAMAGE_EVIDENCE=$env:PSI_DAMAGE_EVIDENCE",
    "command=./gradlew.bat $($gradleArguments -join ' ')",
    "started=$((Get-Date).ToString('o'))",
    "head=$verificationHead"
) | Set-Content (Join-Path $runDirectory 'command-environment.txt')
Copy-Item -LiteralPath $PSCommandPath -Destination (Join-Path $runDirectory 'runner.ps1')
& ./gradlew.bat @gradleArguments *> (Join-Path $runDirectory 'output.txt')
$verificationExit = $LASTEXITCODE
"exit=$verificationExit" | Set-Content (Join-Path $runDirectory 'exit.txt')
if ($Stage -eq 'clean' -and $verificationExit -eq 0) {
    $absence = [ordered]@{}
    foreach ($relative in $productionOutputs) {
        $absence[$relative] = -not (Test-Path -LiteralPath (Join-Path $taskRoot $relative))
        if (-not $absence[$relative]) { throw "Clean left production output: $relative" }
    }
    $absence | ConvertTo-Json | Set-Content (Join-Path $runDirectory 'absent-after-clean.json')
} elseif ($Stage -eq 'full') {
    $results = Join-Path $taskRoot 'build/test-results/test'
    if (Test-Path -LiteralPath $results) {
        Copy-Item -LiteralPath $results -Destination (Join-Path $runDirectory 'xml') -Recurse
    }
    if ($verificationExit -eq 0) {
        $runtimeJar = Join-Path $taskRoot 'build/libs/psi-1.7.10-0.1.0-foundation.jar'
        Copy-Item -LiteralPath $runtimeJar -Destination (Join-Path $runDirectory 'psi-1.7.10-0.1.0-foundation.jar')
    }
}
Get-Content (Join-Path $runDirectory 'output.txt') -Tail 60
"EVIDENCE=$runDirectory"
"RECORDED_EXIT=$verificationExit"
exit $verificationExit
