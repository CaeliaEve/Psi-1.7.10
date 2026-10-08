# Player energy validation scope

This gate covers isolated common persistence and numeric energy calculations for
the approved Psi 110 backport. Task 1 and task 2 passed independent specification
and quality review, as did task 3. The overall review and its final regression
re-review passed. It does not establish
a playable mod or complete PlayerData/CAD integration.

The later [energy runtime checkpoint](energy-runtime-validation.md) applies these
calculations to real Forge players/CAD/events and adds three synchronization
messages. The historical numeric evidence below is unchanged. Precise incoming
damage hooking and actual game/multiplayer/render acceptance remain open.

| Class | Verified behavior |
| --- | --- |
| PlayerPsiState | Fresh energy/cooldown/overflow defaults 0/0/false; original NBT numeric/default reads; five Double anchors and one Int anchor; known energy tag updates; unknown root/nested extensions; lazy customData and detached read/write/copy/getter/setter boundaries. |
| PsiRegeneration | Cooldown decrement before recovery; CAD-first allocation including one/odd recovery points; configurable order/rate/limits; overflow healing cost; repeated recalculation from snapshots; source early return retaining results when cooldown becomes nonzero. |
| PsiEnergyDeduction | Player payment before battery query; maximum cooldown; real battery deficit/remaining balance; normal and loop overflow damage; shatter and existing overflow; present infinite CAD shortcut; source damage deduction formula with positive guards and available-energy cap. |

`Result.becameOverflowed` signals execution of the positive non-shatter overflow
branch, including repeated overflow while already overflowed. It can inform the
later damage/sync adapter. `Result` holds immutable scalar values; no mutable state
or battery object is retained. A non-null battery callback identifies a present
CAD, including an empty battery; without a callback there is no CAD shortcut.

## Evidence

The [task 1 report](reviews/energy/task-1-report.md),
[task 2 report](reviews/energy/task-2-report.md) and
[task 3 report](reviews/energy/task-3-report.md) distinguish class-absence assertions,
direct behavioral failures and passing real tests. Task 1's intermediate missing
reflection-method failure is explicitly excluded from persistence behavior RED.
Task 3's initial zero-only guard fixture passed the zero-returning inert stub;
its separate negative-return stub run is recorded separately. The final suites use
direct calls, native NBTTagCompound and a balance-changing battery fixture, with
literal expected outcomes rather than mocks or a copied expectation algorithm.

The final [offline build log](reviews/energy/evidence/energy-fix1-04-full-test-build.log)
records `gradlew.bat test --rerun build --offline --no-daemon --max-workers=1`,
`BUILD SUCCESSFUL` and [exit 0](reviews/energy/evidence/energy-fix1-04-full-test-build.exit).
The saved [JUnit XML directory](reviews/energy/evidence/energy-fix1-04-full-test-build-xml/)
contains **135 tests, zero failures/errors/skips**, across twelve suites. The three
energy suites account for 7 + 14 + 14 = 35 tests. `:test`, Java Spotless and test
Checkstyle actually ran; unchanged runtime JAR/reobfuscation and main checks were
up-to-date. The log reports 5 executed and 24 up-to-date actionable tasks. Convention/setup
Gradle tasks marked SKIPPED are distinct from JUnit tests; no JUnit test was skipped.

The [final artifact inspection](reviews/energy/evidence/energy-fix1-05-inspection.json)
confirms those XML counts and **33 runtime base classes at major 52 (Java 8)**,
including both deduction classes. Psi/common classes contain no direct Minecraft
client, LWJGL or Angelica GLSM links. Unit tests run against the native JDK 25
compile outputs; the downgraded/reobfuscated Java 8 runtime artifact is inspected
separately. Neither check proves dedicated-server or client launch behavior.

Runtime JAR: `build/libs/psi-1.7.10-0.1.0-foundation.jar`.
SHA-256: `849fc98d4b622c7e116c2b02310f4b250ca72a50719511aaae740da48d2ea572`.
Code commits: state `d804370`, regeneration `a114e68`, deduction `9ecde1e`.
The [overall review](reviews/energy/energy-review.md) accepted the isolated scope
with zero Critical/Important findings. Test-only fix `a4a8cdb` adds the literal
`damageDeduction(500, 500, 0.7F) == 6` regression: an executed temporary `0.02F`
mutation failed with actual 7, then the restored production formula passed.
The [fix report](reviews/energy/energy-fix1-report.md) and
[re-review](reviews/energy/energy-fix1-review.md) record acceptance, unchanged
production/JAR bytes and the retained formatter maintenance deferral. The earlier
task 3 delivery recorded 134 tests; the final follow-up adds one test.
The [source baseline](reviews/energy/evidence/source-baseline.json) identifies the
four unchanged source files used for the energy rules. Delivery hashes and source
checks are saved with each report. Strict dependency verification, locking and the
Forge/Angelica/GTNHLib build versions are unchanged.

Existing Eclipse JDT version normalization and Spotless `indentWithSpaces`
deprecation notices remain in the logs. Output is not warning-free. They retain
the deferred disposition in [compiler validation](compiler-validation.md), as does
the existing LWJGL timestamp/SNAPSHOT verification-writer constraint. No dependency
cache deletion, version change or verification bypass was needed for this plan.

## Integration gates

Real Forge binding through IExtendedEntityProperties, canonical/legacy import,
modifiable 5000/25 attributes, the mutable custom-data API and distinct death/
dimension Clone paths are now covered by [player binding validation](player-binding-validation.md).
The real EntityConstructing fixture confirms safe registration before inventory/
profile initialization. This raises the storage/lifecycle evidence; CAD application,
hurt ordering and synchronization below remain separate gates.

The actual cancellable Forge regeneration event must forward all numeric settings.
Cancellation prevents applying event cooldown, player/CAD regeneration and overflow
healing, while retaining earlier capacity truncation. The CAD capacity `-1` tick
fill branch and stored energy `-1` deduction shortcut require separate fixtures.
Real CAD ItemStack battery/efficiency/component definitions, both event buses,
server tick and LivingHurtEvent, game-thread packet dispatch and
SimpleNetworkWrapper synchronization remain absent.

The numeric helper mutates state and returns damage, but performs no world attack.
The server adapter must verify the original observable order around actual damage,
overflow marking, nested hurt callbacks and synchronization, rather than treating
a scalar result as complete event parity. Source integer arithmetic is retained;
these fixtures do not comprehensively characterize integer extremes, malformed
snapshots or arbitrary callback returns. Definitions and all extension events
remain full-content acceptance gates.

The subsequent [CAD checkpoint](cad-validation.md) implements 36 static definitions,
actual CAD ItemStack batteries and Forge stat/default-creative/addon events.
It does not yet apply these numeric player helpers to world hurt, cancellable
player recovery or synchronization. The source ordering gate above remains open.

Client, dedicated-server, multiplayer, actual casting, HUD/GUI and Angelica/Iris/
SDL rendering have not been run. The target remains all **173 components and all
current content** in [approved design](approved-design.md); the existing compiler
still contains five real component behaviors. See [parity status](parity-status.md).
