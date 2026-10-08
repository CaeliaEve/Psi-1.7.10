# Task 2 — isolated Psi regeneration

Status: DONE. Dispatch base a7fd57b7b08d494a4f0f30bcb08c66762bc546cc, branch port/legacy-foundation.

## Change and interface handoff

Added only src/main/java/vazkii/psi/common/legacy/player/PsiRegeneration.java and its matching PsiRegenerationTest.java. No changes to accepted PlayerPsiState, build configuration, locks, dependency verification, or entry point.

Constructor: PsiRegeneration(int playerCapacity, int playerPsi, int cadCapacity, int cadPsi, boolean wasOverflowed, int previousCooldown, int baseRegenRate).
Snapshot getters: getPlayerPsiCapacity/getPlayerPsi/getCadPsiCapacity/getCadPsi/getBaseRegenRate/getPreviousRegenCooldown/wasOverflowed.
Result/settings getters: getRegenRate/getRegenCooldown/getPlayerRegen/getCadRegen/getCadRegenCost/willHealOverflow/getMaxPlayerRegen/getMaxCadRegen/willRegenCadFirst.
Mutators: setRegenCooldown/addRegen/removeRegen/setMaxPlayerRegen/setMaxCadRegen/regenCadFirst. All have direct-call coverage. Snapshot inputs remain immutable. The numeric class applies no player, world, CAD, event, or client effects; a future adapter owns cancellation and application of the results.

Preserved source calculations and sequencing: cooldown decrements before constructor allocation, CAD first by default, CAD cost min(points, deficit*2), minimum one CAD point for a positive cost, player/CAD limits, overflow healing with one leftover point consumed only when previously overflowed, and fresh calculation from immutable snapshots on every eligible modifier. applyRegen's nonzero-cooldown early return intentionally keeps all prior result fields, including healOverflow. Negative rates generate no positive regeneration while retaining the source's potentially negative cadRegenCost. No added clamps or altered integer arithmetic.

## TDD evidence

Evidence directory: .superpowers/sdd/2026-10-06-psi-legacy-energy/evidence/.
Every test stage saved the Gradle log, exit code, and raw copied build/test-results/test directory, including its JUnit XML. Missing-class reflection was removed after proving absence; the final suite exclusively calls the real type and methods directly.

Environment for all Gradle commands: JAVA_HOME=E:/codex/.tools/java/jdk-25.0.2; JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC; PATH starts with the JDK bin. All commands used --offline --no-daemon --max-workers=1.

| Stage | Command before common flags | Evidence stem | Exit | Tests/failures/errors/skipped |
| --- | --- | --- | --- | --- |
| Missing class RED | gradlew.bat test --tests '*PsiRegenerationTest' | task2-01-missing-class-red | 1 | 1/1/0/0 |
| Direct inert stub RED | gradlew.bat test --tests '*PsiRegenerationTest' | task2-02-direct-behavior-red | 1 | 14/14/0/0 |
| Implemented GREEN | gradlew.bat test --tests '*PsiRegenerationTest' | task2-03-direct-behavior-green | 0 | 14/0/0/0 |
| Format | gradlew.bat spotlessJavaApply | task2-04-format | 0 | N/A |
| Final complete test/build | gradlew.bat test --rerun build | task2-05-full-test-build | 0 | 121/0/0/0 |

RED class failure was an explicit org.opentest4j.AssertionFailedError wrapping ClassNotFoundException. The inert stub provided the full compile-time API; behavior failed with real assertions, e.g. cooldownOneRegeneratesInTheSameTick expected playerRegen=25, actual=0. No reflection for missing methods or compilation failure was used as behavior RED. Direct RED XML: evidence/task2-02-direct-behavior-red-xml/TEST-vazkii.psi.common.legacy.player.PsiRegenerationTest.xml. Corresponding GREEN XML: evidence/task2-03-direct-behavior-green-xml/TEST-vazkii.psi.common.legacy.player.PsiRegenerationTest.xml.

Fixtures cover cooldown 1/2/negative; CAD deficit 1 with rate 1/3, deficit 100 with rate 25; player-first 10/7; limits and repeated recalculation; negative and zero rate; full reserves and exact-deficit healing; overflow point before CAD; cooldown 0 then 2 retaining previous outputs and later recalculation; immutable original inputs. Hand-derived literal expectations test observable results without mocks or duplicated calculation helpers.

## Verification and self-review

python .superpowers/sdd/2026-10-06-psi-legacy-energy/inspect-delivery.py exited 0. Saved result task2-06-inspection.json and task2-06-inspection.exit. It checked actual complete JUnit suites, Forge contract tests, the reobfuscated JAR, all runtime base class versions (52), forbidden client/LWJGL/GLSM links, and mcmod.info. PsiRegeneration.class is present at major 52.
Runtime JAR SHA256: 94081e9ecd411729bd43870ce895b844898bb4ec2db68b7bc967cc36a55f6179.
Source baseline SHA256 for RegenPsiEvent.java was checked before reading and again after delivery verification: a1d6875b35de51186569e089e027853db1c7da649e2382e9f570f4a6a3accdcb. Final match saved in task2-07-source-check.json.

Self-review compared applyRegen/applyPlayerRegen/applyCadRegen and modifier sequencing to the hash-verified source. Mutation reasoning: wrong cooldown decrement/gating fails the cooldown fixtures; dropping minimum CAD point or changing odd rounding fails 1/3/25 fixtures; wrong order or caps fails allocation fixtures; dropping healing cost fails explicit cadRegenCost=14; clearing before early return fails retained 5/10/20 results; accumulated previous allocations fail repeated modifiers. git diff --check passed; formatting touched only the two requested Java files. No imports, player/world/client references, event registration, cancellation API, or extra dependencies were introduced. Parent agent owns the independent review.

## Known boundaries and warnings

This is numeric allocation and build/unit validation, not game casting or dedicated-server/client launch validation. Source integer arithmetic, malformed snapshots, negative settings, and nonzero-cooldown stale-result behavior are deliberately not normalized. Future integration must preserve cancellation/application semantics externally.
The formatter recommends Eclipse JDT '4.19' instead of '4.19.0'; complete build emits existing 'indentWithSpaces' deprecated notices. Existing Gradle dependency preparation/IDE/Lombok-related tasks are SKIPPED as shown in the raw log; no JUnit test is skipped. Build/lock/verification settings were left intact; no caches were deleted. No correctness concerns found in self-review.

Delivery commit: a114e68 — feat: isolate legacy Psi regeneration allocation. Commit contains exactly the two requested Java files; git status --short is empty.
