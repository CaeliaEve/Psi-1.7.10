param(
    [Parameter(Mandatory = $true)][string]$Name,
    [Parameter(Mandatory = $true)][string[]]$GradleArgs,
    [string]$Base = '8ef792e9ff0d738269a799ccebf8a7d0eab4a83c'
)
$ErrorActionPreference = 'Stop'
$workspace = (Resolve-Path 'E:/codex/Psi-1.7.10').Path
if ((Get-Location).Path -ne $workspace) { throw 'Run from the fix workspace' }
$runDirectory = Join-Path $PSScriptRoot ("evidence/whole-stage-fix/" + $Name + "-" + (Get-Date -Format 'yyyyMMdd-HHmmss-fff'))
New-Item -ItemType Directory -Path $runDirectory | Out-Null
$Base | Set-Content (Join-Path $runDirectory 'BASE.txt')
& git rev-parse HEAD | Set-Content (Join-Path $runDirectory 'HEAD.txt')
& git diff $Base -- src build.gradle.kts settings.gradle.kts gradle.properties gradle.lockfile dependencies.gradle | Set-Content (Join-Path $runDirectory 'source.diff')
$changed = @(& git diff --name-only $Base -- src build.gradle.kts settings.gradle.kts gradle.properties gradle.lockfile dependencies.gradle)
$changed += @(& git ls-files --others --exclude-standard -- src)
$changed = @($changed | Sort-Object -Unique)
foreach ($relative in @($changed + 'build.gradle.kts' | Sort-Object -Unique)) {
    $source = Join-Path $workspace $relative
    if (Test-Path -LiteralPath $source -PathType Leaf) {
        $destination = Join-Path $runDirectory ("snapshot/" + $relative)
        New-Item -ItemType Directory -Force -Path (Split-Path $destination) | Out-Null
        Copy-Item -LiteralPath $source -Destination $destination
    }
}
$changed | Set-Content (Join-Path $runDirectory 'changed-files.txt')
Copy-Item -LiteralPath $PSCommandPath -Destination (Join-Path $runDirectory 'runner.ps1')
$testResults = Join-Path $workspace 'build/test-results/test'
if (Test-Path -LiteralPath $testResults) {
    $resolvedResults = (Resolve-Path -LiteralPath $testResults).Path
    if ($resolvedResults -ne (Join-Path $workspace 'build/test-results/test')) {
        throw 'Unexpected test result directory'
    }
    Remove-Item -LiteralPath $resolvedResults -Recurse -Force
}
$env:JAVA_HOME = 'E:/codex/.tools/java/jdk-25.0.2'
$env:PATH = "$env:JAVA_HOME/bin;$env:PATH"
$env:JAVA_TOOL_OPTIONS = '-Xms8m -Xmx64m -XX:+UseSerialGC'
$env:PSI_CAD_MEMORY_EVIDENCE = $runDirectory
@(
    "cwd=$workspace",
    "JAVA_HOME=$env:JAVA_HOME",
    "JAVA_TOOL_OPTIONS=$env:JAVA_TOOL_OPTIONS",
    "PATH=$env:PATH",
    "PSI_CAD_MEMORY_EVIDENCE=$env:PSI_CAD_MEMORY_EVIDENCE",
    "command=./gradlew.bat $($GradleArgs -join ' ')",
    "started=$((Get-Date).ToString('o'))"
) | Set-Content (Join-Path $runDirectory 'command-environment.txt')
& "$env:JAVA_HOME/bin/java.exe" -version *> (Join-Path $runDirectory 'java-version.txt')
& ./gradlew.bat @GradleArgs *> (Join-Path $runDirectory 'output.txt')
$runExit = $LASTEXITCODE
"exit=$runExit" | Set-Content (Join-Path $runDirectory 'exit.txt')
foreach ($relative in @($changed + 'build.gradle.kts' | Sort-Object -Unique)) {
    $source = Join-Path $workspace $relative
    if (Test-Path -LiteralPath $source -PathType Leaf) {
        $destination = Join-Path $runDirectory ("snapshot-after/" + $relative)
        New-Item -ItemType Directory -Force -Path (Split-Path $destination) | Out-Null
        Copy-Item -LiteralPath $source -Destination $destination
    }
}
if (Test-Path -LiteralPath $testResults) {
    Copy-Item -LiteralPath $testResults -Destination (Join-Path $runDirectory 'xml') -Recurse
}
foreach ($binaryRoot in @('build/classes/java/legacyForgeFixtures', 'build/classes/java/test', 'build/classes/java/main', 'build/tmp/downgradeMainClasses/main')) {
    $sourceRoot = Join-Path $workspace $binaryRoot
    if (!(Test-Path -LiteralPath $sourceRoot)) { continue }
    foreach ($binary in Get-ChildItem -LiteralPath (Join-Path $sourceRoot 'vazkii/psi/common/legacy/player') -File | Where-Object { $_.Name -match '^(LegacyCADMemoryScenarios|PsiCADMemoryTest|PsiPlayerGameplay)(\$.*)?\.class$' }) {
        $destination = Join-Path $runDirectory ("binaries/" + $binaryRoot + '/vazkii/psi/common/legacy/player/' + $binary.Name)
        New-Item -ItemType Directory -Force -Path (Split-Path $destination) | Out-Null
        Copy-Item -LiteralPath $binary.FullName -Destination $destination
    }
}
Get-ChildItem -LiteralPath (Join-Path $runDirectory 'snapshot') -File -Recurse |
    ForEach-Object { Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256 } |
    Select-Object Path, Hash | ConvertTo-Json | Set-Content (Join-Path $runDirectory 'snapshot-sha256.json')
Get-Content (Join-Path $runDirectory 'output.txt') -Tail 65
"EVIDENCE=$runDirectory"
"RECORDED_EXIT=$runExit"
exit $runExit
