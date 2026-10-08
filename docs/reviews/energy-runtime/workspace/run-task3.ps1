param([string]$Name, [string[]]$GradleArgs)
$env:JAVA_HOME='E:/codex/.tools/java/jdk-25.0.2'
$env:PATH="$env:JAVA_HOME/bin;$env:PATH"
$env:JAVA_TOOL_OPTIONS='-Xms8m -Xmx64m -XX:+UseSerialGC'
$evidenceRoot=Join-Path $PSScriptRoot 'evidence/task-3'
New-Item -ItemType Directory -Force "$evidenceRoot/$Name" | Out-Null
@("cwd=$((Get-Location).Path)","JAVA_HOME=$env:JAVA_HOME","JAVA_TOOL_OPTIONS=$env:JAVA_TOOL_OPTIONS","command=./gradlew.bat $($GradleArgs -join ' ')") | Set-Content "$evidenceRoot/$Name/command-environment.txt"
& ./gradlew.bat @GradleArgs *> "$evidenceRoot/$Name/log.txt"
$runExit=$LASTEXITCODE
"exit=$runExit" | Set-Content "$evidenceRoot/$Name/exit.txt"
if (Test-Path build/test-results/test) { Copy-Item build/test-results/test "$evidenceRoot/$Name/xml" -Recurse -Force }
Get-Content "$evidenceRoot/$Name/log.txt" -Tail 50
"RECORDED_EXIT=$runExit"
exit $runExit
