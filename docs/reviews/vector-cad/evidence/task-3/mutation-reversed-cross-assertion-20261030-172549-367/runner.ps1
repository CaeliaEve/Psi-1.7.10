param(
    [Parameter(Mandatory = $true)][string]$Name,
    [Parameter(Mandatory = $true)][string[]]$GradleArgs,
    [string]$Base = 'afa4b256cb0b9d12444e8b6d5a3c5237ed392dbe'
)
$ErrorActionPreference = 'Stop'
$workspace = (Resolve-Path 'E:/codex/Psi-1.7.10').Path
if ((Get-Location).Path -ne $workspace) { throw 'Run from the task workspace' }
$runDirectory = Join-Path $PSScriptRoot ("evidence/task-3/" + $Name + "-" + (Get-Date -Format 'yyyyMMdd-HHmmss-fff'))
New-Item -ItemType Directory -Path $runDirectory | Out-Null
$base | Set-Content (Join-Path $runDirectory 'BASE.txt')
$changed = @(& git diff --name-only $base -- src build.gradle.kts settings.gradle.kts gradle.properties gradle.lockfile dependencies.gradle)
$changed += @(& git ls-files --others --exclude-standard -- src)
$changed = @($changed | Sort-Object -Unique)
foreach ($relative in $changed) {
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
& ./gradlew.bat @GradleArgs *> (Join-Path $runDirectory 'output.txt')
$runExit = $LASTEXITCODE
"exit=$runExit" | Set-Content (Join-Path $runDirectory 'exit.txt')
if (Test-Path -LiteralPath $testResults) {
    Copy-Item -LiteralPath $testResults -Destination (Join-Path $runDirectory 'xml') -Recurse
}
Get-Content (Join-Path $runDirectory 'output.txt') -Tail 65
"EVIDENCE=$runDirectory"
"RECORDED_EXIT=$runExit"
exit $runExit

