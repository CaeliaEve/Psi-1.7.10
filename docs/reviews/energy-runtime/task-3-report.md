# Task 3 implementer report — real energy networking and FML integration

Status: DONE. Worktree E:/codex/Psi-1.7.10, branch port/legacy-foundation.
Dispatch BASE: d006f973a0f37b3c9e12a6530232578755e3565c.
Evidence root: .superpowers/sdd/2026-10-08-psi-legacy-energy-runtime/workspace/evidence/task-3/.
No push, merge, publication, dependency/lock modification, or controller plan staging.

## Implementation

- Real SimpleNetworkWrapper on psi; full=0, deduction=1, overflow=2, all CLIENT.
  Each message has a distinct actual handler class to avoid Forge's pipeline-name collision.
  Handlers only delegate the received context.netHandler/message to the injected proxy and return null.
- Public noarg native decoder lifecycle with private payloads and payload validity checks.
  Full NBT is deeply copied on construction, decode and snapshot. Primitive messages snapshot their values.
  A failed/truncated decode cannot be applied. Inbox snapshotting also isolates later decoder-object reuse.
- Full application captures old available energy before reading state; deduction captures the old local value,
  writes current/cooldown, sets deductTick and applies source signed-int arithmetic/clamp order.
  Overflow only changes its flag. Unknown NBT extensions, anchor fields and addon custom data survive full sync.
- PsiPlayerEnergyView is owned by properties and never enters PlayerPsiState serialization. The first tick after
  deduction clears deductTick without replacing last; subsequent ticks capture current. Animations become invalid
  at elapsed20 and are removed on the following tick, preserving the source cleanup order.
  Runtime wraps its existing energy section so cancel/infinite early returns still complete normal view tracking.
- ClientEnergyInbox uses a synchronized connection-scoped FIFO. Worker threads snapshot/enqueue only; drain
  applies to real current properties on the calling game thread. Connected/disconnected lifecycle clears old
  work; null player/handler waits without applying; stale enqueue is rejected. A stale Minecraft play handler
  during a new connection's setup refuses drain without clearing the new connection's pending initial full.
- CommonProxy explicitly rejects client reception. @SidedProxy injects ClientProxy, which installs actual FML
  connection/disconnection listeners and ClientTick.START drain with Minecraft's current handler/thePlayer.
  Common/API/entry contain no direct Minecraft client/LWJGL/GLSM symbols.
- NetworkPlayerPsiSync sends all three native packets only on the server to the owning EntityPlayerMP.
  PsiPlayerGameplay idempotently installs PlayerTick.END plus login/respawn/dimension full-state events on the
  real FML bus. No ordinary hurt, armor/loopcast/Eidos, HUD, or placeholder gameplay listeners were installed.
- Psi.preInit retains prior registrations and initializes networking/gameplay/proxy hooks.
  mcmod.info description uses the exact requested partial-implementation wording.

## Tests and actual boundaries

Seven PsiEnergyNetworkTest cases execute release8 LegacyEnergyNetworkScenarios with a fresh downgraded
production tree through the existing official Forge transformer launcher, without Psi transformer exclusions.
The tests use the wrapper's actual registered SimpleIndexedCodec/FMLIndexedMessageToMessageCodec in
EmbeddedChannel; they do not replace registration/codec/send with spies. Native MP, NetHandlerPlayServer,
NetworkManager and actual NetworkDispatcher route outbound data into an owning embedded native channel.
A neighboring native MP channel stays empty. Every test-owned ByteBuf/FMLProxyPacket payload is released.

Literal wire/application assertions include full321/cd7/overflowtrue/addon8/anchor12.5/unknown extension,
deduction prev321/current-9/cd4 with both shatter flags, and both overflow flags. They read actual wire
ByteBuf boundaries and decode fresh message instances. All three discriminator-only truncated frames fail
through the native codec and yield no message. Client application asserts initial77 to full321, and initial77
with deduction previous100/current30/cd4 to last77/current30/deductTick/animation100,70,20,true. Negative,
zero, over-current and overflowing signed-int differences obey literal source-worked expected values.

The production inbox is exercised from a real worker thread and drained on the test/game thread, with FIFO,
null player/handler waiting, real old/new identities, stale enqueue, disconnect cleanup, and decoder-object
reuse for all three packet types. Registered actual client handlers receive native-codec messages; native
NetHandlerPlayClient and real FML connected/disconnected events drive ClientProxy's lifecycle. Properties
and message application are real production implementations, not callback spies. Native Minecraft startup
and the actual Minecraft singleton game loop are not exercised; queue drain is called directly for the
headless thread/application assertions. Actual ClientTick.START singleton integration is implemented and
source/side-reviewed, not claimed as a launched-client acceptance test.

FML PlayerTick.START leaves0 and END changes0 to25 once after two preInit calls. Login, respawn and dimension
real events produce exactly one full payload each on the native MP channel. Native END produces an actual
deduction payload. Runtime overload emits overflow then deduction on the owner channel. A client-side world
causes all three NetworkPlayerPsiSync operations to leave outbound empty. Existing runtime Forge cancellation,
source damage ordering, canonical persistence, stat and CAD cases remain in the complete suite.

ModContractTest now child-defines Psi common/API classes with denied client/LWJGL/GLSM classes, loads and
initializes entry/CommonProxy, explicitly asserts server-proxy rejection, and scans fresh Java8 common/API/entry
constant pools for direct forbidden symbols. External final JAR audit checks every base class and prior test names.

## TDD chronology and environment issues

All Gradle evidence directories contain command-environment.txt, complete log.txt, exit.txt and XML when
available. Their commands are the recorded direct ./gradlew.bat invocations, launched by workspace/run-task3.ps1.
Environment for every Gradle run:
JAVA_HOME=E:/codex/.tools/java/jdk-25.0.2; PATH prepended with that JDK bin;
JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC; --offline --no-daemon --max-workers=1.
Existing tests keep min16m/max128m, maxParallelForks1 and forkEvery1. build.gradle.kts is unchanged; predecessor
heap-root evidence and its native shutdown-hook diagnosis remain intact.

1. red-initial and red-behavior: exit1 during fixture compilation. Native INetHandler requires onNetworkTick and
   onConnectionStateTransition in addition to onDisconnect; the fixture was completed from the actual interface.
   These are not behavior RED. XML copied by the runner in these early failed-compilation directories is stale
   prior Gradle output, not tests executed during these runs. red-initial's historical 19-suite/164-test XML serves
   only as a baseline name inventory in the independent final audit.
2. red-behavior-2: `test --tests '*PsiEnergyNetworkTest' --rerun ...`, exit1, four actual assertion failures:
   missing full NBT wire payload; decoded full expected321/actual77; inbox drain expected321/actual77;
   real FML END expected25/actual0. Minimal no-behavior message/application/inbox/view signatures and the actual
   registered wrapper infrastructure permitted native behavior assertions; actual payload/application/tick code
   was added only afterward. Full pre-implementation src snapshot is red-source/src, with tracked diff/status.
3. red-transport-handlers: same focused command, exit1, 6 tests/3 failures. Two qualified production assertions:
   native MP full outbound expected nonnull/actualnull; registered client handler drain expected321/actual77.
   Snapshot red-transport-source/src contains no-op transport/proxy enqueue before implementation.
   Its other failure was a fixture environment problem, not production RED: FML codec exceptionCaught tried
   initializing FMLRelaunchLog with side=null, swallowing a genuine DecoderException (XML includes Netty's
   user exceptionCaught warning and the original IndexOutOfBoundsException). Actual Forge source calls side.name;
   the already accepted MP fixture initializes this relaunch-side context. The network fixture now likewise sets
   its test-only native side=SERVER before exercising logging. No production accommodation or dependency change.
4. red-lifecycle: `test --tests '*PsiEnergyNetworkTest.fmlLifecycleSendsFullStateOnTheNativeOwnerChannel' --rerun ...`,
   exit1, one actual assertion that a FML lifecycle event produced no full native outbound payload.
   Source snapshot red-lifecycle-source/src precedes actual lifecycle listeners/transport implementation.
5. green-network: focused network command, exit0, 7/7.
6. red-supplemental: two explicit test filters for inbox and CommonProxy, exit1, two actual assertions. These are
   supplemental mutation checks, not claimed as original pre-implementation TDD: snapshot() temporarily returning
   its mutable decoder object produced expected321/actual999; temporarily empty CommonProxy.enqueue failed the
   expected IllegalStateException assertion. Mutant src is red-supplemental-source/src; correct sources were restored.
7. green-reviewed: `test --tests '*PsiEnergyNetworkTest' --tests '*ModContractTest' --rerun ...`, exit0, 10/10.
8. Controller self-review identified an incorrect mismatch-drain clear: the accepted FIFO belongs to the new active
   identity, while Minecraft can still expose an old handler. The earlier test incorrectly expected loss of new
   deduction data. Corrected test expects no old-handler application followed by fresh-handler current20.
   red-connection-mismatch: inbox-only command, exit1, expected20/actual321. Snapshot red-connection-mismatch-source/src.
   Removing only mismatch pending.clear yields green-connection-mismatch: same command, exit0, 1/1. This real bug RED
   is independent of the earlier decoder-reuse supplemental expected321/actual999 mutation.
9. Intermediate format-clean was successful. Final-format-clean and final-full first completed all172 tests, but
   build failed two checkstyle AvoidStarImport violations in PsiNetwork. Fixed explicit imports in production and
   the new fixture; self-review also removed an extra metadata EOF blank line. These are style fixes, not behavior RED.
10. final-format-clean-2 and final-full-2 below provide the successful final clean verification. No source changed afterward.

## Final verification

`./gradlew.bat spotlessApply clean --offline --no-daemon --max-workers=1`
final-format-clean-2: exit0, BUILD SUCCESSFUL, 8s.
Then, before the following Gradle configuration, both outputs were explicitly absent:
E:/codex/Psi-1.7.10/build/classes/java/main and E:/codex/Psi-1.7.10/build/tmp/downgradeMainClasses/main.
Proof: final-2-outputs-absent-before-configuration.txt (both absent=True).

`./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1`
final-full-2: exit0, BUILD SUCCESSFUL, 1m31s; spotless/checkstyle/check/build complete.
XML: 20 suites/172 tests, zero failures/errors/skips. All prior 19 suites/164 test names retained. New network7
plus the additional ModContract rejection1 account for the increase; existing baseline test names remain.
Final checkstyle reports copied to final-full-2/checkstyle/.

`python .superpowers/sdd/2026-10-08-psi-legacy-energy-runtime/workspace/audit-task3.py`
exit0; final-bytecode-xml-audit.txt and final-audit-command-environment.txt record interpreter/command/output.
Published psi-1.7.10-0.1.0-foundation.jar: 69 base classes all major52; 67 common/API/entry classes scanned,
zero direct client/LWJGL/GLSM symbols; 38 optional versioned classes. SHA256:
6a58ec553999ce1e48fed413d5b1fadb35e3db1227ad0817955e93eef481ad2f.
The audit's initial glob included the intentionally untransformed *-predowngrade.jar (major69) intermediate;
that failed script selection is preserved in audit-initial-included-predowngrade*.txt and is not a production
JAR failure. Final audit excludes source/dev/predowngrade intermediates and checks the actual distributed JAR.

`git diff --check -- src`: exit0, final-git-diff-check*.txt.
Inherited GTNH Eclipse version recommendation and indentWithSpaces deprecation remain. Native Netty reports
its JDK direct-buffer fallback. Deliberately malformed codec cases emit expected Forge DecoderException logs.
Git emits its existing LF-to-CRLF notice for metadata. This output is not claimed warning-free.

## Changed files and self-review

New production: common/CommonProxy.java; client/ClientProxy.java, ClientEnergyInbox.java;
common/network/PsiNetwork.java; common/network/message/EnergyMessage.java, MessageDataSync.java,
MessageDeductPsi.java, MessagePsiOverflow.java; common/legacy/player/NetworkPlayerPsiSync.java,
PsiPlayerGameplay.java, PsiPlayerEnergyView.java.
Modified production: Psi.java, PsiEnergyRuntime.java, PsiPlayerProperties.java, resources/mcmod.info.
New tests: PsiEnergyNetworkTest.java, LegacyEnergyNetworkScenarios.java.
Modified tests: ModContractTest.java, LegacyForgeFixtureRuntime.java (side injection and scenario routing).
No other production/test/toolchain files were modified. Controller docs are not staged.

Self-review covered literal wire order and both boolean values, NBT/decoder object aliasing, truncated packets,
thread mutation versus FIFO drain, connection switching and delayed old lifecycle events, initial login waiting,
source signed-int clamp/lifetime rules, owner-only native routing, native FML idempotence, denied-client loading,
Java8 base bytecode and all predecessor test names. The connection mismatch bug and import/EOF style issues
were corrected with their evidence retained. No unresolved correctness concern remains in this task scope.

No actual game/client startup, dedicated-server startup, live multiplayer, or Angelica/LWJGL rendering acceptance
was executed or is claimed. Headless native fixtures/embedded codecs and production queues are the automated
acceptance boundary of this implementation, not a replacement claim for later launched-game validation.

## Commit evidence

Commit dfef1e2c635edb24ffa1b3da238e1818f946f2de — feat: synchronize player energy through Forge networking.
Exactly 19 src code/test/metadata files committed; staged-files.txt and staged-diff-check*.txt record the scope
and exit0. commit-log.txt/commit-exit.txt record commit exit0. No push. Post-commit git status contains only the
controller's preexisting docs/superpowers/plans/2026-10-08-psi-legacy-energy-runtime.md modification, unstaged.
Report and workspace evidence remain local. No controller evidence/document file was staged.
