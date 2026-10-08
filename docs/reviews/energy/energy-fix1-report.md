# Energy fix 1 report

Status: DONE. Fix base: 78239071af53655de3e666da8f731323b744bfb9. Read both complete Minor findings in energy-review.md. This is the single authorized local cleanup wave, not a new behavior implementation.

## Exact change and handling of both Minor findings

Minor 1 fixed in src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java only: added independent direct test damageDeductionPreservesDoubleLiteralPromotion(), asserting the literal expected result 6 for damageDeduction(500, 500, 0.7F). Its comment names replacement of the double literal by float, which rounds this specific fixture to 7. The prior broader comment now claims only fractional truncation and the available-energy cap, as covered by its existing 75/100/1F and 5000/40/1.5F assertions. Comments describe fixture protection; the actual executed mutation is separately recorded below.

Minor 2 retained exactly as the review adjudicated: JDT 4.19.0 -> 4.19 recommendation and indentWithSpaces deprecation remain postponed to the existing toolchain maintenance gate in docs/compiler-validation.md:69. No build, locks, dependency verification, controller documents, or ledger changes. Existing writer/LWJGL maintenance deferral was not expanded or resolved.

Production damage formula was already correct at fix base. It was temporarily mutated only to demonstrate the new regression test, then restored from an exact byte snapshot of the clean fix-base checkout. No production change is delivered.

## Executed mutation regression evidence

All commands ran from E:/codex/Psi-1.7.10 with JAVA_HOME=E:/codex/.tools/java/jdk-25.0.2, its bin prepended to PATH, JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC. Gradle common flags: --offline --no-daemon --max-workers=1. Strict verification and locks unchanged. Evidence directory: .superpowers/sdd/2026-10-06-psi-legacy-energy/evidence/. Logs are raw redirected output, .exit is the actual Gradle exit code, matching -xml directories are raw copies of build/test-results/test.

1. Mutation RED: after adding the new test, temporarily replaced production `totalPsi * 0.02 * damage` with `totalPsi * 0.02F * damage`. Command: ./gradlew.bat test --tests '*PsiEnergyDeductionTest.damageDeductionPreservesDoubleLiteralPromotion' --offline --no-daemon --max-workers=1. Evidence energy-fix1-01-mutation-red.log, .exit and -xml. Exit 1; one test, one failure, 0 errors/skips. Raw XML contains `org.opentest4j.AssertionFailedError: expected: <6> but was: <7>`. This is an executed mutation regression against an existing correct implementation, not an implementation-before-feature-missing RED.
2. Restored original production bytes (including checkout line endings) before GREEN. Command: ./gradlew.bat test --tests '*PsiEnergyDeductionTest' --offline --no-daemon --max-workers=1. Evidence energy-fix1-02-regression-green.log, .exit and -xml. Exit 0; 14 tests, 0 failures/errors/skips, including the restored double-literal new fixture.
3. Formatting: ./gradlew.bat spotlessApply --offline --no-daemon --max-workers=1. energy-fix1-03-format.log and .exit; exit 0. Only the requested test remains changed.
4. One final full command after formatting: ./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1. energy-fix1-04-full-test-build.log, .exit and -xml. Exit 0; actual JUnit XML total 135 tests, 0 failures, 0 errors, 0 skipped. Energy deduction suite 14/14; three energy suites total 35. BUILD SUCCESSFUL, 29 actionable tasks: 5 executed, 24 up-to-date. :test executed; existing unchanged runtime JAR/reobfuscation and main checkstyle tasks legitimately remained UP-TO-DATE, while test checkstyle and Java Spotless checks ran.
5. python .superpowers/sdd/2026-10-06-psi-legacy-energy/inspect-delivery.py; energy-fix1-05-inspection.json and .exit, exit 0. Actual complete XML and Forge contract suite verified; 33 runtime base classes major 52, including PsiEnergyDeduction/Result; no forbidden client/LWJGL/GLSM links; runtime metadata verified. This checks the existing unchanged JAR and actual new complete test output, and does not assert a gameplay launch.

Inherited JDT recommendation and indentWithSpaces deprecation notices remain in raw logs. JAVA_TOOL_OPTIONS banners are expected. Gradle setup/virtual/launcher tasks marked SKIPPED are distinct from actual JUnit skipped=0. No warning-free claim and no validation/cache workaround.

## Production equality, source hashes, JAR and self-review

energy-fix1-production-check.json verifies production Git blob ID 23724e41bea7bc00e1c68339618fcdb43c8d85e5 equals fix base and original clean checkout bytes equal final working bytes. Git stores LF, while this checkout uses CRLF: raw Git blob SHA256 is 95792b32e69d56d5ec09da2ec18a2a47248c641ff374cb674fcb46cd33510b0c; before and after working-file SHA256 is 9e01f9213f5481e0d50a70593569c21c02195b6d8b72f2b3c5576243fbdb3d01. Raw Git blob versus CRLF working-file bytes differ only by the inherited checkout conversion; git diff fix-base -- production is empty. Snapshot energy-fix1-production-baseline.bin retains the raw initial bytes used for restoration.

All four source baseline hashes matched before and after work; saved energy-fix1-before-source-check.json and energy-fix1-after-source-check.json against existing source-baseline.json. PlayerData SHA256 remains 9106a0497b2cfb6ad70101f01d89f44aa6323bd120e0b38afc7ce5ced0334bc0.

Runtime JAR before and after SHA256 both 849fc98d4b622c7e116c2b02310f4b250ca72a50719511aaae740da48d2ea572. The JAR is identical, as expected for a test-only change. Evidence energy-fix1-before-jar.json and energy-fix1-jar-comparison.json. Test working-file SHA256: eba61e633002ff8e66ce3116128a89f66736354b8a19c6ca65e290e62226950b.

Self-review: independent literal regression assertion does not derive expected value from production; actual mutation failure is 6 versus 7; original production bytes and branch base checked; final diff is six inserted fixture lines plus one comment replacement; git diff --check passed; only the requested test is committed. Original task-3 evidence is preserved, with a follow-up pointer appended to its report. No remaining concern in this cleanup scope. Real Forge/CAD/hurt/network/gameplay integration boundaries remain unchanged. Parent controller owns the single targeted independent rereview and archive/ledger update.

Commit: a4a8cdb test: guard source double literal in damage deduction. Committed only PsiEnergyDeductionTest.java (7 insertions, 1 deletion); clean tracked working tree after commit.
