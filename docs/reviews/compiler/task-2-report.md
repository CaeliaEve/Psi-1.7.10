# Task 2 report: legacy compiler and execution order

Status: DONE_WITH_CONCERNS (the source's canonical `toNBT()` hash is deliberately deferred to full-content parity).

Local commit: `048efc1 Implement legacy spell compilation and execution ordering` (not published). The six production/test files alone were staged; `task2-12-staged-review.log` records the staged-name and whitespace audit, and `task2-13-commit.log` records the commit.

## Delivered interfaces and behavior

- `new SpellCompiler(PieceRegistry)` and `new SpellCompiler(PieceRegistry, SpellCompiler.Availability)`, with `Availability.enabled(String)` and `unlocked(String)` keyed by canonical stable component ID. The default permits both. `compile(SpellDocument)` returns `CompiledSpell` or throws `SpellCompilationException` with the source translation key and x/y (or -1/-1 for global failures).
- Compilation copies the document, measures bandwidth across all occupied cells, and scans the entire 9×9 grid in reverse row/column order for known IDs and availability, including unreferenced components. It selects TRICK and MODIFIER entries, checks OFF/duplicate sides/empty or out-of-grid targets/type mismatches, detects reachable cycles, checks negative cost/potency and missing name in source order, and adds reachable metadata once per action.
- `CompiledSpell.execute(Consumer<String>)` creates a fresh `SpellExecutionContext` and copies the action stack each time. It executes by popping from the top. `SpellExecutionContext` implements `PieceBehavior.Execution`; `parameter(String)` reads the resolved dependency result, rejects NaN/Infinity for any `Number`, and supports debug output and stop state. Result grid and stop state are per invocation; runtime failures propagate without exhausting reusable compiled actions.
- Shared dependencies use the source algorithm's `HashSet` dependency traversal and move an existing action to the stack top before revisiting dependencies. Internal Action hashes use x/y plus `PieceDocument.data()` raw NBT. Tests assert exact reverse-scan entry output and shared-chain output, and assert dependency-before-consumer behavior for independent sibling branches without claiming every sibling order is equivalent.

## TDD evidence

- `evidence/task2-01-missing-red.log` / `.xml`: focused test exit 1; reflection assertions report all three compiler/execution classes missing. `task2-02-types-green.log` / `.xml`: the type contract test passes (1/1).
- `task2-03-behavior-red.log` / `task2-03-xml`: behavior tests run against initial type stubs; 27 tests fail as expected. `task2-04-assertion-red.log` / `task2-04-xml`: after an assertion fix, the same 27 tests still fail against unimplemented behavior. `task2-05-behavior-green.log` / `task2-05-xml`: 27 tests pass (21 compiler, 6 execution).
- On resumption, the source parity audit found that a negative cost or potency was accepted despite the source compiler's post-build `statoverflow` check. Two tests were written first. `task2-06-negative-stats-red.log` / `.exit` records 23 compiler tests, 2 failing because no exception was thrown. After the minimal post-build check, `task2-07-negative-stats-green.log` / `task2-07-xml` records 23/23 passing.

## Final verification

- JDK `E:/codex/.tools/java/jdk-25.0.2` was selected only in process environment; Gradle ran `--offline --no-daemon --max-workers=1` with a 64 MiB test JVM option. Dependency locks and verification were not changed.
- `task2-08-format-apply.log`: `spotlessJavaApply` exit 0.
- `task2-09-directed-final.log` / `task2-09-xml`: focused compiler and execution tests exit 0, 29/29 passing.
- `task2-10-full-build.log` / `task2-10-xml`: `gradlew.bat build` exit 0; Spotless, Checkstyle, complete tests and build succeeded. `task2-11-inspection.json` from `inspect-delivery.py` confirms 71 tests, 0 failures/errors/skips across seven suites; the runtime JAR contains Java 8 class major version 52 and the common classes pass the script's client-link isolation checks. This is artifact/unit verification, not a client or dedicated-server launch.

## Files and self-review

Production: `src/main/java/vazkii/psi/common/spell/{SpellCompiler,CompiledSpell,SpellExecutionContext}.java`.
Tests: `src/test/java/vazkii/psi/common/spell/{SpellCompilerTest,SpellExecutionTest,SpellFixtures}.java`.

Self-review checked translation keys and coordinates, whole-grid validation precedence, source scan and stack order, one-time metadata, cycle termination, independent execution state, actual Debug output, NaN/Infinity handling, and negative statistics. The new tests target observable outcomes. `git diff --check` and staged-scope review are recorded before commit. No build dependencies or modern Minecraft API simulations were added.

## Scope and full-content acceptance

The complete 173-component scope remains the final acceptance target. This task supplies the compiler contract and test behaviors, not the real Number/Sum/Debug components or connectors (tasks 3/4). Game/caster/world integration, prediction, delay, error handlers, permissions and player unlock/config adapters remain unimplemented.

The source `SpellPiece.hashCode()` uses canonical `toNBT()` serialization, while this stage hashes x/y plus raw `PieceDocument.data()` NBT. Both use `HashSet` dependency collections, but raw tags can contain aliases or extension data that canonical serialization changes. Final full-content acceptance must compare sibling-branch action ordering and observable execution with all 173 real component behaviors, especially when canonical and raw hashes differ; this stage does not claim complete sibling-branch permutation parity.

The controller-owned energy note and the energy/compiler plans were left untouched by this task and are excluded from its commit.

## Review fix 1: independent sibling dependencies

Review finding in `task-2-review.md`: the original tests covered shared values and a shared chain but did not give one consumer two independent siblings. Added `SpellCompilerTest.independentSiblingDependenciesExecuteBeforeTheirConsumer`. It connects two distinct constant values (11 and 23) on opposite sides of one Trick. The behavior emits real Debug messages; the test asserts three messages, both source messages in the first two positions in either order, and `consumer:11:23` last. This catches either source executing after the consumer without imposing an order between siblings.

The existing production scheduler already had the required behavior. To prove the new test can catch a scheduling regression, I temporarily moved the consumer to the stack's pop end after building its dependencies. `evidence/task2-fix1-01-order-mutation-red.log` / `.xml` records one test, one assertion failure at the “both sources before consumer” check. The mutation was removed; `git diff -- SpellCompiler.java` showed no production change. `task2-fix1-02-order-restored-green.log` / `.xml` records the same test passing.

After formatting (`task2-fix1-03-format-apply.log`), `task2-fix1-04-directed.log` / `task2-fix1-04-xml` records 30/30 compiler/execution tests passing. `task2-fix1-05-full-build.log` / `task2-fix1-05-xml` records a successful offline build with Spotless and Checkstyle and 72/72 tests passing. `task2-fix1-06-inspection.json` confirms 72 tests, zero failures/errors/skips, Java 8 major version 52, and common-package client-link isolation in the runtime JAR. No production file or controller-owned document is part of this review fix.

Fix commit: `f292cc6 Test independent sibling spell dependencies`, local only. `task2-fix1-07-staged-review.log` and `task2-fix1-08-commit.log` show that only `SpellCompilerTest.java` was staged and committed.
