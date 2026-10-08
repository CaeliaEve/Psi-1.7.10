param([string]$Name,[string[]]$Tasks)
$env:JAVA_HOME='E:/codex/.tools/java/jdk-25.0.2'
$env:PATH="$env:JAVA_HOME/bin;$env:PATH"
$env:JAVA_TOOL_OPTIONS='-Xms8m -Xmx64m -XX:+UseSerialGC'
$prefix=".superpowers/sdd/2026-10-08-psi-legacy-player-binding/evidence/$Name"
& ./gradlew.bat @Tasks --offline --no-daemon --max-workers=1 *> "$prefix.log"
$nativeExit=$LASTEXITCODE
$nativeExit | Set-Content "$prefix.exit"
if ($Tasks -contains 'test') { Copy-Item build/test-results/test "$prefix-xml" -Recurse }
Get-Content "$prefix.log"
exit $nativeExit
