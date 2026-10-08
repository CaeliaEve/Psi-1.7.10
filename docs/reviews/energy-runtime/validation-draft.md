# Player energy runtime and networking validation

This stage extends the approved independent Psi 1.7.10 backport with real
player/CAD energy application and the first three client synchronization messages.
Angelica remains required. The final content target remains Psi 110 and all
173 spell behaviors; coverage is still 5 of 173 and 36 of 38 CAD components.

## Implemented behavior

- PsiAPI selects a unique actual CAD stack across the whole legacy inventory,
  including armor slots. Nonpositive stacks do not count; two positive ICAD slots
  are ambiguous even if they reference the same stack object. Reads preserve NBT
  and stack identity.
- A real cancellable RegenPsiEvent snapshots properties before CAD queries and
  delegates its arithmetic/modifiers to the accepted regeneration calculator.
  Runtime application preserves cap/query/cancellation order and actual battery
  payment. An infinite overflow stat bypasses the event and fills player energy.
- Deduction applies player/cooldown and battery payment before native server
  overload damage, then marks overflow, synchronizes live listener-modified state
  and saves an independent PlayerPersisted/PsiData snapshot. The public numeric
  deduction API retains its earlier semantics. Ordinary incoming damage charging
  has a calculation/application entry but no installed game hook yet.

- SimpleNetworkWrapper channel psi registers CLIENT full/deduction/overflow
  messages with discriminators 0/1/2. Native Forge codec/handler/owner-channel
  tests exercise independent NBT snapshots and source packet application rules.
- A client proxy owns a connection-scoped FIFO. Handlers copy messages; START
  client ticks apply them. A valid first full sync waits for player creation.
  Old-handler drains neither apply data nor erase the new connection's queue.
- FML END player ticks apply regeneration; login, respawn and dimension-change
  events send full owner state. Registration is idempotent. Nonpersistent energy
  view state tracks source interpolation and 20-tick deduction animations.

All three task specification/quality reviews and the
[overall review](reviews/energy-runtime/energy-runtime-review.md) passed without
Critical/Important findings. The overall review accepts this stage with three
deferred maintenance findings: inherited diagnostics, expected truncated-codec
stack traces and the concentrated network fixture. The controller independently
checked the saved XML, actual runtime artifact and production Git identity.

Original reports, RED/GREEN/build XML and logs, source snapshots, review packages
and heap-root text diagnosis are retained in
[the evidence archive](reviews/energy-runtime/manifest.json). Its SHA-256 manifest
preserves original record bytes; archive-records.py checks actual staged and HEAD
Git blobs. Binary heap/Gradle records remain local with size/hash identities.
No push, merge or release was performed.

## Evidence boundaries

Task 1's saved assertion RED has 21 tests with 4 failures; GREEN has 21 passing
tests. Its full build has 18 suites and 161 passing tests. Task 2's accepted final
full build has 19 suites and 164 passing tests, retaining every preceding suite.
Its three outer runtime tests execute 12 named native-player/event scenarios.

Task 3's final full build command was
`./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1`.
Saved exit0 and actual XML give **172 tests, 20 suites, 0 failures/errors/skips**.
Its seven network tests and one additional side-loading test extend the earlier
164 tests. This run follows a separate successful format/clean command; the
absence of production/downgrade output directories was captured before build
configuration. The controller confirmed all predecessor test names/counts,
69 runtime base classes at major52 and 67 common/API/entry classes without direct
client/LWJGL/GLSM symbols. All36 CAD JSONs match source/disk/JAR/HEAD bytes;
16 modern reference source hashes are unchanged. Production files match HEAD
through Git's clean filters, with both checkout and HEAD raw hashes recorded
because Java files may have Windows line-ending normalization.

Runtime artifact SHA-256:
6a58ec553999ce1e48fed413d5b1fadb35e3db1227ad0817955e93eef481ad2f.
Implementation HEAD: dfef1e2c635edb24ffa1b3da238e1818f946f2de.

Task 3's first behavior RED has four actual assertion failures after minimal
signatures. Missing INetHandler fixture methods caused earlier compiler failures;
copied old XML in those failed setup runs is not execution evidence. Native owner
transport, actual registered handlers, lifecycle full sync and decoder-reuse
snapshots have additional focused RED records. A controller-found mismatch-drain
regression has its own actual expected20/actual321 failure and passing correction.
Source snapshots are retained for these Task 3 RED steps. The first complete
build failed Checkstyle on two wildcard imports; the final full result above is
after explicit-import correction and another independent clean.

Fixtures use fresh Java8 downgraded production, release8 scenarios, official
Forge event transformation, real ItemStack/NBT, native WorldServer and
EntityPlayerMP, and native attackEntityFrom. Fixed spawn, stopped fixture snooper,
disabled login protection and in-memory AnvilChunkLoader isolate test setup and
disk IO. These build-JDK25 fixtures do not establish a Java8 game launch.

Networking fixtures exercise actual registered Forge codecs, handlers, native
owner channels and real FML lifecycle events. Controlled worker-thread queue
tests call the production drain directly on the test/game thread. The Minecraft
singleton ClientTick.START handler is implemented and inspected, but its actual
launched-client execution and reconnect races have not been exercised.

Several historical Task 2 full builds failed with OOM. Heap graph evidence traces
all 15 fresh LaunchClassLoader graphs to native Log4j shutdown hooks and FML
print streams; URLClassLoader.close cannot remove these process-global roots.
Test.forkEvery=1 now bounds native bootstrap to one test class per process while
retaining maxParallelForks=1, 16m/128m heap, assertions and predecessor counts.
The full4 run also failed with AnvilChunkLoader ClassCastException; it was not
runtime acceptance. Earlier disk/thread/JMX hypotheses are not verified causes.

The 163,490,472-byte heap dump remains local and ignored. SHA-256:
5FA90DBA05DE2D9308B1AF4B5F0ECFFC7E9FD1EDEC9A98B5135011D66656CCFD.
Text root paths, parser and diagnosis will be archived, without committing the dump.

Task 2's saved assertion failures can be inspected, but there are no exact source
snapshots for every historical step. Its strict TDD timeline cannot be independently
reconstructed. Hurt RED includes suppressed fixture cleanup errors, distinguished
from the actual behavior assertion. The later overflow-listener protection test
strengthens existing coverage and is not presented as the original RED.

Inherited Spotless/JDT advisories, generated Minecraft compiler messages and
Netty platform fallback diagnostics remain. Successful checks are not described
as warning-free output.

## Remaining gates

The precise incoming-damage hook must run after armor/blocking/potion/enchantment
reduction and before absorption. Legacy LivingHurtEvent is too early; see the
archived next-stage damage-hook research. Ordinary armor, ISpecialArmor,
resistance/enchantments, blocking, absorption and event modifiers require actual
transformed-method verification.

CAD time/vector memory/bullets/cost/casting, Rainbow/Psi colorizers, loopcasting,
Eidos, the remaining 168 spell behaviors, all other gameplay/content, GUI/HUD,
teaching/configuration and remaining messages/integrations are still open.
No actual client, dedicated-server, two-client multiplayer, casting or Angelica
rendering acceptance has been executed for this stage.
