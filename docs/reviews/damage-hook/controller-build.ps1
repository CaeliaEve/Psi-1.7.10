param([ValidateSet('clean','full')][string]$Phase)
$ErrorActionPreference='Stop'
$projectPath='E:/codex/Psi-1.7.10'
$recordPath=Join-Path $projectPath ".superpowers/sdd/2026-10-08-psi-legacy-damage-hook/evidence/controller/$Phase"
New-Item -ItemType Directory -Path $recordPath -Force | Out-Null
Set-Location -LiteralPath $projectPath
$env:JAVA_HOME='E:/codex/.tools/java/jdk-25.0.2'
$env:PATH="$env:JAVA_HOME/bin;$env:PATH"
$env:JAVA_TOOL_OPTIONS='-Xms8m -Xmx64m -XX:+UseSerialGC'
$gradleArgs=if ($Phase -eq 'clean') { @('spotlessApply','clean') } else { @('test','--rerun','build') }
$gradleArgs+=@('--offline','--no-daemon','--max-workers=1')
$environmentRecord=@{
    phase=$Phase
    head=(& git rev-parse HEAD)
    utc=[DateTime]::UtcNow.ToString('o')
    java_home=$env:JAVA_HOME
    java_tool_options=$env:JAVA_TOOL_OPTIONS
    command='./gradlew.bat '+($gradleArgs -join ' ')
}
$environmentRecord | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $recordPath 'command.json')
$ErrorActionPreference='Continue'
& ./gradlew.bat @gradleArgs 2>&1 | Out-File -LiteralPath (Join-Path $recordPath 'output.log') -Encoding utf8
$gradleExit=$LASTEXITCODE
$ErrorActionPreference='Stop'
[IO.File]::WriteAllText((Join-Path $recordPath 'exit.txt'),"$gradleExit`n",[Text.UTF8Encoding]::new($false))
Get-Content -LiteralPath (Join-Path $recordPath 'output.log') -Tail 35
if ($gradleExit -ne 0) { exit $gradleExit }
if ($Phase -eq 'clean') {
    $absence=@()
    foreach ($relative in @('build/classes/java/main','build/tmp/downgradeMainClasses/main','build/classes/java/legacyForgeFixtures','build/libs/psi-1.7.10-0.1.0-foundation.jar')) {
        $exists=Test-Path -LiteralPath (Join-Path $projectPath $relative)
        $absence+=@{path=$relative;exists=$exists}
    }
    $absence | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $recordPath 'outputs-after-clean.json')
    if (@($absence | Where-Object { $_.exists }).Count -ne 0) { throw 'Production outputs still exist after clean' }
    'Verified production, downgrade, fixture and artifact outputs absent after clean.'
} else {
    Copy-Item -LiteralPath 'build/test-results/test' -Destination (Join-Path $recordPath 'xml') -Recurse
}
