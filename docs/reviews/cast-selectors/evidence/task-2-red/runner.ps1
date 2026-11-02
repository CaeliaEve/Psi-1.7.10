param(
    [Parameter(Mandatory = $true)][ValidatePattern('^[a-z0-9-]+$')][string]$Name,
    [Parameter(Mandatory = $true)][ValidateSet('focused', 'format', 'clean', 'full')][string]$Mode,
    [string[]]$Tests = @()
)
$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path -LiteralPath 'E:/codex/Psi-1.7.10').Path
if ((Get-Location).Path -ne $projectRoot) { throw 'Run from the intended project' }
$stageRoot = [IO.Path]::GetFullPath($PSScriptRoot)
$runRoot = Join-Path $stageRoot "evidence/$Name"
if (Test-Path -LiteralPath $runRoot) { throw "Evidence already exists: $runRoot" }
$actualOutputs = @('build/classes/java/main', 'build/classes/java/legacyForgeFixtures', 'build/tmp/downgradeMainClasses/main', 'build/libs')
if ($Name -eq 'controller-full') {
    foreach ($relative in $actualOutputs) {
        if (Test-Path -LiteralPath (Join-Path $projectRoot $relative)) { throw "Expected absent output: $relative" }
    }
}
New-Item -ItemType Directory -Path $runRoot | Out-Null
'0a3426c3da9cac2abf3f089a99fd5a099997a8c5' | Set-Content -LiteralPath "$runRoot/BASE.txt"
& git rev-parse HEAD | Set-Content -LiteralPath "$runRoot/HEAD.txt"
& git status --porcelain | Set-Content -LiteralPath "$runRoot/status.txt"
$changed = @(& git diff --name-only '0a3426c3da9cac2abf3f089a99fd5a099997a8c5' -- src build.gradle.kts settings.gradle.kts gradle.properties gradle.lockfile dependencies.gradle gradle/verification-metadata.xml)
$changed += @(& git ls-files --others --exclude-standard -- src)
$changed = @($changed | Sort-Object -Unique)
foreach ($relative in $changed) {
    $source = Join-Path $projectRoot $relative
    if (Test-Path -LiteralPath $source -PathType Leaf) {
        $destination = Join-Path $runRoot "snapshot/$relative"
        New-Item -ItemType Directory -Force -Path (Split-Path $destination) | Out-Null
        Copy-Item -LiteralPath $source -Destination $destination
    }
}
$changed | Set-Content -LiteralPath "$runRoot/changed-files.txt"
if ($Name -eq 'controller-full') { $actualOutputs | Set-Content -LiteralPath "$runRoot/absent-before-full.txt" }
$env:JAVA_HOME = 'E:/codex/.tools/java/jdk-25.0.2'
$env:PATH = "$env:JAVA_HOME/bin;$env:PATH"
$env:JAVA_TOOL_OPTIONS = '-Xms8m -Xmx64m -XX:+UseSerialGC'
$env:PSI_DAMAGE_EVIDENCE = $runRoot
$gradleArguments = @(switch ($Mode) {
    'focused' {
        if ($Tests.Count -eq 0) { throw 'Focused mode needs test filters' }
        @('test')
        foreach ($testFilter in $Tests) { @('--tests', $testFilter) }
        @('--rerun')
    }
    'format' { @('spotlessApply') }
    'clean' { @('spotlessApply', 'clean') }
    'full' { @('test', '--rerun', 'build') }
})
$gradleArguments += @('--offline', '--no-daemon', '--max-workers=1')
@(
    "cwd=$projectRoot",
    "JAVA_HOME=$env:JAVA_HOME",
    "JAVA_TOOL_OPTIONS=$env:JAVA_TOOL_OPTIONS",
    "PATH=$env:PATH",
    "PSI_DAMAGE_EVIDENCE=$env:PSI_DAMAGE_EVIDENCE",
    "command=./gradlew.bat $($gradleArguments -join ' ')",
    "started=$((Get-Date).ToString('o'))"
) | Set-Content -LiteralPath "$runRoot/command-environment.txt"
Copy-Item -LiteralPath $PSCommandPath -Destination "$runRoot/runner.ps1"
& ./gradlew.bat @gradleArguments *> "$runRoot/output.txt"
$recordedExit = $LASTEXITCODE
"exit=$recordedExit" | Set-Content -LiteralPath "$runRoot/exit.txt"
if ($Mode -in @('focused', 'full')) {
    $results = Join-Path $projectRoot 'build/test-results/test'
    if (Test-Path -LiteralPath $results) { Copy-Item -LiteralPath $results -Destination "$runRoot/xml" -Recurse }
}
if ($Mode -eq 'clean' -and $recordedExit -eq 0) {
    $absence = [ordered]@{}
    foreach ($relative in $actualOutputs) {
        $absence[$relative] = -not (Test-Path -LiteralPath (Join-Path $projectRoot $relative))
        if (-not $absence[$relative]) { throw "Clean left output: $relative" }
    }
    $absence | ConvertTo-Json | Set-Content -LiteralPath "$runRoot/absent-after-clean.json"
}
if ($Mode -eq 'full' -and $recordedExit -eq 0) {
    Copy-Item -LiteralPath "$projectRoot/build/libs/psi-1.7.10-0.1.0-foundation.jar" -Destination "$runRoot/psi-1.7.10-0.1.0-foundation.jar"
}
$problems = Join-Path $projectRoot 'build/reports/problems/problems-report.html'
if ($Mode -in @('focused', 'full') -and (Test-Path -LiteralPath $problems)) {
    Copy-Item -LiteralPath $problems -Destination "$runRoot/problems-report.html"
}
$generatedPath = Join-Path $projectRoot '.mixin.out'
if (Test-Path -LiteralPath $generatedPath) {
    $resolvedSource = (Resolve-Path -LiteralPath $generatedPath).Path
    $resolvedTarget = [IO.Path]::GetFullPath("$runRoot/generated/.mixin.out")
    if ($resolvedSource -ne [IO.Path]::GetFullPath("$projectRoot/.mixin.out") -or
        -not $resolvedTarget.StartsWith($stageRoot + [IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase)) {
        throw 'Generated evidence path escaped intended workspace'
    }
    $records = @(Get-ChildItem -LiteralPath $resolvedSource -Recurse -File | ForEach-Object {
        [pscustomobject]@{ path = $_.FullName.Substring($resolvedSource.Length + 1); size = $_.Length; sha256 = (Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash }
    })
    New-Item -ItemType Directory -Path "$runRoot/generated" | Out-Null
    $records | ConvertTo-Json -Depth 5 | Set-Content -LiteralPath "$runRoot/generated/manifest.json"
    Move-Item -LiteralPath $resolvedSource -Destination $resolvedTarget
    foreach ($record in $records) {
        $preserved = Join-Path $resolvedTarget $record.path
        if ((Get-Item -LiteralPath $preserved).Length -ne $record.size -or
            (Get-FileHash -LiteralPath $preserved -Algorithm SHA256).Hash -ne $record.sha256) {
            throw 'Generated evidence move changed bytes'
        }
    }
}
Get-Content -LiteralPath "$runRoot/output.txt" -Tail 35
"EVIDENCE=$runRoot"
"RECORDED_EXIT=$recordedExit"
exit $recordedExit
