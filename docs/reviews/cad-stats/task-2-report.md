# Task 2 implementation report

Status: DONE_WITH_CONCERNS (TDD process deviation corrected by deleting implementation and restarting; all final validation passed).

## Scope and files

- `ICAD` exposes only slot/stat/battery methods. `CADStatEvent` extends real Forge `Event`, is non-cancelable, and exposes the six source accessors.
- `ItemCAD` stores canonical `psi:cad_components` slot-name → stable item-ID strings. Reads produce fresh count1/damage0/no-tag stacks. Typed canonical keys take precedence; legacy `componentASSEMBLY` etc. compounds are accepted as item identities. Unknown typed IDs return null without deletion, malformed/missing slots do not create tags.
- `storedPsi` keeps the legacy battery key. The exact source signed-int min/branch/write formulas are retained, including negative inputs, arithmetic overflow, raw -1 short-circuit and creative capacity -1 behavior. Overflow events occur before raw reads; regeneration deliberately queries overflow twice on finite paths.
- `ModCADItem` registers `psi:cad`, max stack size1. `Psi.preInit` order is components → CAD → creative listener → existing player lifecycle. Item/listener registration are idempotent.
- `DefaultStats` is a default-priority real Forge subscriber, giving creative BANDWIDTH9/SOCKETS12/other stats -1. LOWEST addons can subsequently change values.
- New `LegacyCADItemScenarios` owns actual CAD slot/battery/event scenarios; existing `LegacyCADScenarios` remains the accepted component-registration/definition scenario. Outer `PsiCADTest` delegates three scenarios through the established real Loader/bootstrap/EventBus/JUnit boundary.
- `compileLegacyForgeFixtures` compiles child-loaded fixtures/listeners with release8. `test` explicitly depends on fresh `downgradeMainClasses` and this fixture task. Launch URLs prioritize fixture8 and fresh production Java8 directories before native/MR locations. All Psi transformer exclusions have been removed. Existing context-loader/Launch-global restoration remains in `finally`.
- No accepted definitions, component items, JSON resources, player/energy/compiler modules, lockfiles, public progress/parity files or plan checkmarks were changed.

## TDD chronology and correction

The first attempt violated the skill: tests were written first, but a missing-class compile failure was followed by full implementation without a genuine behavior assertion RED. This is explicitly **not** reported as a valid initial TDD cycle. The parent directed a restart. The ItemCAD/DefaultStats implementation was deleted and replaced with compile-only skeletons; it was then rewritten from the task specification/source semantics, not the deleted implementation.

Evidence retained in `evidence/`:

1. `task2-red-missing.log`: missing ICAD/ItemCAD/CADStatEvent compiler failures, **invalid behavior RED**.
2. `task2-green-attempt.log`: fixture compiler failure because EntityConstructing's transformer-generated no-arg constructor is unavailable in compilation; corrected using reflection as existing fixture runtime does. Environment/fixture error, **invalid behavior RED**.
3. `task2-green-attempt2.log`: 8 scenarios ran (new CAD3 + existing components1 + lifecycle4); one failed because direct vanilla writeToNBT/loadItemStackFromNBT shares the compound reference. Changed fixture to an actual CompressedStreamTools byte serialization roundtrip. Fixture assumption error, **invalid production RED**.
4. `task2-red-order.log/xml`: genuine behavior assertion RED for the source ordering regression, `getStoredPsi` expected40 after the listener's raw write, got10. Final implementation queries stat before reading raw.
5. `task2-red-skeleton.log/xml`: first restart skeleton run; battery/stat assertions failed, but slot assertion initially dereferenced absent tag and produced NPE. That NPE is **not** counted as valid RED.
6. `task2-red-skeleton-assertions.log/xml`: corrected restart, all3 new scenarios failed with real AssertionFailedError: installed slot tag true vs false; battery100 vs0; EFFICIENCY70 vs0. Only after this valid RED were ItemCAD and DefaultStats rewritten.
7. `task2-green.log`: rewritten implementation, targeted8/8 passed.
8. `task2-green-all-transformed.log`: all Psi exclusions removed; targeted8/8 passed with fresh Java8 production and fixture listeners.

The process deviation remains a concern in the history even though the restart and final behavior evidence now meet the requested verification requirements.

## Actual commands and results

All Gradle commands used JAVA_HOME `E:/codex/.tools/java/jdk-25.0.2`, PATH prepended with its bin, JAVA_TOOL_OPTIONS `-Xms8m -Xmx64m -XX:+UseSerialGC`, and flags `--offline --no-daemon --max-workers=1`.

- RED: `./gradlew.bat test --tests '*PsiCADTest'` (at the checkpoints above), actual BUILD FAILED and assertion XML retained.
- GREEN: `./gradlew.bat test --tests '*PsiCADTest' --tests '*PsiCADComponentsTest' --tests '*PsiPlayerLifecycleTest' --rerun`; successful8/8.
- Format: `./gradlew.bat spotlessApply`; success (`task2-format.log`). Existing convention deprecation advisories remain.
- First full: `./gradlew.bat clean test --rerun build`; tests executed, build failed on new scenario's wildcard import (`task2-clean-full.log`). Replaced it with explicit imports.
- Final preparation: `./gradlew.bat spotlessApply clean`; exit0 (`task2-format-clean.log`).
- Final full from absent output at configuration time: `./gradlew.bat test --rerun build`; exit0, BUILD SUCCESSFUL42s,37 actionable tasks (`task2-clean-start-full.log`). Log begins `BEFORE_CONFIG mainExists=False downgradeExists=False`; the fresh downgrade task executed before tests. This proves no stale output/JAR dependency even when configuration starts without compiled production directories.
- Artifact/bytecode/resource/linkage verification: `python .superpowers/sdd/2026-10-08-psi-legacy-cad-stats/evidence/task2-artifact-check.py`; success (`task2-artifact.json`).
- `git diff --check`; clean.

## Final evidence

- Full suite: **154 tests,0 failures,0 errors,0 skipped** (145 original +6 accepted task1 +3 task2). Original tests were not removed.
- `task2-final-cad.xml`: all3 CAD scenarios passed. Runtime output: `CAD_EVENT_EVIDENCE major=52 source=file:/E:/codex/Psi-1.7.10/build/tmp/downgradeMainClasses/main/vazkii/psi/api/cad/CADStatEvent.class distinctListenerList=true probePosts=2`.
- Runtime asserts official transformer and fixture runtime share the LaunchClassLoader; actual EventBus probes receive correct CAD identity, component, source type, stat and initial value on both repeated reads. Custom subscriber resource major52 is asserted. All8 creative values, missing-slot queries, LOWEST overflow80 modification, regeneration/consumption effects and unregister restoration are verified.
- Final artifact `build/libs/psi-1.7.10-0.1.0-foundation.jar`, SHA256 `e0f72828b1937b3a9ef5f4add34067acb28b064737173ec4f740a458366cc1db`.
- All50 base artifact classes are major52; CADStatEvent major52. All14 selected common CAD/Psi entry classes have no `net/minecraft/client/` bytecode references. All36 JSONs are byte-identical to the original source and to packaged resources.

## Self-review

Reviewed final diff and task brief against registration order, typed canonical precedence/unknown-ID preservation, fresh identity stacks, copy independence, read-only NBT, battery no-op writes/source ordering/signed arithmetic, listener priority/no cache, fresh downgrade dependencies and clean configuration evidence. No actionable defect found in the implemented scope. Build checkstyle and formatting pass. Source interfaces contain no unported placeholder capabilities.

Limitations: no client, dedicated server, multiplayer or Angelica rendering launch was performed. Time/memory/magazine/casting-cost/tick/hurt/sync and dynamic Rainbow/Psi colorizers remain outside this task. Component behavior parity remains5/173. The TDD restart is documented above rather than erased.

Commit: `fb9dfa5cc415f001933dae11fcd51c5b5621ff73` (`feat: integrate Forge CAD stats and ItemStack batteries`). Post-commit git status is clean. Parent independently confirmed154 tests/major52/resource identity and the same JAR hash in `evidence/controller-task-2-inspection.json`.
