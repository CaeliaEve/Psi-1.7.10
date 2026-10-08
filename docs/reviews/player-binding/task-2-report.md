# Task 2 report — real attributes and Forge player lifecycle

## Delivery

Dispatch base: d97f4db2957e3ca431a5ff16d1d16e467133cacc. Work remains on local port/legacy-foundation; no push/merge.

- Added real watched RangedAttribute TOTAL_PSI / REGEN: psi.total_psi / psi.regen, defaults 5000 / 25, [0, Integer.MAX_VALUE]. Registration uses the actual lazily initialized player attribute map, preserving existing base values and modifiers. Getters read current effective values, truncate to int, and use source defaults for null/unregistered owners.
- Added PsiPlayerProperties.getTotalPsi()/getRegenPerTick() as owner-aware accessors; persisted energy remains separate and starts at zero.
- Added singleton PsiPlayerLifecycle registered on MinecraftForge.EVENT_BUS. EntityConstructing attaches only players and registers attributes without touching inventory/profile. Clone uses lookup-only properties, deep-copies only distinct instances, preserves shared transferred state, then explicitly binds the new owner.
- Added @Mod.EventHandler Psi.preInit calling actual lifecycle registration.
- Added four JUnit lifecycle cases and test-only LegacyLifecycleScenarios, dispatched through the existing real Forge runtime fixture. Existing launcher/world/player/Bootstrap scaffolding is reused, not duplicated.
- Only task-2 src files will be committed. Build/dependencies/locks/strict verification, CAD/network, source baseline, and controller plan/docs/ledger remain untouched. This report and evidence are local controller handoff artifacts.

## TDD red/green evidence

All files below are under evidence/. Each Gradle run has saved native exit and original stdout/stderr log; test runs have original copied JUnit XML.

1. task2-01-missing-red: reflection test of required classes, exit 1, actual ClassNotFoundException for missing PsiPlayerAttributes. This temporary existence-only test is removed from final delivery.
2. task2-02-behavior-red: inert class/interface/preInit skeletons; 5 cases, 4 failures, exit 1. All real lifecycle scenarios fail with Missing or invalid Psi player properties at psi.player_data. Official event transformer/bootstrap already succeeds, so the failure is missing registration, not test environment setup.
3. task2-03-getter-clone-red: after constructor registration, 3 failures, exit 1. Attribute getter expects 5000 but returns inert 0. Both real clonePlayer(old,false) cases expect persisted state but observe fresh zero state. Native clonePlayer(old,true) already preserves/transfers properties and passes; no fake RED is manufactured for already-correct native semantics.
4. task2-04-targeted-green: actual getters and Clone listener, 5/5 pass, exit 0.
5. task2-05-effective-value-mutation-red: substitute source default for actual effective value; real attribute test expects modified 6000 but observes 5000, exit 1. Restored implementation afterwards.
6. task2-06-transfer-owner-mutation-red: bind Clone result to original player; actual clonePlayer(true) owner identity assertion fails, exit 1. Restored afterwards.
7. task2-07-repeat-registration-mutation-red: reset base values during repeat registration; expected 6000 but observed 5000, exit 1. Restored afterwards.
8. task2-08-restored-green: final 4 real scenarios pass, exit 0, including null/unbound/unregistered defaults and literal anchor/extension assertions.
9. task2-09-transfer-self-copy-mutation-red: copy even identical transferred properties; assertSame of the pre-clone state fails, exit 1. Restored afterwards. This protects against replacing internal state on the shared transfer branch.
10. task2-10-format and task2-11-final-format: spotlessApply exit 0. Second formatting pass follows only import cleanup.
11. task2-12-full-test-build: one complete final ./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1, exit 0. Final restored mutation is GREEN in this full run. 145 tests, 0 failures/errors/skips; 4 lifecycle tests. Checkstyle/Spotless and reobfJar/build run successfully.
12. task2-13-inspect-delivery.json/.exit: actual reports and runtime JAR inspection, exit 0. All Psi base classes major 52, entry/common contains no net.minecraft.client, LWJGL, GLSM references; mcmod.info checked. Runtime JAR SHA-256 c8e098f7fc1d1f9e6a6702f453b8d9cfcfaeb940e9bddfb098c9aaa9c65a06d5.
13. task2-14-source-baseline-check.json: all seven locked legacy/modern source baseline hashes match. task2-14-source-hashes.json records final src SHA-256 values. git diff --check clean.

## Real event path and assertions

Existing LegacyForgeFixtureLauncher uses actual locked LaunchWrapper and registers official EventSubscriptionTransformer. Existing LegacyForgeFixtureRuntime confirms transformed EntityConstructing and Clone have separate ListenerLists, performs actual FML injection and vanilla Bootstrap, and supplies real LoadController/DummyModContainer registration context. No MinecraftDummyContainer metadata change, no bypass/mock event bus, no copied launcher, no hand-call of Psi listener.

The scenario invokes the actual annotated preInit method with a real FMLPreInitializationEvent, then constructs real fixture EntityPlayers. A separately registered real EntityConstructing subscriber verifies inventory and GameProfile are still null at that actual constructor event; successful properties/attribute registration demonstrates safe early lazy map use. EntityItem receives no Psi properties; EntityZombie receives neither attribute.

Attribute scenarios assert watched/name/default/base/clamp contract, zero initial energy/cooldown/overflow, repeat registration preserving modified 6000/30 and AttributeModifiers, real effective values 9000/32 from multiplication/addition modifiers, fractional 12.9 -> 12, clamp 0/MAX, and source defaults for no owner/no registration. No per-tick cache/base resets are introduced.

For both keepInventory=false and true, actual newPlayer.clonePlayer(oldPlayer,false) posts Forge Clone. Distinct properties and PlayerPsiState are preserved as distinct objects; literal energy/cooldown/overflow, all six anchor fields and unknown extension survive. Nested owner custom data remains independently mutable in both directions.

For clonePlayer(old,true), the actual engine transfers the same extended-properties map and re-inits before Forge Clone. Tests assert same properties, unchanged pre-clone state identity, owner=new player, preserved persisted data, and get(oldPlayer) leaves owner bound to new player. The listener recognizes this same-instance branch and never copies/reset it.

## Self-review and limits

Production uses only source-confirmed Forge 1.7.10 APIs: old four-argument RangedAttribute constructor, actual getAttributeValue/attribute map, Forge EntityConstructing/PlayerEvent.Clone, and FML preInit. No post-construction player fields are read by production construction/init. Static get remains lookup-only. All test-only probes/cleanup remain in src/test. Existing launcher finally cleanup and exception-cause handling are unchanged.

No task-2 functional gap found. This verifies real classes, transformed event-bus/constructor/clone execution, storage and build artifacts; it is not a game/client/dedicated-server launch. Existing JDT version advice and Spotless indentWithSpaces deprecation messages remain independent deferred maintenance; this is not warning-free. Existing LWJGL writer limitations remain deferred and unchanged. CAD regeneration/tick/network integration belongs to the next planned stage.

Implementation commit: 54a1751c9fc7108ef1d7ed8e7abc0bc2d9110608 (7 task-2 src files only). Post-commit git status --short is empty.
