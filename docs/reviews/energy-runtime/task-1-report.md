# Task 1 implementation report

Status: DONE

Dispatch base: `4c40d2ccc0de262e4cb94817917287c70bf52272`; branch: `port/legacy-foundation`.

## Implemented behavior

- Added only the two requested public PsiAPI abilities. getPlayerCAD uses getPlayerCADSlot as the shared unique-slot scan, traversing InventoryPlayer.getSizeInventory/getStackInSlot. Null/nonpositive stacks and ordinary items are ignored. Every positive ICAD slot counts independently, including two slots holding the same object. A unique result is the original ItemStack, without NBT/count mutation; absent/ambiguous/null player returns null/-1.
- Extracted package-private PsiEnergyDeduction.prepare. It applies the existing player/cooldown/battery arithmetic and calculates Result without setting a new overflow flag. Existing true overflow survives. Public deduct calls prepare and commits the flag only for result.becameOverflowed, preserving its previously accepted behavior. No signed-int arithmetic, infinite-storage guard, damage denominator, callback timing, or Result semantics changed.
- Added three real selection scenarios and four energy tests, with explicit comments naming the regressions caught. Energy literal fixture: player 20, amount 100, cooldown 7, battery 10, request 80, remainder 70, damage 0.56F. Before hurt: player 0/cooldown 7, becameOverflowed true, original false flag remains false. Existing true/shatter/public deduct paths are also covered.
- No runtime tick/network/lifecycle additions, ordinary LivingHurt listener, dependency/lock/verification changes, or transformer exclusions.

## TDD evidence

Environment for every Gradle run: JAVA_HOME `E:/codex/.tools/java/jdk-25.0.2`, PATH prepended with its bin, JAVA_TOOL_OPTIONS `-Xms8m -Xmx64m -XX:+UseSerialGC`.

RED command:

```powershell
./gradlew.bat test --tests '*PsiCADSelectionTest' --tests '*PsiEnergyDeductionTest' --rerun --offline --no-daemon --max-workers=1
```

`evidence/task-1-red/{command.txt,exit.txt,run.log,TEST-*.xml}` preserve the complete command/output/XML. Exit 1, 21 tests / 4 failures. Before implementation PsiAPI signatures returned null/-1 and prepare delegated the existing deduct, allowing real behavior assertions rather than compilation failure. All three CAD scenarios reached their intended assertSame and failed with expected `1xitem.psi.cad@0` but actual null. prepare reached the original-flag assertion and failed expected false but actual true. Compilation and the actual Forge fixture completed normally; these were assertion failures, not fixture errors. The other 17 focused tests passed.

GREEN used the identical command after implementation. `evidence/task-1-green/` preserves command, exit 0, complete log and XML: 21/21 tests passed, no failures/errors/skips.

## Full verification

1. `./gradlew.bat spotlessApply --offline --no-daemon --max-workers=1`: exit 0, BUILD SUCCESSFUL (6s). Evidence in `evidence/task-1-format/`.
2. `./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1`: exit 0, BUILD SUCCESSFUL (23s). Evidence in `evidence/task-1-full/`, including every test XML. Summed tests=161, failures=0, errors=0, skipped=0. All 154 predecessor tests retained, 7 added. Spotless checks, Checkstyle, compilation, tests, Java8 downgrade, jar/reobf and build completed.
3. `git diff --check`: exit 0, no whitespace errors.

The existing Gradle configuration emits deprecation/recommendation messages for indentWithSpaces and Eclipse JDT version formatting; these are visible in full logs and were not hidden or modified. No new compile/test errors or warnings were introduced.

## Fresh Forge fixture provenance

Reused existing LegacyForgeFixtureLauncher, LegacyPlayerFixture world/player and actual Psi preInit. Launcher installs official EventSubscriptionTransformer, verifies distinct transformed Forge listener lists, and has no Psi transformer exclusions. Existing compileLegacyForgeFixtures still compiles all Legacy*.java with release=8. Existing test dependency still regenerates downgradeMainClasses from current main.

New fixture reads PsiAPI.class header and asserts major=52 and code source containing downgradeMainClasses/main. All three GREEN/full scenarios print provenance in XML:

`source=file:/E:/codex/Psi-1.7.10/build/tmp/downgradeMainClasses/main/vazkii/psi/api/PsiAPI.class`

This is actual current production plus Forge world/player/inventory, not a mocked inventory or callback spy replacing selection. Pure payment tests use a small battery implementation with a real balance, verify player/cooldown before consumption and resulting requested/balance values.

## Files changed and self-review

- `src/main/java/vazkii/psi/api/PsiAPI.java` (new)
- `src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java`
- `src/test/java/vazkii/psi/common/legacy/player/PsiCADSelectionTest.java` (new)
- `src/test/java/vazkii/psi/common/legacy/player/LegacyEnergySelectionScenarios.java` (new)
- `src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java` (only additive tests)
- `src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java` (one route)

Reviewed final production diff and tests against the brief: unique identity/slot, armor and off-hand-independent scan, duplicate aliasing, null/count0/negative ordinary item handling, NBT/count preservation, old flag preservation, repeated overflow, shatter and public compatibility. The prepare extraction changes only the placement of overflow mutation, retains original query order/arithmetic and confines API surface to requested scope. Existing test bodies are unchanged. No self-review defects remained.

No correctness concerns. Actual client/dedicated-server/multiplayer/Angelica launch or rendering was not run and is not claimed.

Commit: see `evidence/task-1-commit.txt` (created after this report); no push/merge/publication.
