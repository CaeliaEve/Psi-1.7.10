$ErrorActionPreference = 'Stop'
$taskBase = 'afa4b256cb0b9d12444e8b6d5a3c5237ed392dbe'
$fullRun = Join-Path $PSScriptRoot 'evidence/task-3/full-test-build-20261030-173112-360'
$baselineXml = Join-Path $PSScriptRoot 'evidence/task-2/full-test-build-20261030-165322-478/xml'
$suites = @(Get-ChildItem "$fullRun/xml" -Filter 'TEST-*.xml')
$totals = @{ tests=0; failures=0; errors=0; skipped=0 }
$currentNames = @($suites | ForEach-Object { [xml]$xml=Get-Content -Raw -LiteralPath $_.FullName; foreach($key in @('tests','failures','errors','skipped')){$totals[$key]+=[int]$xml.testsuite.$key}; $xml.testsuite.testcase | ForEach-Object {"$($_.classname)::$($_.name)"} })
$priorNames = @(Get-ChildItem $baselineXml -Filter 'TEST-*.xml' | ForEach-Object {[xml]$xml=Get-Content -Raw -LiteralPath $_.FullName; $xml.testsuite.testcase | ForEach-Object {"$($_.classname)::$($_.name)"}})
$missing = @(Compare-Object $priorNames $currentNames | Where-Object SideIndicator -eq '<=')
"suites=$($suites.Count) tests=$($totals.tests) failures=$($totals.failures) errors=$($totals.errors) skipped=$($totals.skipped) prior=$($priorNames.Count) missing=$($missing.Count)"
if($suites.Count -ne 27 -or $totals.tests -ne 204 -or $totals.failures -ne 0 -or $totals.errors -ne 0 -or $totals.skipped -ne 0 -or $priorNames.Count -ne 193 -or $missing.Count -ne 0){throw 'Unexpected full-run test result'}
$currentNames | Where-Object {$_ -notin $priorNames}
$expectedSources = @('src/main/java/vazkii/psi/common/spell/SpellRuntimeException.java','src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java','src/main/java/vazkii/psi/common/spell/base/VectorSpellPieces.java','src/test/java/vazkii/psi/common/spell/VectorSpellPiecesTest.java') | Sort-Object
$changedSources = @(@(& git diff --name-only $taskBase -- src) + @(& git ls-files --others --exclude-standard -- src) | Sort-Object -Unique)
if(@(Compare-Object $expectedSources $changedSources).Count -ne 0){throw 'Unexpected source scope'}
"changed sources: $($changedSources -join ', ')"
foreach($source in $expectedSources){
    $now=(Get-FileHash -Algorithm SHA256 -LiteralPath $source).Hash
    $snapshot=(Get-FileHash -Algorithm SHA256 -LiteralPath (Join-Path $fullRun "snapshot/$source")).Hash
    if($now -ne $snapshot){throw "Full snapshot differs: $source"}
    "snapshot matches $source sha256=$now"
}
$protected = @(& git diff --name-only $taskBase -- build.gradle.kts settings.gradle.kts gradle.properties gradle gradle.lockfile src/main/resources src/main/java/vazkii/psi/api/internal)
if($protected.Count -ne 0){throw 'Protected build/resource/math scope changed'}
'protected build/platform/lock/verification/resources/math diff: empty'
$classes = @(Get-ChildItem build/tmp/downgradeMainClasses/main -Filter '*.class' -Recurse | Where-Object {$_.FullName -notmatch '[\\/]META-INF[\\/]'})
foreach($class in $classes){
    $bytes=[IO.File]::ReadAllBytes($class.FullName)
    $major=[int]$bytes[6]*256+$bytes[7]
    if($major -ne 52){throw "Wrong base major: $($class.FullName)=$major"}
    if($class.FullName -match '[\\/]vazkii[\\/]psi[\\/](common|api)[\\/]' -or $class.Name -eq 'Psi.class'){
        $text=[Text.Encoding]::UTF8.GetString($bytes)
        if($text -match 'net/minecraft/client/|org/lwjgl/|GLStateManager|GLSM'){throw "Client reference: $($class.FullName)"}
    }
}
"base runtime classes=$($classes.Count), all major52, common/API/entry direct client/LWJGL/GLSM references=0"
foreach($doc in @('README.md','docs/vector-cad-validation.md','docs/progress.md','docs/parity-status.md')){
    $destination = Join-Path $fullRun "documentation-snapshot/$doc"
    New-Item -ItemType Directory -Force -Path (Split-Path $destination) | Out-Null
    Copy-Item -LiteralPath $doc -Destination $destination
}
& git diff --check
if($LASTEXITCODE -ne 0){throw 'git diff check failed'}
'git diff --check exit=0'
& git status --short
'controller-owned 90cb389 plan correction lies in BASE..HEAD; this implementation leaves it unchanged'
'pending: controller independent clean/full/artifact and whole-stage review; no game/client/server/Angelica launch claim'
