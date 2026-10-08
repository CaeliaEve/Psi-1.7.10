# Task 3 implementation report

Status: DONE. Dispatch base: 266b2c06b62799d8b64c8d48282738128b56b8cc, branch port/legacy-foundation.

## Interface and implementation

Added only src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java and corresponding src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java.

Public static deduct(PlayerPsiState, int amount, int cooldown, int cadStoredPsi, IntUnaryOperator consumeBattery, boolean loopcasting, boolean shatter) applies source arithmetic to the accepted real state and returns immutable Result with previousPsi(), availablePsi(), regenCooldown(), batteryRequested(), overflowRemaining(), overflowDamage(), becameOverflowed(), skipped(). Public static damageDeduction(int totalPsi, int availablePsi, float damage) uses the original double-promoted formula, truncates to int, applies source damage() positive guards and caps at availablePsi; result cannot be negative.

Non-null consumeBattery denotes an actual CAD. Only CAD storedPsi=-1 short-circuits. Otherwise subtract player energy first, retain max cooldown, zero negative player energy, then consume the deficit from the supplied battery. The battery callback observes already-zero player energy and already-applied cooldown. No CAD means no callback and no storedPsi=-1 shortcut. Normal remaining overflow divides by 125, loopcasting by 50. Shatter still consumes and updates cooldown but creates no damage/overflow. Existing overflow is never cleared. becameOverflowed is the execution of the positive non-shatter overflow branch, including repeated overflow on previously overflowed state. batteryRequested is zero without a battery query. Zero/negative amounts retain source arithmetic.

No EntityPlayer, World, network, registration, client, GLSM or LWJGL dependency; returned damage is for the later server adapter to apply. Result fields are private final, constructor private, no mutable state/battery reference is retained.

## TDD evidence

All paths below are relative to .superpowers/sdd/2026-10-06-psi-legacy-energy/evidence/. Each run preserved raw redirected log, native Gradle exit code in .exit, and copied the original build/test-results/test directory into matching -xml directory. Commands ran in E:/codex/Psi-1.7.10, JAVA_HOME=E:/codex/.tools/java/jdk-25.0.2, its bin prepended to PATH, JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC. Common Gradle flags: --offline --no-daemon --max-workers=1. Locking and strict dependency verification were untouched.

1. RED missing class: ./gradlew.bat test --tests '*PsiEnergyDeductionTest' plus common flags. task3-01-missing-class-red.{log,exit}, task3-01-missing-class-red-xml. Exit 1; one test, one AssertionFailedError caused by expected ClassNotFoundException. Test used assertDoesNotThrow with an explicit missing-type message. This proved absence, not numeric behavior.
2. Defined minimal type/API with inert deduct returning a zero Result and damageDeduction returning zero. Replaced reflection with direct behavior calls against real PlayerPsiState and a balance-changing battery fixture. RED command same focused suite. task3-02-direct-behavior-red.{log,exit}, task3-02-direct-behavior-red-xml. Exit 1, 13 tests, 12 failures, 0 errors/skips. Failures were direct literal numeric/Result AssertionFailedError, not compilation or missing-method failures. Zero-only damage guard test initially passed the inert zero return; it was not claimed as a behavior RED.
3. RED nonnegative guard: still-inert damageDeduction changed to -1, with no actual formula/guard implemented. ./gradlew.bat test --tests '*PsiEnergyDeductionTest.damageDeductionNeverReturnsNegativeEnergy' plus common flags. task3-03-nonnegative-red.{log,exit}, task3-03-nonnegative-red-xml. Exit 1; one test, one expected AssertionFailedError (expected 0, actual -1). This established direct negative-result guard failure separately.
4. Implemented only requested source behavior. GREEN focused suite command as step 1. task3-04-direct-behavior-green.{log,exit}, task3-04-direct-behavior-green-xml. Exit 0; 13 tests, 0 failures/errors/skips.
5. ./gradlew.bat spotlessApply plus common flags. task3-05-format.{log,exit}; exit 0. Formatting touched only the two new Java files.
6. One final complete ./gradlew.bat test --rerun build plus common flags. task3-06-full-test-build.{log,exit}, task3-06-full-test-build-xml. Exit 0; 134 tests, 0 failures, 0 errors, 0 JUnit skips. Task 3 suite 13 tests, all passed. Build successful: 29 actionable tasks, 13 executed, 16 up-to-date. :test executed rather than being skipped/up-to-date. Checkstyle and Spotless checks passed.
7. python .superpowers/sdd/2026-10-06-psi-legacy-energy/inspect-delivery.py. task3-07-inspection.json and .exit; exit 0. Real JUnit suites and Forge contract test verified, runtime JAR inspected for Java 8 major 52, client/LWJGL/GLSM links and mod metadata. New PsiEnergyDeduction and Result classes present at major 52.

The simple Battery fixture really subtracts min(balance, requested), stores remaining balance and returns unsatisfied deficit. Fixtures assert final balance 0/30/80, requested deficits and state/Result values; they do not merely assert invocation counts. Mutation comments identify wrong source branches/order/parameters/guards each test catches. Coverage includes 100-150 with battery 20, 0.24/0.6 damage, cooldown rise/retention, repeated overflow, both shatter prior-state cases, fully sufficient battery and exact/sufficient player payment, infinite CAD, empty present CAD, absent CAD, and damage truncation/cap/nonpositive guards.

## Warnings, hashes and self-review

Inherited output includes JDT recommendation to replace 4.19.0 with 4.19 and two indentWithSpaces deprecation notices. JAVA_TOOL_OPTIONS banners are expected. Gradle SKIPPED tasks concern Minecraft setup, Lombok validation and convention virtual/injected/launcher checkstyle tasks; these are distinct from JUnit skips (exactly zero). No cache deletion, validation bypass, build change or lock change occurred.

PlayerData source SHA checked before reading relevant calculateDamageDeduction/damage/deductPsi methods: 9106a0497b2cfb6ad70101f01d89f44aa6323bd120e0b38afc7ce5ced0334bc0, matching source-baseline.json. All four baseline files were rechecked before delivery and match; saved task3-08-source-check.json.
Production Java SHA256: 9e01f9213f5481e0d50a70593569c21c02195b6d8b72f2b3c5576243fbdb3d01.
Test Java SHA256: 44fa4635e0258ceee38efc170ff6e3e123fe3c0b41f5c0b382a4af2bb7d5f0e1.
Runtime JAR: E:/codex/Psi-1.7.10/build/libs/psi-1.7.10-0.1.0-foundation.jar.
Runtime JAR SHA256: 849fc98d4b622c7e116c2b02310f4b250ca72a50719511aaae740da48d2ea572.

Self-review checked exact source subtraction and float/double promotion, cooldown ordering, absent/present/infinite CAD branches, shatter retention, repeated-overflow flag semantics, immutable Result and no forbidden side effects. git diff --check passed; only the two requested Java files are new. No remaining correctness concern in the requested scope. Real Forge player/CAD adapters, world damage, synchronization and client/server/game launches remain later integration work; integer extremes and arbitrary malformed battery callbacks are not comprehensively characterized by these fixtures, and source arithmetic was intentionally retained.

Independent review belongs to the controller. This implementation report does not claim independent review approval or gameplay validation.

Commit: 9ecde1e feat: isolate legacy player energy deduction and overflow results. Commit contains only the two requested Java files; working tree clean after commit (ignored evidence/report retained locally).

Cleanup follow-up (fix base 78239071af53655de3e666da8f731323b744bfb9): see energy-fix1-report.md and evidence/energy-fix1-* for the double/float regression fixture, executed mutation RED/restored GREEN, production byte restoration and final 135-test build. Original task-3 evidence above is retained unchanged; formatter maintenance deferral remains.
