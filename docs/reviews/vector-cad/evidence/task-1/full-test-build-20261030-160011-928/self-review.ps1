$ErrorActionPreference = 'Stop'
$workspace = (Resolve-Path 'E:/codex/Psi-1.7.10').Path
$base = '2e4026f4680431e6dd26081d60068ff5f29f3247'
$changed = @(& git diff --name-only $base -- src)
$changed += @(& git ls-files --others --exclude-standard -- src)
$changed = @($changed | Sort-Object -Unique)
$expected = @('src/main/java/vazkii/psi/api/internal/Quat.java','src/main/java/vazkii/psi/api/internal/Vector3.java','src/test/java/vazkii/psi/api/internal/QuatTest.java','src/test/java/vazkii/psi/api/internal/Vector3Test.java','src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java','src/test/java/vazkii/psi/common/legacy/player/LegacyVectorAdapterScenarios.java','src/test/java/vazkii/psi/common/legacy/player/VectorMinecraftAdapterTest.java')
if (Compare-Object $expected $changed) { throw 'Unexpected source changes' }
'CHANGED_SOURCES=7 expected only'
$changed
foreach ($name in @('Vector3','Quat')) {
    $path = Join-Path $workspace "build/tmp/downgradeMainClasses/main/vazkii/psi/api/internal/$name.class"
    $bytes = [System.IO.File]::ReadAllBytes($path)
    $major = [int]$bytes[6] * 256 + [int]$bytes[7]
    if ($major -ne 52) { throw "Invalid class major: $name $major" }
    $constantPool = [System.Text.Encoding]::UTF8.GetString($bytes)
    if ($constantPool -match 'net/minecraft/client|org/lwjgl|com/gtnewhorizons/angelica/glsm') { throw "Client reference: $name" }
    "$name major=$major no-client-LWJGL-GLSM-reference"
}
$xmlPath = Join-Path $PSScriptRoot 'xml'
$suites = @(Get-ChildItem $xmlPath -Filter '*.xml' | ForEach-Object { ([xml](Get-Content -Raw $_.FullName)).testsuite })
$tests = ($suites | Measure-Object tests -Sum).Sum
$failures = ($suites | Measure-Object failures -Sum).Sum
$errors = ($suites | Measure-Object errors -Sum).Sum
$skipped = ($suites | Measure-Object skipped -Sum).Sum
"TESTS=$tests FAILURES=$failures ERRORS=$errors SKIPPED=$skipped SUITES=$($suites.Count)"
if ($tests -ne 191 -or $failures -ne 0 -or $errors -ne 0 -or $skipped -ne 0) { throw 'Unexpected complete regression result' }
& git diff --check
if ($LASTEXITCODE -ne 0) { throw 'git diff --check failed' }
'git diff --check exit=0'
'BUILD_PLATFORM_LOCK_DIFF:'
& git diff --name-only $base -- build.gradle.kts settings.gradle.kts gradle.properties gradle.lockfile gradle
if ($LASTEXITCODE -ne 0) { throw 'git build diff failed' }
'BASELINE_ROUTER_DIFF:'
& git diff $base -- src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
'REVIEW_EXIT=0'
