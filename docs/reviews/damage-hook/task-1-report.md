# Task 1 implementation report — 2026-10-28

Status: DONE_WITH_CONCERNS (implementation verified locally; independent review
and controller clean/full/artifact acceptance have not yet occurred).
Dispatch BASE: `44f6621d374dc56e79eb42a52d4bfd84b46b4f06`.
Commit: `f3d9807a27686c35233488f46a423373c58db1fe` (local only).

## Delivered behavior

The production Mixin targets the actual overriding EntityPlayer.damageEntity,
immediately before its first getAbsorptionAmount, with require/expect/allow=1.
The injected argument is the current float after Forge hurt, blocking, vanilla/
special armor, resistance and enchantments. The bridge uses only existing IEEP
and requires boundPlayer()==damaged player. No attach/rebind, client-class
reference, native damage argument mutation or unrelated feature was introduced.
Existing damage runtime retains double .02, live capacity, current-energy cap,
cooldown 20, sync=true and shatter=true.

Two process-isolated JUnit suites each run the native matrix: 22 damaged-player
cases, plus the untouched native transfer destination (23 constructed players).
The fixtures use native attackEntityFrom/damageEntity without overriding them
and actual Forge listeners, armor stacks, potion effects and enchantment NBT.
One approved remote case separately checks rejected remote attack, then invokes
the transformed native EntityPlayer.damageEntity reflectively; no callback is
called. This establishes local deduction/no-save/no-server-packet semantics
without claiming normal remote attack performs local damage.

## RED/GREEN and failure history

All evidence paths below are under this workspace's `evidence/`.

| Run | Result and interpretation |
| --- | --- |
| Historical red-01 | Output was overwritten before recovery; irrecoverable limitation, not reconstructed. |
| Historical diagnostic06/red07/green08 | Hook absent; green08 was not GREEN despite its name. Not installed-hook proof. |
| recovery-startup-14 | Actual Psi transformation attempted, but SRG refmap versus MCP fixture failed startup. Not behavioral RED. |
| recovery-startup-15 | Correct remap option enabled, but official remapper only installed in DEFAULT; PREINIT still failed. Not behavioral RED. |
| recovery-startup-16 | Real exported handler invocation with empty handler; native health damage retained, expected600/actual1000. Installed-no-op assertion RED. |
| green-native-basic-17 | Restored bridge: basic native GREEN. Its initial non-network fixture exposed an absent transport log error, corrected in the network matrix. |
| matrix-observation-18 | Fixture setup failure: native potion setup packet preceded deduction. Fixed by explicitly verifying/consuming that setup packet. |
| matrix-observation-19 | Fixture setup failure: anonymous listener class inaccessible to native ASM event invoker. Replaced with public fixture listener. |
| green-native-matrix-20 | Full native matrix GREEN, real transport and nested overload. |
| mutation-early-head-21 | Behavioral failure blocking expected750/actual600. |
| mutation-after-absorption-22 | Behavioral failure expected600/actual900. |
| mutation-owner-guard-23 | Behavioral failure transferred old owner expected1000/actual600. |
| mutation-missing-sync-24 | Behavioral failure: native owner packet absent. |
| format25/green26 | Formatting and restored complete matrix GREEN. |
| format27/green28 | TempDir minecraftHome isolation and preserved native cache GREEN. |
| format29/full30 | Initial complete test/build GREEN:173 tests/21 suites; self-review then found manifest-first risk. |
| red-manifest-first-32 | Real MixinTweaker --mixin registration before early-loader; native health16 passed, energy expected600/actual1000; early-first passed. |
| format33/green34 | Same unique mixin in config static list and early list; both isolated order suites GREEN, one mixin application each. |
| full-test-build-manifest-fixed-35 | Final complete test/build exit0:174 tests/22 suites, 0 failures/errors/skips. |

Each RED/GREEN has a unique directory containing full command/environment/exit,
output, XML and source/build/config snapshots. Later runs include the complete
source tree and native config/library cache. Exported Minecraft bytecode,
javap and hashes are local evidence only. The first recovery runs extend the
prior runner's narrower snapshots; that historical evidence is preserved, not
rewritten. Format-only runs may include previous XML and are not test claims.

## Native startup root cause and manifest fix

The fixture originally initialized child FML logging, while the platform used
parent CoreModManager. It now applies native FMLLaunchHandler's relauncher class
loading exclusions before bootstrap, initializes the actual FML log side/home,
FMLInjectionData and CoreModManager.loadPlugins prerequisite list, and supplies
real FMLPluginWrapper entries to GTNHMixinsCore.

It executes actual MixinTweaker constructor/start, acceptOptions and injection,
MixinExtrasCore and GTNHMixinsCore. MixinExtras is needed by GTNHLib's expression
injectors. Dependency configs remain enabled. No transform counter was reset,
no dependencies were suppressed, and no platform version was upgraded.

Conventions enable the actual UniMixins AP; generated refmap contains production
SRG damageEntity→func_70665_d and getAbsorptionAmount→func_110139_bj. RFG fixture
classes are MCP-named. Test configuration supplies GenSrgMappingsTask.srgToMcp,
and the official FMLLegacyDevRemapper is added to PREINIT (the platform normally
adds it only to DEFAULT). Production remapping remains enabled.

Self-review inspected the built manifest and native Config/Mixins bytecode.
MixinConfigs can register before GTNH's early loader; its Config.create overload
creates a separate config object and registration deduplicates by config name.
An empty static list therefore lost the injection. RED32 reproduced it through
actual Tweaker --mixin preparation. The final single config declares the unique
mixin statically and the early loader returns the same name. Both order modes
log exactly one application and charge exactly400/send one packet for damage4.
Manifest entries and native name deduplication remain intact.

The exported final method passes fload_2 to the injected handler after potion
calculations and before the first getAbsorptionAmount. It neither reads the
incoming argument from HEAD nor the post-absorption damage.

## Hand-worked expectations and native side effects

Detailed source arithmetic is in docs/damage-hook-validation.md. Main literals:
blocking4→2.5→250 energy, diamond chestplate4→2.72f→272, special ratio.375→2.5
with wear1, full special absorption0 with wear4 and no energy side effect,
resistanceI4→3.2f→320, leather boots+resistanceI+ProtectionI
3.84f→3.072f→2.94912f→294. ProtectionI deterministically has modifier1 and
nextInt(1); no random seed manipulation is required.

Absorption3/full5 still charges400, health19/20, absorption0/1. Hurt listener
4→6 then blocking yields3.5/350. Canceled/zero hurt, native creative immunity,
zero balance and rounded-zero damage preserve cooldown/snapshot/packets.
Current3 with damage4 consumes only3 and leaves CAD battery10 untouched.
Live capacity2500 consumes200. Missing/foreign properties preserve health16 and
do not attach; native clonePlayer(old,true) moves the owner, and old host damage
does not rebind or change the new host.

Packets use real SimpleNetworkWrapper codecs, FML outbound, NetworkManager,
NetHandlerPlayServer and NetworkDispatcher. Deduction wire fields include
1000→600/cd20/shatter=true; no overflow or duplicate, no other owner's packet.
There is no send-recorder substitution.

Outer deduct100 from20 prepares0/cd7/overflowfalse before native psi_overload
LivingHurt. Listener observes no packet or persisted snapshot, changes3/cd9.
Installed incoming hook legally consumes those3, cd20, shattertrue. Actual
outbound order is inner deduction3→0, overflowtrue, outer deduction20→0.
Final health19.36, energy0/cd20/overflowtrue and saved state match; one hurt
event proves absence of infinite recursive overload. Old hook-free API
fixtures remain unchanged.

## Dependencies and generated local files

Gradle changes are enabling the existing UniMixins0.3.1 AP/compile paths and its
exact new AP transitives: ASM-debug-all5.0.4, Guava24.1.1-jre, jsr3051.3.9,
checker-compat-qual2.0.0, j2objc-annotations1.1, animal-sniffer-annotations1.14,
plus processor configurations of already resolved Gson/error-prone annotations.
Existing compile/runtime versions, verification strictness and locking remain.
The prior implementer appended exact missing metadata after Gradle's metadata
writer hit inherited duplicate LWJGL entries; no verification check is disabled.

Native FPL bootstrap is a different resolver. Fixed GTNHLib0.11.52 and
GTNHExtLib1.0.5 request fastutil8.5.18, JOML1.10.8 and Brigadier1.0.18.
Their Java17 manifests request java-api1.3.5 and2.0.1; native conflict selection
chooses java-api2.0.1-downgraded-17. The controller accepted this existing fixed
platform behavior as distinct from unauthorized platform version changes.

Extracted manifest declarations, conflict/adding-library logs, full actual URL
classpath, already-loaded representative codeSources and bytecode inspection
are in runtime-dependency-audit. The actual loaded cache representatives are
deploader and fastutil; API/JOML/Brigadier were added URLs, not proven used
classes. FPL supports sha512/sha256/sha1/md5 repository sidecars, rejects mismatch,
and permits missing checksums with warning. Manifest declarations embed no
expected hashes. Measured SHA256 below identifies observed bytes; Gradle strict
verification does NOT cover native downloads/cache or constitute their trust
anchor. Gradle --offline does not control native resolution.

| Native file | Observed SHA256 |
| --- | --- |
| fplib_deploader.jar |272234bfca7a9c7b75ecbcf90ad6dd0fb63dd3d7cb45011061387558d317cae4|
| fastutil8.5.18 |9094ae67d01d0ad246f886f11ad557fc2e79c72cbf3feed83e1512a8ae90a74a|
| JOML1.10.8 |bf19510145178df82cd3bd37edd514c13f411531ec5545299fd3abcbc98fe7c2|
| Brigadier1.0.18 |edc4926aa4b49010f6e7ac46efd623fb38f9517344d26f6251d79a26a9738c0b|
| java-api2.0.1-downgraded-17 |cb759d51dbd78b2ef6954357ba904ecbebf5b374bc77bf4e367fecc4984a8d12|

Launch.minecraftHome now points to each test's TempDir and is restored, placing
new native files there and preserving them into run evidence before cleanup.
Earlier root config/ (including original generated unimixins.properties with
all four defaults true), falsepattern/ cache and .mixin.out/ remain preserved
and unstaged. No ignore rule hides user files and none of these files is shipped.

## Final verification, self-review and remaining gates

Environment: JAVA_HOME=E:/codex/.tools/java/jdk-25.0.2,
JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC.
Test maxParallelForks=1/forkEvery=1/minHeap16m/maxHeap128m remain unchanged;
native Log4j hooks and FML streams remain intact. Commands:

```
./gradlew.bat spotlessApply --offline --no-daemon --max-workers=1
./gradlew.bat test --tests '*PsiDamageHookTest' --rerun --offline --no-daemon --max-workers=1
./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1
```

Final full35 exit0:22 suites/174 tests, no failures/errors/skips; baseline's172
test names/counts all retained. Built runtime JAR has72 base classes, all major52.
Common/API/entry/loading/mixin inspection found no direct Minecraft client,
LWJGL or Angelica GLStateManager byte references. All36 CAD source/disk/JAR/HEAD
bytes and18 reference hashes match controller baseline.

Runtime JAR SHA256:
87234c1aa9658cbd023ef3134664d77a41de98e4b922f2134ea56b93c6646cbd.
Single config/refmap and FMLCorePlugin/TweakClass/MixinConfigs entries verified.
Audit JSON, final export/javap/hash and XML are in full35. No Minecraft binary,
JAR or native cache is staged. No push/merge/release was performed.

Remaining concerns: these are controlled fixtures, not real game/client/
dedicated-server/multiplayer acceptance, nor proof of production-obfuscated
launch. The actual MixinServiceLaunchWrapper heuristic logs “doInit called
during a tweak constructor” because a specific Launch.launch stack frame is
absent from direct public Tweaker acceptOptions fixture calls; it remains visible
and documented, not suppressed. Missing optional Fernflower, Netty direct-buffer
and inherited JDT/Spotless deprecation warnings remain. Earlier real FML
side/version/coremod-list errors have been fixed. Native checksum fallback is
documented above. Controller independent review/clean/full/artifact audit and
archive remain pending. No173-spell/36-component/3-message coverage is inflated.

Final commit cleanup removed trailing empty lines from mixins.psi.json only.
Parsed source/HEAD config equals the full35 JAR config; no executable or test
source changed after full35. Evidence is in post-build-json-whitespace. The JAR
hash above identifies full35 before this whitespace-only cleanup; the controller
clean build will establish the final rebuilt archive hash. Final git show --check
passes; git status retains only untracked .mixin.out/, config/, falsepattern/.
