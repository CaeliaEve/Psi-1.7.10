# Task 1 report: real extended player properties

Status: DONE_WITH_CONCERNS (only pre-existing separately deferred tooling limitations).

Dispatch base: `9c8ae9e5d80f59a2a03f2a6032031f4f5f045277`; branch: `port/legacy-foundation`.

## Delivery

Created `PsiPlayerProperties` implementing the locked Forge `IExtendedEntityProperties` with the exact registration key `psi.player_data` and save key `PsiData`. The state is independent, the player owner is weak, init only validates/binds an EntityPlayer, lookup never rebinds, attach is idempotent and rejects wrong-type collisions, and copyFrom deep-copies state while retaining the destination owner. Save changes only the canonical field; load prioritizes the typed canonical compound, then the typed legacy path, otherwise replaces state with a fresh zero state. Each intermediate legacy compound is type-checked against actual old NBT getter behavior.

`PlayerPsiState.customDataForOwner()` is package-private and lazy; owner mutation participates in persistence/copy. The public `customData()` remains a deep copy, and the existing setter/read/write/copy contract is preserved. There is no properties-side customData cache.

Test fixtures use the real SaveHandler, common World constructor, WorldSettings SURVIVAL/DEFAULT, WorldProviderSurface, Profiler, ChunkProviderFlat, and an EntityPlayer subclass implementing only required ICommandSender methods. Tests cover the six anchors, unknown root/nested data, energy/cooldown/overflow, host field preservation, input/output isolation, canonical/legacy priority, wrong-type/missing paths and replacement, lazy mutable owner data, setter tracking, two real owners, repeat init, independent copy, missing/wrong-key rejection, and lookup after rebinding.

The launcher uses actual runtime URLs (or actual JDK25 `java.class.path`) with code-source membership checks for tests, production, Minecraft, Forge and LaunchWrapper. Official EventSubscriptionTransformer is loaded inside the same LaunchClassLoader. JUnit/opentest4j delegate outward; ordinary Psi classes are excluded from ASM5 event transformation. Runtime checks transformed EntityConstructing/Clone no-argument constructors, independent ListenerLists and official transformer loader identity. Context loader and Launch globals restore in finally, and the fixture loader closes.

No task 2 implementation, build/lock/verification changes, controller ledger changes, client imports, empty CADs, push or merge.

## TDD and environment investigation

All logs, native exit files and actual XML snapshots are in this plan's `evidence/` directory. No environment/compile failures are counted as behavior RED.

| Evidence prefix | Native exit | Actual result |
| --- | --- | --- |
| task1-01-missing-red | 1 | 1 test failed: ClassNotFoundException for missing PsiPlayerProperties, inside explicit assertDoesNotThrow. |
| task1-02-environment | 1 | Fixture compilation identified required getPlayerCoordinates; implemented that actual abstract method. XML at this stage is stale prior output and is not behavior evidence. |
| task1-03-environment | 1 | URLClassLoader scan empty under JDK25 AppClassLoader; environment failure. |
| task1-04-classpath-diagnostic | 1 | Actual loader, full runtime java.class.path and test code source captured. |
| task1-05-environment | 1 | Event transformation passed; real Bootstrap failed because Blocks.fire was null. |
| task1-06-environment | 1 | Null-controller Bootstrap completed; a fixture assertion wrongly expected null from registry getObject for unknown key, whose actual default is air. Changed environment check to containsKey. |
| task1-07-behavior-red | 1 | 6 tests: environment passed and 5 expected behavior assertions failed on inert storage. Real players constructed. No swallowed assertion cause or registrant ERROR. |
| task1-08-targeted-green | 1 | 13 tests, 1 failure: wrong-typed intermediate compound triggered actual old NBT getter crash reporting. This identified a production path-check omission, fixed by typed checks. |
| task1-09-targeted-green | 0 | Properties 6 + original state 7: zero failures/errors/skips. |
| task1-10-copy-mutation-red | 1 | Deliberately public mutable getter + shallow copyFrom: 13 tests, 3 assertion failures (existing public getter isolation, properties public getter isolation, independent player energy). Original sources restored in finally. |
| task1-11-get-mutation-red | 1 | Deliberately rebinding get: 1 real-owner test failed at the owner after old-player lookup. Original source restored in finally. |
| task1-12-format / task1-13-final-format | 0 | Spotless apply succeeded; original JDT and deprecated indentWithSpaces messages remain. |
| task1-14-full-test-build | 0 | One final full `test --rerun build --offline --no-daemon --max-workers=1`; 141 tests, zero failures/errors/skips, formatting/checkstyle/build pass. |
| task1-15-inspect-delivery | 0 | Actual XML, Java 8 class major 52, common forbidden-link checks, runtime JAR and mod metadata passed. |

Bootstrap root cause: generated `MinecraftDummyContainer.java` uses modId `Minecraft`; `GameData.java:955-969` uses active mod id without lowercasing while Blocks looks up `minecraft:fire`. The controller explicitly ruled to use the real vanilla bootstrap path: `Loader.modController=null` during Bootstrap, then a real LoadController + actual DummyModContainer for the test metadata context. Original Minecraft metadata is not modified. Runtime assertions now require non-null Blocks.fire and exact `minecraft:fire`, and reject the uppercase registry key. This is a source-backed fixture correction, not a product RED.

The initial GREEN attempt's wrong-type exception is explained by `NBTTagCompound.java:328-338`: getCompoundTag casts present values and constructs a crash report on a ClassCastException. The outer unbootstrapped crash-report FML initialization exposed a secondary AppClassLoader cast error; adding actual type guards at the production read boundary removes the invalid read, rather than masking or patching Forge.

## Final evidence and self-review

Build JDK: `E:/codex/.tools/java/jdk-25.0.2`; environment `JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC`; Java bin prefixed in PATH. All Gradle runs offline/no-daemon/max-workers=1. Strict lock/verification files unchanged.

`task1-14-source-hashes.txt` records SHA256 for all six delivered sources before final validation. `task1-14-full-test-build-xml/` contains raw suites for all 141 tests. `task1-15-inspect-delivery.json` records each suite, every runtime base class, artifact path and SHA256. The inspector was copied from `docs/reviews/energy/inspect-delivery.py` into this plan's evidence and its root explicitly set to `E:/codex/Psi-1.7.10`.

Runtime JAR SHA256: `9892e5d2e4c98c5cb87e4e27c6a994401f0063681c5cf2accb2002ae404464dd`.

Self-review checked typed-path priority, fresh replacement, unchanged host/old save path, six anchor preservation, no cache divergence, destination-owner preservation, weak binding without player constructor-field access, exact key collision rejection, read-only lookup after transfer, preserved public deep-copy behavior, loader cleanup and assertion-cause forwarding. Mutation failures demonstrate sensitivity to public aliasing, shared state, and stale-owner rebinding. Only the six task source files are staged/committed; the controller's plan edit stays outside this commit.

Concerns: existing JDT version recommendation and deprecated Spotless indentWithSpaces messages remain independently deferred. The inherited LWJGL verification-writer limitation remains independently deferred; no lock regeneration attempted. This validates real classes/storage in JUnit plus artifact contracts, not client or dedicated-server startup. Independent spec/quality review is the controller's next step.

Commit: `2f05da153288c93c5de5189c7b0620e883f45aec` (`feat: persist Psi state in real Forge player properties`), exactly the six task source files. The controller's plan edit remains unstaged.
