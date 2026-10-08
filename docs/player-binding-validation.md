# Forge player binding validation scope

This gate binds the previously accepted energy state to real Forge 1.7.10
players. It covers storage, watched attributes, construction and engine Clone
paths. It does not establish client, dedicated-server or multiplayer startup.
Both independent task reviews and the [overall review](reviews/player-binding/binding-review.md)
accepted this scope with zero Critical/Important findings. No final repair wave
was required; inherited toolchain maintenance remains separately deferred.

The later [energy runtime checkpoint](energy-runtime-validation.md) adds actual
regeneration/overload application, server snapshots, client views and three-message
FML synchronization. The historical storage/Clone evidence below is unchanged;
actual game/server/multiplayer/render launch remains unverified.

| Class | Verified behavior |
| --- | --- |
| PsiPlayerProperties | Real IExtendedEntityProperties, weak owner, typed canonical PsiData before ForgeData/PlayerPersisted/PsiData fallback, fresh state for missing/invalid paths, save host preservation, six anchors/extensions, independent copy and mutable owner customData. Static get only looks up; repeated init preserves state. |
| PsiPlayerAttributes | Watched psi.total_psi/psi.regen with 5000/25 defaults and 0..Integer.MAX_VALUE ranges; actual effective modifiers and integer truncation; repeat registration preserves base/modifiers; default values without owner/registration. |
| PsiPlayerLifecycle / Psi.preInit | Real Forge event-bus registration, player-only EntityConstructing before inventory/profile initialization, death Clone deep copy for both keepInventory rules, dimension Clone shared property/state transfer with explicit new owner. |

PlayerPsiState's public customData getter/setter/read/write/copy boundaries retain
deep-copy isolation. Its package-private owner accessor supplies the actual
modifiable customData compound through properties; no duplicate cache is kept.
Attributes remain separate from available energy, which starts at zero.

## Evidence

The [storage report](reviews/player-binding/task-1-report.md) and
[lifecycle report](reviews/player-binding/task-2-report.md) distinguish explicit
missing-type assertions, real behavior RED, fixture errors and executed mutations.
The initial JDK25 classpath and vanilla registry initialization failures are not
counted as product behavior RED. Actual mutation runs verify effective attribute
reads, repeat registration, deep-copy isolation, lookup-only owner handling and
preserved state identity on the shared transfer branch.

The final [offline build log](reviews/player-binding/evidence/task2-12-full-test-build.log)
records `gradlew.bat test --rerun build --offline --no-daemon --max-workers=1`,
BUILD SUCCESSFUL and [native exit 0](reviews/player-binding/evidence/task2-12-full-test-build.exit).
The saved [JUnit XML](reviews/player-binding/evidence/task2-12-full-test-build-xml/)
contains **145 tests, zero failures/errors/skips** across fourteen suites. The six
properties tests and four lifecycle tests all ran; the initial existence-only
lifecycle test was removed, so the earlier targeted run had five cases. All
prior suites remain. The log records 13 executed / 16 up-to-date tasks, including
test, formatting/checkstyle and runtime JAR/reobfuscation work. Gradle setup tasks
marked SKIPPED are separate from JUnit skipped=0.

The [controller inspection](reviews/player-binding/evidence/controller-task-2-inspection.json)
checks actual XML and **36 runtime base classes at major 52 (Java 8)**, common
forbidden-link boundaries and processed metadata. Entry/common classes have no
direct Minecraft client, LWJGL or Angelica GLSM references. Tests execute native
JDK25 Psi outputs; the downgraded runtime artifact is checked separately.

Runtime JAR: `build/libs/psi-1.7.10-0.1.0-foundation.jar`.
SHA-256: `c8e098f7fc1d1f9e6a6702f453b8d9cfcfaeb940e9bddfb098c9aaa9c65a06d5`.
Code commits: properties `2f05da1`, attributes/lifecycle `54a1751`.
The [source baseline](reviews/player-binding/evidence/source-baseline.json) and
[final check](reviews/player-binding/evidence/task2-14-source-baseline-check.json)
cover seven actual old Forge/modern Psi sources; all hashes match.

## Fixture boundary

The fixture uses locked LaunchWrapper and the official EventSubscriptionTransformer
with real Forge/Minecraft, production and scenario classes in the same loader.
It checks transformed no-argument event constructors, separate ListenerLists and
actual constructor/clonePlayer event dispatch. The outer JUnit bridge receives
real assertion causes and restores context loader/Launch globals in finally.
World, SaveHandler, ChunkProviderFlat and EntityPlayer are real common classes.

Vanilla Bootstrap runs with null active mod context, matching GameData's native
`minecraft` prefix; MinecraftDummyContainer metadata is not changed. Real
LoadController/DummyModContainer test context then owns listener registration.
These test-only metadata steps do not reproduce a full FML game load sequence.
At the player-binding checkpoint, ordinary native JDK25 Psi fixture/classes were
excluded from ASM5 transformation. The subsequent [CAD checkpoint](cad-validation.md)
replaced this with fresh Java8 production/release8 fixtures and no Psi transformer
exclusions, including a real custom CADStatEvent/official-transformer path.

## Remaining integration

Actual CAD stacks/static components/stats, the creative listener and battery now
pass the subsequent [CAD checkpoint](cad-validation.md). Cost/efficiency processing,
cancellable regeneration, tick/hurt ordering and packets remain integration gates.
FML login/respawn/dimension sync uses its separate real bus;
this gate registers no empty FML handler. Real saves reopened by a game, client,
dedicated-server, two-client multiplayer, casting and rendering have not run.

Inherited JDT/Spotless notices and LWJGL verification-writer limitations retain
the separate [toolchain maintenance gate](compiler-validation.md); output is not
warning-free. Build/dependencies/locks/verification were not changed.
The approved target remains all **173 components and all current content**;
isolated component coverage remains five. See [parity status](parity-status.md).
