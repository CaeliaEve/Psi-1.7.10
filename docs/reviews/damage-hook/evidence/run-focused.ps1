param([Parameter(Mandatory=$true)][string]$Name)
$ErrorActionPreference = 'Stop'
$root = 'E:/codex/Psi-1.7.10'
$ev = Join-Path $root ".superpowers/sdd/2026-10-08-psi-legacy-damage-hook/evidence/$Name"
if (Test-Path -LiteralPath $ev) { throw "Evidence already exists: $ev" }
New-Item -ItemType Directory -Path $ev | Out-Null
$files = @(
  'gradle.properties', 'gradle.lockfile', 'gradle/verification-metadata.xml', 'build.gradle.kts',
  'src/main/resources/mixins.psi.json',
  'src/main/java/vazkii/psi/mixins/EntityPlayerDamageMixin.java',
  'src/main/java/vazkii/psi/common/legacy/player/PsiDamageHook.java',
  'src/main/java/vazkii/psi/common/legacy/loading/PsiEarlyMixinLoader.java',
  'src/test/java/vazkii/psi/common/legacy/player/LegacyDamageHookBootstrap.java',
  'src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java',
  'src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java',
  'src/test/java/vazkii/psi/common/legacy/player/PsiDamageHookTest.java',
  'src/test/java/vazkii/psi/common/legacy/player/LegacyDamageHookScenarios.java'
)
foreach ($file in $files) { Copy-Item -LiteralPath (Join-Path $root $file) -Destination $ev }
Copy-Item -LiteralPath "$root/src" -Destination "$ev/source" -Recurse
if (Test-Path "$root/config") { Copy-Item -LiteralPath "$root/config" -Destination "$ev/config" -Recurse }
$env:PSI_DAMAGE_EVIDENCE=$ev
$env:JAVA_HOME='E:/codex/.tools/java/jdk-25.0.2'
$env:PATH="$env:JAVA_HOME/bin;$env:PATH"
$env:JAVA_TOOL_OPTIONS='-Xms8m -Xmx64m -XX:+UseSerialGC'
@('JAVA_HOME='+$env:JAVA_HOME,'JAVA_TOOL_OPTIONS='+$env:JAVA_TOOL_OPTIONS,
  'command=./gradlew.bat test --tests ''*PsiDamageHookTest'' --rerun --offline --no-daemon --max-workers=1') | Set-Content -LiteralPath "$ev/command.txt"
& "$root/gradlew.bat" test --tests '*PsiDamageHookTest' --rerun --offline --no-daemon --max-workers=1 *> "$ev/output.log"
$result=$LASTEXITCODE
"PATH=$env:PATH" | Add-Content "$ev/command.txt"
$mapping = Get-ChildItem "$env:USERPROFILE/.gradle/caches/minecraft/net/minecraftforge/forge/1.7.10-10.13.4.1614-1.7.10/unpacked/srgs/srg-mcp.srg"
Copy-Item -LiteralPath $mapping.FullName -Destination $ev
if (Test-Path "$root/.mixin.out/class/net/minecraft/entity/player/EntityPlayer.class") {
 Copy-Item "$root/.mixin.out/class/net/minecraft/entity/player/EntityPlayer.class" "$ev/EntityPlayer.transformed.class"
 & "$env:JAVA_HOME/bin/javap.exe" -c -p "$ev/EntityPlayer.transformed.class" > "$ev/EntityPlayer.transformed.javap.txt"
 Get-FileHash "$ev/EntityPlayer.transformed.class" | Format-List | Out-File "$ev/binary-hash.txt"
}
"PSI_DAMAGE_EVIDENCE=$env:PSI_DAMAGE_EVIDENCE" | Add-Content "$ev/command.txt"
"exit=$result" | Add-Content -LiteralPath "$ev/command.txt"
$xml = Join-Path $root 'build/test-results/test/TEST-vazkii.psi.common.legacy.player.PsiDamageHookTest.xml'
if (Test-Path -LiteralPath $xml) { Copy-Item -LiteralPath $xml -Destination $ev }
Get-ChildItem "$root/build/test-results/test" -Filter 'TEST-*PsiDamageHookTest.xml' | Copy-Item -Destination $ev
Get-Content -LiteralPath "$ev/output.log" -Tail 30
exit $result




