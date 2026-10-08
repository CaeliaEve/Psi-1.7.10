$ErrorActionPreference='Stop'
$record=$PSScriptRoot
$results=@(Get-ChildItem $record -Filter '*.xml' | ForEach-Object {
    [xml]$parsedSuite=Get-Content $_.FullName
    [pscustomobject]@{
        name=$parsedSuite.testsuite.name
        tests=[int]$parsedSuite.testsuite.tests
        failures=[int]$parsedSuite.testsuite.failures
        errors=[int]$parsedSuite.testsuite.errors
        skipped=[int]$parsedSuite.testsuite.skipped
    }
})
$before=Get-Content "$record/../task-2-diagnosis/baseline-counts.json" | ConvertFrom-Json
foreach($priorSuite in $before){
    $after=@($results | Where-Object name -EQ $priorSuite.name)
    if($after.Count -ne 1 -or $after[0].tests -ne $priorSuite.tests){
        throw "Suite/count mismatch: $($priorSuite.name)"
    }
}
$summary=[pscustomobject]@{
    suites=$results.Count
    tests=($results | Measure-Object tests -Sum).Sum
    failures=($results | Measure-Object failures -Sum).Sum
    errors=($results | Measure-Object errors -Sum).Sum
    skipped=($results | Measure-Object skipped -Sum).Sum
    baselineSuites=$before.Count
    baselineTests=($before | Measure-Object tests -Sum).Sum
    allBaselineCountsRetained=$true
    results=$results
}
if($summary.failures -ne 0 -or $summary.errors -ne 0 -or $summary.skipped -ne 0){ throw 'Full test XML is not GREEN' }
$summary | ConvertTo-Json -Depth 5 | Set-Content "$record/summary.json"
"suites=$($summary.suites) tests=$($summary.tests) failures=$($summary.failures) errors=$($summary.errors) skipped=$($summary.skipped); preserved baseline=$($summary.baselineSuites) suites/$($summary.baselineTests) tests"
