# Task 2 implementation and interrupted-test recovery report

Status: DONE. Original dispatch/base remains
514b6d1a440c7d498ea78947506cd5d67104bb8f on port/legacy-foundation.
Task 1 was accepted and has not been reimplemented. Commit is recorded below
after staging/self-review. No push, merge or release was performed.

## Delivered behavior

- RegenPsiEvent is a real @Cancelable Forge Event, independent of CADStatEvent.
  It snapshots player capacity/current/rate/overflow/cooldown before querying
  actual CAD capacity/stored energy, preserves actual ItemStack/player/properties
  identity, and delegates every modifier/numeric operation to the accepted
  PsiRegeneration rather than copying its algorithm.
- PsiEnergyRuntime.tick caps first, selects the unique native CAD, and bypasses
  event/cooldown/overflow/save/sync for OVERFLOW capacity=-1. Otherwise actual
  EventBus cancellation gates CAD regeneration, player apply, overflow healing,
  cooldown and conditional player sync/save. Battery-only changes do not produce
  player sync/save. An addon setting cooldown back to 3 retains already computed
  player regeneration.
- PsiEnergyRuntime.deduct retains the accepted prepare phase: previous energy,
  owner lookup, unique stored=-1 early exit, energy/cooldown, actual CAD payment,
  server attackEntityFrom, overflow marking, requested owner-MP overflow sync,
  deduction sync reading live state, then server snapshot save. It uses real
  DamageSource("psi_overload") with bypass armor/absolute/zero exhaustion. Hurt
  listener mutations to energy=3/cooldown=9 reach deduction sync and saved NBT.
  Canceling hurt keeps the overflow flag. Client, ordinary server player, missing
  weak owner, duplicate CAD, shatter and syncRequested=false paths are covered.
- damage delegates the accepted double 0.02 computation to player-limited shatter
  payment with cooldown 20, without recursive overload or extra CAD consumption.
- PsiPlayerProperties.save writes an independent state.write snapshot into real
  server entity data PlayerPersisted/PsiData, preserving other-mod keys. Client
  and null owner do not write. Existing IEEP serialization/load are unchanged.
- PlayerPsiSync is an explicit injected boundary contract with no default noop.
  The test recording implementation proves runtime boundary payload/order; it
  does not claim network delivery, codec or SimpleNetworkWrapper acceptance.

## Actual native test coverage

Current PsiEnergyRuntimeTest has 3 outer JUnit tests executing 12 named real
scenarios (not 12 outer tests):

1. regeneration group: regen, cancel, infinite, allocation.
2. hurt group: hurt, hurt-live, hurt-cancel, hurt-loop, hurt-overflow.
3. boundaries group: damage, boundaries, save.

All original 11 scenarios remain. Recovery self-review split the combined
initial-overflow/loopcasting case: hurt-loop now starts overflow=false and checks
1.4F with denominator 50; new hurt-overflow starts overflow=true independently
and checks 0.56F with denominator 125. This is additional protection of existing
production behavior, added after implementation; it is not claimed as an
implementation-before-test RED.

Important literal expectations checked against task brief and modern source:
6000->5000 canceled with cd4/overflowtrue/raw10 unchanged/no save; infinite
10->5000 without RegenPsiEvent; capacity100/raw90/player100->raw100/player105;
battery-only raw90->100 with player5000/no save/sync; no-CAD 4990/cd1/overflowtrue
->5000/cd0/overflowfalse; addon cd3 retains player100->125; deduct100 from
player20/raw10 -> player0/cd7/raw0 and 0.56F before overflow marking; live hurt
mutation -> deduction previous20/current3/cd9; damage3/player200/total5000
->deduct200/cd20/shattertrue/raw10 unchanged. Existing double0.02 regression
remains in the accepted 18-test deduction suite.

Fixture uses native MinecraftServer construction, real WorldServer and
EntityPlayerMP, player login-protection initialization and health20, actual
attackEntityFrom/damageEntity (neither overridden), real EventBus listeners,
ItemCAD/ItemStack/NBT and explicit player entity data. Native fixed spawn avoids
unrelated terrain search; snooper Timer is stopped; only chunk disk IO is replaced
with an in-memory real AnvilChunkLoader subclass obeying native casts. World
unload/region handle cleanup is test-only. Official EventSubscriptionTransformer
loads release8 fixtures and fresh downgraded production; no Psi transformer
exclusions/fake events were introduced.

These are headless native method/event tests, not a game launch, server game
loop, client/multiplayer session, network acceptance or Angelica render test.
No network implementation or ordinary incoming LivingHurt hook was added.

## Preserved TDD evidence audit

All prior directories, commands, exits, logs/XML and task-2-evidence-index.json
are retained without rewriting history. Each production RED below is an actual
assertion failure rather than missing-class/compile scaffold failure:

| Saved record | Exit / XML | Actual leading evidence |
| --- | --- | --- |
| evidence/task-2-red | 1; 1 test/1 failure | regeneration expected5000, actual4990 |
| evidence/task-2-hurt-red-3 | 1; 2 tests/1 failure | must enter actual LivingHurtEvent expected1, actual0 |
| evidence/task-2-damage-red | 1; 3 tests/1 failure | damage expected player0, actual200 |
| evidence/task-2-hurt-green-2 | 0; 2 tests/0 failure/error/skip | regeneration and actual hurt test pass |
| evidence/task-2-damage-green | 0; 3 tests/0 failure/error/skip | damage, regeneration and actual hurt pass |
| evidence/task-2-coverage-2 | 0; 11 tests/0 failure/error/skip | prior expanded runtime coverage pass |

Common command for these records:
`./gradlew.bat test --tests '*PsiEnergyRuntimeTest' --rerun --offline --no-daemon --max-workers=1`.
The main hurt-red-3 failure is the recorded assertion, but XML also contains
suppressed temporary-directory/region IO cleanup errors; those are fixture
limitations, not additional production RED evidence. Earlier hurt-red and
hurt-red-2 RuntimeException/NPE are fixture failures, not behavior RED. The
interrupted predecessor did not leave versioned source snapshots for every
historical step, so this report audits actual saved command/XML results rather
than inventing missing intermediate source history.

## Root cause, single hypothesis and architecture decision

The interrupted implementation's targeted tests passed, while full/full-2/
full-3 ended in OOM. full-3's 3 runtime outer tests executed the original 11
scenarios; the later worker OOM means it was not full acceptance. full-4 had
AnvilChunkLoader ClassCastException in all 3 runtime tests and a later OOM; its
runtime tests did not pass. task-2-jmx also records the cast, while jmx-2 passes
targeted only. Earlier guesses about disk threads/logging and inconclusive JMX
queries are not taken as root-cause proof.

Single hypothesis before the recovery experiment: repeated fresh official Forge
bootstrap installs process-global references to each loader, so loader.close
cannot reclaim prior native bootstrap heaps; a 128m worker eventually OOMs.
Minimal instrumentation adds a weak reference per loader and measures heap
immediately after System.gc at each boundary, with OOM heap dump enabled by a
temporary init script. No heap/dependency/assertion/production behavior was changed
for this experiment. Command, exit1, log, XML, exact diagnostic launcher and
analysis script are in evidence/task-2-diagnosis.

Observed priorAlive grows from0 to14 despite explicit GC; used heap rises from
16,021,600 to122,980,912 bytes with max129,761,280. Runtime XML has 3 passed outer
tests/11 scenarios before later OOM. Strong heap-root BFS (excluding Reference.
referent weak edges) finds all15 LaunchClassLoader instances:

- ApplicationShutdownHooks sticky class root -> static hooks -> IdentityHashMap
  table -> LoggerContext$ShutdownThread.contextClassLoader -> child loader.
- java.lang.System sticky class root -> static out -> FML TracingPrintStream ->
  its class -> child loader.
- Current running loader additionally has a stack-frame root.

Shutdown hooks are registered but not running, explaining why the predecessor's
live-thread scan missed them. FMLRelaunchLog.configureLogging native source lines
54-55 confirms child-loaded stdout/stderr wrappers. Detailed sanitized class/
root paths are evidence/task-2-diagnosis/heap-roots.txt; parser/diagnosis and
baseline counts are alongside it.

Local ignored dump:
E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-08-psi-legacy-energy-runtime/evidence/task-2-diagnosis/worker.hprof
Size163,490,472 bytes; SHA-256
5FA90DBA05DE2D9308B1AF4B5F0ECFFC7E9FD1EDEC9A98B5135011D66656CCFD.
It is preserved locally for review, not staged or committed.

Controller discussed/approved architecture adjustment based on these actual
roots: Gradle Test.forkEvery=1 bounds native bootstrap to one outer test-class
process, while maxParallelForks=1, 128m heap and all checks/assertions remain.
No native logging-hook surgery, heap increase, dependency/lock/verification
change, fake player/damage/event or production accommodation was used. Temporary
diagnostic code was removed before final verification. The AnvilChunkLoader cast
repair remains limited to the separately approved test chunk-disk boundary.

## Fresh final verification

Environment for every recovery Gradle command: JAVA_HOME E:/codex/.tools/java/
jdk-25.0.2, prepended bin to PATH, JAVA_TOOL_OPTIONS
`-Xms8m -Xmx64m -XX:+UseSerialGC`. Test task continues explicit min16m/max128m.

| Evidence directory | Command | Actual result |
| --- | --- | --- |
| task-2-recovery-format-final | `./gradlew.bat spotlessApply --offline --no-daemon --max-workers=1` | exit0, BUILD SUCCESSFUL, 6s |
| task-2-recovery-green | `./gradlew.bat test --tests '*PsiEnergyRuntimeTest' --rerun --offline --no-daemon --max-workers=1` | exit0, 3/3 outer tests, 12 named scenarios, zero failure/error/skip, 36s |
| task-2-recovery-full | `./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1` | exit0, BUILD SUCCESSFUL, 19 suites/164 tests, zero failure/error/skip, 56s |

All command.txt/exit.txt/run.log and test XML are saved in the corresponding
directories under evidence/. Full build includes spotlessCheck and checkstyle.
verify-counts.ps1 independently compares every prior task-1-full suite/test count;
verify-command/output/exit and summary.json record exit0 with all18 prior suites/
161 prior tests preserved. Task2 adds one 3-test suite. No final log/XML OOM,
ClassCastException or failing/skipped tests. Existing GTNH formatting/version
advice and Netty platform fallback informational messages remain; do not describe
output as warning-free.

## Changed files and self-review

Production: api/cad/RegenPsiEvent.java; common/legacy/player/PlayerPsiSync.java,
PsiEnergyRuntime.java, PsiPlayerProperties.java. Tests: LegacyEnergyRuntimeScenarios.
java, LegacyEnergyServerFixture.java, PsiEnergyRuntimeTest.java and routing in
LegacyForgeFixtureRuntime.java. Build: build.gradle.kts (documented forkEvery only).

Self-review checks ordered player/battery/hurt/mark/sync/save boundaries, live
listener state, initial-overflow versus loopcasting, snapshot aliases, canceled
events, infinite CAD distinctions, side/owner paths, native method authenticity,
all prior suite counts and source numeric query order. No unresolved correctness
concern found in task2 scope. Existing accepted prepare/calculator/selection
production and baseline suites were not edited. No dependency/lock or controller
plan docs are staged. Final diff check and staging/commit evidence are recorded
below. Only authorized code/tests/build configuration are committed.

## Commit evidence

Commit d006f97 — feat: apply cancellable regeneration and ordered overload damage.
Full SHA is saved in evidence/task-2-self-review/commit-sha.txt. Commit exit0;
9 authorized files, 1001 insertions. Staged diff/stat/list, commit command/log/
exit/show and pre/post status are saved in that directory. `git diff --cached
--check` was clean, and post-commit `git diff --exit-code HEAD -- src
build.gradle.kts` returned0. Only the controller-owned plan checkbox changes
remain modified; they were not staged. Ignored report/evidence and local heap
dump remain outside the commit. No unresolved correctness concern within task2;
runtime fixture limitations above remain explicitly unclaimed acceptance areas.
