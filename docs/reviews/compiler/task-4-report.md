# Task 4 — connector redirection

Status: DONE_WITH_CONCERNS (existing raw/canonical sibling hash parity remains a
full-content acceptance item; inherited upstream build notices remain. No new
task-scope defect identified during self-review).

Workspace: E:/codex/Psi-1.7.10; branch port/legacy-foundation.
Dispatch base: 31c35e8660040e21dfc0b6ca2d85bb7616a1d604.

## Delivered behavior and interface handoff

`PieceRedirector extends PieceBehavior` adds only
`SpellParameter.Side remapSide(PieceDocument piece, SpellParameter.Side incomingSide)`.
The compiler recognizes this interface while resolving parameter targets. Grid
cells continue using existing Action records, but redirectors never enter the
executable Action list or become parameter dependencies. Only the final resolved
component undergoes consumer type validation, dependency building and execution.
CompiledSpell, SpellExecutionContext, PieceBehavior, SpellParameter and registry
normalization APIs remain unchanged.

`BasicSpellPieces.registry()` now registers exactly five real behaviors, adding
`psi:connector` and `psi:cross_connector` to existing Number/Sum/Debug. Other IDs
continue to fail as unknown; no execution placeholders or game adapters were added.

- Connector: CONNECTOR kind, Void evaluation type; required Any parameter
  `psi.spellparam.target` (historic `_target`); remaps to its target regardless of
  incoming side; no metadata contribution.
- Cross: CONNECTOR kind, Void evaluation type; required Any parameters
  `psi.spellparam.from1`, `psi.spellparam.to1`, `psi.spellparam.from2`,
  `psi.spellparam.to2`, corresponding to in1/out1/in2/out2. All four must be enabled
  and distinct. When out1's opposite equals incoming lookup direction, use in1;
  otherwise when out2's opposite matches, use in2; otherwise OFF. Complexity 1.
- Existing SpellParameter.side full-name precedence applies to both components.
- A compile-local Set deduplicates redirector metadata across entries, consumer
  parameters and repeated traversals. On first encounter the walker contributes
  metadata and checks all required/duplicate sides before remapping, including
  inactive channels. OFF required target reports `psi.spellerror.unsetparam` at
  the redirector; enabled lookup ending empty/outside or without a matching cross
  channel reports `psi.spellerror.nullparam` at the consumer. Duplicate enabled
  sides report `psi.spellerror.samesideparams` at the connector.
- Each individual lookup tracks a map from Action identity to incoming Side set.
  Revisiting the same cross through a different channel is legal; repeating a
  pair throws `psi.spellerror.loop` without coordinates, matching source SpellGrid.
- Existing HashSet dependency traversal, Action hashes and shared Action removal/
  append/dependency-revisit ordering remain intact.

Source comparison used PieceConnector, PieceCrossConnector,
SpellGrid.getPieceAtSideWithRedirections and SpellCompiler.buildRedirect under
E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi. Both source component hashes
were previously verified by the controller in controller-task-4-source-baseline.json.

## Tests and TDD evidence

Before production edits, 16 codec-round-tripped tests were written to catch absent
registration/redirection, wrong opposite mapping, premature OFF/null handling,
coordinate-only loop detection, missing side validation, duplicate metadata and
execution of connector cells. Expected output literals were derived from manually
placed fixture values and source entry scan order, not from the remapper.

The initial offline run did not execute tests because plugin dependency resolution
cache was incomplete. It is **not** TDD RED evidence. Controller-authorized online
resolution populated the existing locked, strictly verified cache. The subsequent
offline RED actually executed 16 tests, all failing from `unknown_piece` or exact
error assertions expecting loop/unsetparam/nullparam/invalidparam/samesideparams
instead of unknown_piece. This occurred before any production changes. GREEN then
executed all 16 with zero failures/errors/skips.

Two focused mutation cycles independently demonstrate subtle behavior coverage:

1. Replace incoming-side tracking with a fixed OFF key, effectively tracking only
   the cell. The legal cross revisit test fails with `psi.spellerror.loop` (1/1).
   Restore source: all 16 pass.
2. Return null for remapped OFF before invoking the validation walker. Required
   ordinary and cross OFF tests fail with expected unsetparam but actual nullparam
   (2/2). Restore source: all 16 pass. All mutation changes were removed.

The test suite includes direct/one/two connectors producing literal `7.0`; all four
ordinary output directions (`19.0`); redirected real Sum (`1.5 + 2.5 = 4.0`);
ordinary OFF, empty/outside targets, aliases/full-name precedence, ordinary loop;
both cross channels in four orientations with literal `11.0`/`23.0` entry order;
legal second-channel traversal yielding `17.0`; repeated cross channel loop;
two parameters of one consumer yielding `[23] 11.0`; unmapped valid cross input;
every disabled cross parameter; all six duplicate side pairs; all four full-name
parameters overriding aliases; and final resolved Number type validation. Tests
assert cross complexity once and exact executable Action counts, so redirectors
cannot be inserted as no-op executable dependencies. Existing Number/Sum/Debug
and compiler/execution tests remain intact, except removing the superseded
assertion that connector must be unknown. Unknown trick_explode remains asserted.

All offline Gradle commands below use process-only
JAVA_HOME=E:/codex/.tools/java/jdk-25.0.2 and
JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC, retaining existing test heap,
versions, dependency locks and strict verification. Local ignored helper
build/task4-verify.ps1 runs the listed arguments followed by
`--offline --no-daemon --max-workers=1`; online recovery commands omit only
`--offline`. Every log, Gradle exit code and XML snapshot has a unique task4-
prefix under .superpowers/sdd/2026-10-06-psi-legacy-compiler/evidence.

| Evidence prefix | Arguments (plus flags above) | Gradle exit | Actual result |
| --- | --- | --- | --- |
| 01-behavior-red | test --tests '*SpellConnectorTest' | 1 | No tests executed; absent cached plugin dependencies (javapoet/httpmime/httpclient/listenablefuture). Not TDD RED. |
| 02-cache-recovery | test --tests '*SpellConnectorTest' (online) | 1 | Cache resolution succeeds; 16 tests, 16 expected missing-behavior failures. |
| 03-behavior-red | test --tests '*SpellConnectorTest' --rerun | 1 | Offline actual RED: 16 tests, 16 failures, 0 errors/skips; missing registered connectors. |
| 04-behavior-green | test --tests '*SpellConnectorTest' | 0 | 16/16 pass with real redirectors and walker. |
| 05-coordinate-only-mutation-red | test --tests '*SpellConnectorTest.crossConnectorLegalSecondChannelOnSameWalkIsNotALoopAndCountsOnce' | 1 | 1/1 fails with loop for a legal second channel. |
| 06-side-aware-restored-green | test --tests '*SpellConnectorTest' | 0 | Restored pair tracking; 16/16 pass. |
| 07-remap-before-validation-mutation-red | test --tests '*SpellConnectorTest.ordinaryConnectorOffFailsAtConnectorBeforeRemapping' --tests '*SpellConnectorTest.crossConnectorChecksAllRequiredParametersBeforeChannelSelection' | 1 | 2/2 fail: expected unsetparam, actual nullparam. |
| 08-validation-first-restored-green | test --tests '*SpellConnectorTest' | 0 | Restored walker-first validation; 16/16 pass. |
| 09-format-apply | spotlessJavaApply | 1 | Spotless provisioning/serialization failure before formatting. |
| 10-format-diagnostic | spotlessJavaApply --stacktrace | 1 | Same reproducible failure; full stack trace saved. |
| 11-format-no-cache-diagnostic | spotlessJavaApply --no-configuration-cache --no-build-cache --stacktrace | 1 | Same failure; Gradle cache switches do not resolve it. |
| 12-format-online-diagnostic | spotlessJavaApply --stacktrace --info (online) | 0 | Downloads jsr305:3.0.2 POM/JAR; formats actual changed files. |
| 13-format-offline-restored | spotlessJavaApply --rerun-tasks | 0 | Both formatting tasks actually execute successfully offline. |
| 14-directed-final | test --tests '*SpellConnectorTest' spotlessCheck | 0 | 16/16 pass; Spotless succeeds. |
| 15-full-test-build | test build | 1 | 100/100 actual tests and runtime JAR generated; Checkstyle dependency resolution cache still incomplete. Not full build success. |
| 16-inspection | python existing inspect-delivery.py | 0 | 100 test reports and real Java 8 JAR valid; does not assert Checkstyle/build completion. |
| 17-checkstyle-cache-recovery | checkstyleMain checkstyleTest --info (online) | 0 | Strict locked Checkstyle resolution populated; both checks execute successfully. |
| 18-full-test-build-final | test --rerun build | 0 | Final offline complete build: actual 100 tests, 0 failures/errors/skips; all build/check tasks succeed. |
| 19-inspection-final | python existing inspect-delivery.py | 0 | Fresh final reports/artifact inspection: 100 tests in nine suites, all Psi runtime base classes major 52, no client/LWJGL/Angelica GLSM links. |
| 20-self-review | git diff --check; git status --short | 0 | No whitespace errors; only six intended delivered files. Git reports the configured LF-to-CRLF normalization notice for parity Markdown. |
| 21-staged-review | git diff --cached --check/stat/name-only | 0 | Six intended files, no staged whitespace errors. |
| 22-commit | git commit -m 'Implement connector and cross connector spell redirection' | 0 | Local commit created successfully. |
| 23-final-status | git status --short; git show --stat --oneline HEAD | 0 | Clean working tree; commit contains exactly the six delivered files. |

Formatting helper snapshots (09/10/11/13) and initial configuration-failure XML
snapshot (01) contain earlier reports copied by the helper; these are not claimed
as fresh executed tests. Online non-test recovery/inspection steps do not create
new JUnit XML. Final actual XML is archived in task4-18-full-test-build-final-xml.

Final-run freshness: task4-18 uses the task-specific `test --rerun` option, and its
log records `:test` executing (not UP-TO-DATE), yielding fresh 100-test XML. The
compile, jar/downgrade/reobf, Checkstyle and Spotless task outputs are UP-TO-DATE
in that final invocation; the lifecycle `check` and `build` complete successfully.
The unchanged final source had already generated the runtime JAR during task4-15,
both Checkstyle tasks actually executed in task4-17, and both Java format tasks
actually executed offline with --rerun-tasks in task4-13. task4-14 compiled the
formatted source and checked formatting with unchanged outputs. No source change
occurred between those steps and task4-18/19. Thus final success relies on valid
Gradle up-to-date outputs for those tasks, not a claimed forced rebuild of them.

## Environment diagnostics and inherited notices

Systematic debugging recorded stable Spotless failure at
FormatterStepSerializationRoundtrip.writeObject:74, through HackClone,
ConfigurationCacheHackList and Gradle input fingerprinting. Disabling both Gradle
caches did not change it. The hypothesis of missing formatter provisioning
dependencies was tested by changing only offline resolution: online --info
recorded jsr305:3.0.2 POM/JAR downloads and success, followed by successful offline
forced formatter execution. This is a resolution cache problem presenting as a
secondary serialization-state exception, rather than a project formatter change.

The first full build failed resolving locked commons-collections:3.2.2 offline.
Online Checkstyle recovery recorded missing parent metadata downloads
commons-parent:39 and apache:16 and succeeded; subsequent complete offline build
succeeded. No cache directories were deleted, verification regenerated, versions
changed, or build/lock files edited to work around either failure.

Final build output retains the inherited recommendation to replace Eclipse JDT
`4.19.0` with `4.19` and the `indentWithSpaces` deprecation recommendation for
`leadingTabsToSpaces`. These are disclosed nonblocking upstream notices; output
is not described as warning-free.

## Changed files and self-review

Six delivered tracked files:

- src/main/java/vazkii/psi/common/spell/PieceRedirector.java
- src/main/java/vazkii/psi/common/spell/SpellCompiler.java
- src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java
- src/test/java/vazkii/psi/common/spell/SpellConnectorTest.java
- src/test/java/vazkii/psi/common/spell/BasicSpellPiecesTest.java
- docs/parity-status.md

Self-review rechecked source walker-before-remap order, incoming-side convention,
pair-based loop detection, cross-channel directions, full-name/alias handling,
validation coordinates, metadata scope, final type acceptance and excluded
connector execution. All 16 new tests were written and failed before implementation;
mutation failures have been restored. Existing HashSet/Action/hash mechanics are
unchanged, with all prior tests passing in the final full suite. No task-scope
correctness concern was found. No plan, energy document, entry point, dependency,
lock, verification metadata or build/toolchain file was modified. Commit is local;
no push or publication.

Remaining acceptance still means all **173 components and all current content**.
Raw NBT Action hashing versus source canonical toNBT hashing can still change
sibling dependency order for aliases/extension tags; the existing tracked parity
document's full-content sibling ordering/observable execution acceptance item is
preserved, and the foundation ledger was not modified. Five isolated behaviors
do not settle that parity or constitute a complete port. Game/CAD/world/caster,
energy, prediction, delay, handlers, permissions and player/config/unlock adapters
remain outside this task. No client/dedicated-server launch is claimed.

Final runtime JAR SHA-256 from inspection:
15dba9bba5b871dfb86c131defe7a38f8a6d8d27dde5cfc408e08bd4525d308a.

Local commit: 6dae4ab8316dd01e47715be48e43e63e6e9da848 —
Implement connector and cross connector spell redirection.
