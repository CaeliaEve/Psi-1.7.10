$ErrorActionPreference = 'Stop'
$vectorPath = Join-Path (Get-Location) 'src/main/java/vazkii/psi/common/spell/base/VectorSpellPieces.java'
$basicPath = Join-Path (Get-Location) 'src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java'
$vectorOriginal = [IO.File]::ReadAllText($vectorPath)
$basicOriginal = [IO.File]::ReadAllText($basicPath)
$mutations = @(
    @{Name='mutation-no-registration'; Path=$basicPath; Original=$basicOriginal; Old='        VectorSpellPieces.register(registry);'; New=''; Test='codecConstructFeedsRealDebugWithLiteralVectorOutput'},
    @{Name='mutation-mutates-input'; Path=$vectorPath; Original=$vectorOriginal; Old='vector(execution, VECTOR1).copy().add(vector(execution, VECTOR2))'; New='vector(execution, VECTOR1).add(vector(execution, VECTOR2))'; Test='allVectorTransformsPreserveInputsAndSeparateRepeatedResultObjects'},
    @{Name='mutation-reversed-cross'; Path=$vectorPath; Original=$vectorOriginal; Old='vector(execution, VECTOR1).copy().crossProduct(vector(execution, VECTOR2))'; New='vector(execution, VECTOR2).copy().crossProduct(vector(execution, VECTOR1))'; Test='allSourceOperatorsExecuteLiteralGraphsWithSourceTypesAndMetadata'},
    @{Name='mutation-degrees'; Path=$vectorPath; Original=$vectorOriginal; Old='.rotate(number(execution, ANGLE),'; New='.rotate(Math.toRadians(number(execution, ANGLE)),'; Test='rotationUsesRadiansAndNonUnitAxisWithoutMutatingEitherInput'},
    @{Name='mutation-omits-third-vector'; Path=$vectorPath; Original=$vectorOriginal; Old='            if (third != null) result.add(third);'; New=''; Test='allSourceOperatorsExecuteLiteralGraphsWithSourceTypesAndMetadata'},
    @{Name='mutation-missing-zero-guard'; Path=$vectorPath; Original=$vectorOriginal; Old='            if (divisor == 0) throw new SpellRuntimeException(SpellRuntimeException.DIVIDE_BY_ZERO);'; New=''; Test='bothSignedZeroDivisorsRaiseTheSourceRuntimeError'}
)
foreach ($mutation in $mutations) {
    if (-not $mutation.Original.Contains($mutation.Old)) { throw "Mutation source missing: $($mutation.Name)" }
    try {
        [IO.File]::WriteAllText($mutation.Path, $mutation.Original.Replace($mutation.Old, $mutation.New))
        & ./.superpowers/sdd/2026-10-28-psi-legacy-vector-cad/run-task-3.ps1 -Name ($mutation.Name + "-assertion") -GradleArgs @("test", "--tests", "*VectorSpellPiecesTest.$($mutation.Test)", "--rerun", "--offline", "--no-daemon", "--max-workers=1")
        if ($LASTEXITCODE -eq 0) { throw "Surviving mutation: $($mutation.Name)" }; $latest = Get-ChildItem "$PSScriptRoot/evidence/task-3" -Directory -Filter "$($mutation.Name)-assertion-*" | Sort-Object Name | Select-Object -Last 1; [xml]$xml = Get-Content -Raw "$($latest.FullName)/xml/TEST-vazkii.psi.common.spell.VectorSpellPiecesTest.xml"; if ($xml.testsuite.failures -ne 1 -or $xml.testsuite.errors -ne 0) { throw "Mutation must fail one assertion: $($mutation.Name)" }
    } finally {
        [IO.File]::WriteAllText($mutation.Path, $mutation.Original)
    }
}

