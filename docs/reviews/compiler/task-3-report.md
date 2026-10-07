# Task 3 — real Number/Sum/Debug execution

Status: DONE_WITH_CONCERNS (existing raw/canonical sibling hash parity remains
reserved for full-content acceptance; no new task-scope defect identified).
Dispatch base: d1bcc26d8a97c1fa20062992a78578f7411d97c5.
Workspace: E:/codex/Psi-1.7.10, branch port/legacy-foundation.

## Delivered interfaces

`vazkii.psi.common.spell.base.BasicSpellPieces.registry()` returns a fresh
PieceRegistry registering only `psi:constant_number`, `psi:operator_sum` and
`psi:trick_debug`. Existing underscore alias normalization applies. Other IDs are
unknown; there are no production placeholder behaviors or game/client imports.

- Number: CONSTANT, Double return type, no parameters/stat contribution; reads
  NBT `constantValue`. Missing/empty, length > 5 and parse errors return 0D.
  `NaN`/`1e309` parse as nonfinite values and fail only when consumed through the
  existing execution parameter boundary, including Debug's Any target. `Infinity`
  is too long and returns zero. No input-length relaxation was introduced.
- Sum: OPERATOR, Double return type, complexity 1; full canonical parameter names
  `psi.spellparam.number1`/`number2` are required Number values, `number3` optional.
  Disabled third input adds zero. Existing compiler validates side/type contracts.
- Debug: TRICK, Void return type, zero metadata; required Any target and optional
  Number label use `psi.spellparam.target`/`number`. Reads number then target,
  formats target via String.valueOf and prefix via original Number string unless
  `number.doubleValue() - number.intValue() == 0`, then uses int text. Outputs
  `[label] target` or plain target through the existing injected debug sink.

No changes to compiler, context, codec, existing tests or build/toolchain files.
Task 4 can extend registration via PieceRegistry.register while keeping these real
behaviors. Existing CompiledSpell.execute and SpellExecutionContext interfaces
remain unchanged. Tests preserving existing execution suites add 12 new cases.

## TDD and evidence

All commands use task3-verify.ps1 (ignored local helper), which sets JAVA_HOME only
in process scope to E:/codex/.tools/java/jdk-25.0.2, prepends its bin, and sets
JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC. Commands retain --offline
--no-daemon --max-workers=1 and existing strict verification/dependency locks.
The existing test maxHeapSize=128m is unchanged. No global environment change.
Logs and exit codes have unique `evidence/task3-` prefixes, with XML snapshots in
matching `task3-<label>-xml` directories. Formatter snapshots may contain the prior
run's XML and are not reported as new test execution.

| Prefix | Gradle arguments (plus flags above) | Exit | Actual evidence |
| --- | --- | --- | --- |
| 01-missing-red | test --tests '*BasicSpellPiecesTest' | 1 | 1 test fails with explicit AssertionFailedError caused by missing BasicSpellPieces; test compilation succeeds |
| 02-types-green | same | 0 | 1 direct-call type test passes after defining empty registry entry point; reflection removed |
| 03-behavior-red | same | 1 | 10 tests, 9 failures from absent real components; the disabled-parameter test initially passes from unknown-component rejection |
| 04-behavior-green | same | 0 | 10/10 pass with three real behaviors |
| 05-required-mutation-red | test --tests '*BasicSpellPiecesTest.requiredSumNumbersAndDebugTargetCannotBeOff' | 1 | 1/1 fails after temporarily making number1 optional; strengthened assertion requires unsetparam, not any compile error |
| 06-restored-green | test --tests '*BasicSpellPiecesTest' | 0 | 10/10 pass after restoring required number1; original document passed to compiler is directly mutated in copy test |
| 07-format-apply | spotlessJavaApply | 0 | formatting succeeds |
| 08-directed-final | test --tests '*BasicSpellPiecesTest' --tests '*SpellExecutionTest' spotlessCheck | 0 | initial directed verification 16/16, format succeeds |
| 09-debug-string-mutation-red | test --tests '*BasicSpellPiecesTest.debugKeepsOriginalFiniteNumberSubtypeString' --tests '*BasicSpellPiecesTest.debugStringifiesTextAndNullAnyTargets' | 1 | 2/2 fail after coercing label to double and using target.toString; mutation snapshots saved |
| 10-debug-restored-green | test --tests '*BasicSpellPiecesTest' | 0 | restored source semantics: 12/12 pass |
| 11-format-apply | spotlessJavaApply | 0 | final formatting succeeds |
| 12-directed-final | test --tests '*BasicSpellPiecesTest' --tests '*SpellExecutionTest' spotlessCheck | 0 | 18/18 pass, format succeeds |
| 13-full-test-build | test build | 0 | 84/84 tests, zero failures/errors/skips; Spotless, Checkstyle and build succeed |

`task3-14-inspection.json` is fresh output from the existing inspect-delivery.py.
It confirms all 84 tests in eight suites, Java 8 major version 52 for all Psi
runtime base classes (including BasicSpellPieces and its three nested behaviors),
and no client/LWJGL/Angelica GLSM links in common runtime classes. It verifies the
actual runtime JAR; no live client or dedicated-server launch is claimed.
Build output retains the existing Eclipse JDT version recommendation, not a new
warning introduced by this change.

## Scope and self-review

Three delivered files:
- src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java
- src/test/java/vazkii/psi/common/spell/BasicSpellPiecesTest.java
- docs/parity-status.md

Self-review compared Number.evaluate, Sum.execute/PieceOperator metadata and
Debug.execute against current source. Fixture coordinates and literal expected
output are independently specified: 1.5 + 2.5 = 4.0, complexity 1, bandwidth 3,
all other stats zero. Each fixture compiles only after real Codec write/read.
Additional cases cover third input, five-character boundary, parse fallbacks,
negative zero, integer/decimal/large labels, Long/Float strings, text/null targets,
NaN/infinity consumed by Number and Any parameters, required inputs, aliases and
unknown IDs. Reuse test changes the passed compiled document, first invocation's
result grid and stopped flag, then verifies a fresh context still outputs 4.0 once.
Original execution/state tests remain intact. Mutation changes were restored.

Final acceptance remains all 173 components and all current content. Raw document
NBT action hashes still differ from source canonical toNBT hashes in some cases;
full-content sibling ordering and observable behavior must be checked with all real
components. These three component tests do not solve or claim that parity. Game
registration, CAD checks/casting, energy/multipliers, world/caster feedback,
chat colors, editing UI, player unlock/config adapters, connectors, prediction,
delay, error handlers and permissions remain outside delivered scope. The parity
document states these limits. No toolchain, locks, later plans or energy documents
were edited. Commit is local only; no publication.

Local commit: d8b51580182ac2f406b1c5bf946b584ea32c1940 — Implement real Number Sum and Debug spell behaviors.
