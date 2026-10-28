param(
  [Parameter(Mandatory=$true)][string]$Name,
  [Parameter(Mandatory=$true)][string[]]$GradleArgs
)
$ErrorActionPreference='Stop'
$root='E:/codex/Psi-1.7.10'
$ev=Join-Path $root ".superpowers/sdd/2026-10-08-psi-legacy-damage-hook/evidence/$Name"
if (Test-Path -LiteralPath $ev) { throw "Evidence already exists: $ev" }
New-Item -ItemType Directory -Path $ev | Out-Null
$env:PSI_DAMAGE_EVIDENCE=$ev
$env:JAVA_HOME='E:/codex/.tools/java/jdk-25.0.2'
$env:PATH="$env:JAVA_HOME/bin;$env:PATH"
$env:JAVA_TOOL_OPTIONS='-Xms8m -Xmx64m -XX:+UseSerialGC'
@(
  "cwd=$root"
  "JAVA_HOME=$env:JAVA_HOME"
  "PATH=$env:PATH"
  "JAVA_TOOL_OPTIONS=$env:JAVA_TOOL_OPTIONS"
  "command=./gradlew.bat $($GradleArgs -join ' ') --offline --no-daemon --max-workers=1"
) | Set-Content "$ev/command.txt"
Copy-Item "$root/src" "$ev/source-before" -Recurse
Copy-Item "$root/gradle.properties","$root/gradle.lockfile","$root/build.gradle.kts","$root/settings.gradle.kts","$root/gradle/verification-metadata.xml" $ev
if (Test-Path "$root/config") { Copy-Item "$root/config" "$ev/config" -Recurse }
& "$root/gradlew.bat" @GradleArgs --offline --no-daemon --max-workers=1 *> "$ev/output.log"
$result=$LASTEXITCODE
"PSI_DAMAGE_EVIDENCE=$env:PSI_DAMAGE_EVIDENCE" | Add-Content "$ev/command.txt"
"exit=$result" | Add-Content "$ev/command.txt"
Copy-Item "$root/src" "$ev/source-after" -Recurse
if (Test-Path "$root/build/test-results/test") { Copy-Item "$root/build/test-results/test" "$ev/xml" -Recurse }
if (Test-Path "$root/.mixin.out/class/net/minecraft/entity/player/EntityPlayer.class") {
  Copy-Item "$root/.mixin.out/class/net/minecraft/entity/player/EntityPlayer.class" "$ev/EntityPlayer.transformed.class"
  & "$env:JAVA_HOME/bin/javap.exe" -c -p "$ev/EntityPlayer.transformed.class" > "$ev/EntityPlayer.transformed.javap.txt"
  Get-FileHash "$ev/EntityPlayer.transformed.class" | Format-List | Out-File "$ev/binary-hash.txt"
}
if (Test-Path "$root/build/tmp/mixins") { Copy-Item "$root/build/tmp/mixins" "$ev/generated-mixin-assets" -Recurse }
Get-Content "$ev/output.log" -Tail 24
exit $result

