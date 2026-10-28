# Native player damage energy hook

This stage connects the existing energy runtime to Forge 1.7.10's actual
`EntityPlayer.damageEntity`, after Forge hurt modifiers, blocking, special/vanilla
armor, resistance and enchantments, and before absorption. It does not alter the
native damage argument, health, armor wear, cancellation or immunity. The bridge
only queries existing IEEP data and requires its bound owner to be the damaged
player. Missing/foreign properties and transferred previous owners are ignored.
No armor DAMAGE/ON_FIRE event, casting or rendering feature is added.

## Actual transformation and development mapping

`usesMixins=true` enables the convention's UniMixins annotation processor and
SRG refmap generation. `coreModClass` names `PsiEarlyMixinLoader`, which implements
both IFMLLoadingPlugin and IEarlyMixinLoader. Its native early-loader callback
supplies the single `EntityPlayerDamageMixin`, also present in the static list in
`mixins.psi.json`, in PREINIT. All transformer/setup/access-transformer entries
are empty. There is no separate mixin plugin or source set.

The static list matters when the manifest's `MixinConfigs` entry is discovered
first. UniMixins' early-loader Config.create overload creates a separate object,
while Mixins.registerConfiguration deduplicates by config name. An empty static
list let the manifest config win without a hook. `red-manifest-first-32`
reproduces native health 16 but energy 1000; adding the same unique mixin to the
static list fixes it. `green-both-registration-orders-34` runs the complete
matrix in two separate test JVMs, with either early registration or actual
MixinTweaker `--mixin` registration first. Each produces one charge and one owner
packet per attack; the manifest entry and early-loader entry both remain.

The controlled fixture uses official LaunchClassLoader, MixinTweaker, Proxy,
MixinExtrasCore and GTNHMixinsCore. It installs Forge's relauncher class-loader
boundary and the FML logging/version/coremod-list prerequisites before dependency
manifest discovery. Constructor/start, early-loader registration, acceptOptions
and injectIntoClassLoader remain distinct steps. Dependency configs are retained.
No transform counter, config selection or injection count is reset or disabled.

The generated production refmap maps `damageEntity` to `func_70665_d` and
`getAbsorptionAmount` to `func_110139_bj`. RFG's test classes have MCP names.
The fixture therefore uses RFG's actual `GenSrgMappingsTask.srgToMcp` output and
the bundled official FMLLegacyDevRemapper in PREINIT. The platform only adds that
development remapper to DEFAULT. Production remapping remains enabled.

Exported transformed EntityPlayer bytecode shows `applyPotionDamageCalculations`,
then `fload_2` passed to the injected handler, immediately before the first
`getAbsorptionAmount`. Require/expect/allow are each 1. The empty-handler RED
has the same injected invocation and an empty handler, with expected 600 versus
actual 1000; it is distinct from earlier hook-absent failures.

## Native expectations and transport

All server cases enter native `attackEntityFrom`; neither attack nor
damageEntity is overridden. Expectations are literals worked from the native
source, not the production deduction calculator. The capacity is 5000 unless
explicitly changed, so deduction is the positive integer truncation of
`5000 * 0.02 * reducedFloat`, capped at currently available energy.

| Case | Native reduced damage | Expected energy / health |
| --- | --- | --- |
| Ordinary 4 | 4 | 1000→600 / 20→16 |
| Blocking 4 | (1+4)/2 = 2.5 | 750 / 17.5 |
| Diamond chestplate | 4×(1−8/25) = 2.72f | 728 / 17.28; wear 1 |
| Special armor ratio .375 | 4×.625 = 2.5 | 750 / 17.5; wear 1 |
| Special armor ratio 1 | 0 | unchanged; wear 4; no cooldown/save/packet |
| Resistance I | float(4×20)/25 = 3.2f | 680 / 16.8 |
| Leather boots, resistance I, Protection I | 3.84f→3.072f→2.94912f | 706 / 17.05088; wear 1 |
| Absorption 3 / 5 | 4 before absorption | 600 / 19 or 20; absorption 0 or 1 |
| Hurt listener 4→6, then blocking | (1+6)/2 = 3.5 | 650 / 16.5 |
| Current 3, damage 4, CAD battery 10 | payment capped to 3 | 0 / 16; battery remains 10 |
| Live total capacity 2500 | 4, capacity factor 50 | 800 / 16 |

Protection I has a pre-random protection modifier of 1; the native randomized
expression has `nextInt(1)` and therefore deterministically yields 1. Each potion
and enchantment operation retains native float rounding; the final 2.94912f
truncates to 294 energy. Absorption never reduces the energy charge. Canceled/
zero hurt, creative damage immunity, zero energy and damage .001f preserve
cooldown and snapshots and produce no energy packet. Missing/foreign properties
preserve native health changes. Native `clonePlayer(old,true)` supplies the
transferred-owner case and must not rebind or charge its new owner.

The fixture opens native NetworkManager, NetHandlerPlayServer and NetworkDispatcher
with the real SimpleNetworkWrapper outbound pipeline and registered codec.
It decodes actual FMLProxyPacket bytes: discriminator 1, previous/current energy,
cooldown 20 and shatter true, with no overflow/duplicate packet. All other
players' channels stay empty. Native potion setup packets are explicitly
consumed and verified before damage; energy packets are never substituted.

An outer deduction of 100 from 20 prepares energy 0/cooldown 7 before the native
`psi_overload` LivingHurt listener. The listener observes no saved state or packet,
and overflow false, then sets energy 3/cooldown 9. The installed incoming hook
deducts those 3 with cooldown 20 and shatter true. Native health becomes 19.36,
with one hurt event and these actual owner packets in order:

1. deduction 3→0, cooldown 20, shatter true;
2. overflow true;
3. outer deduction 20→0, cooldown 20, shatter false.

The final snapshot is energy 0, cooldown 20, overflow true; there is no recursive
overload. Earlier hook-free overload fixtures retain their independent API scope.

## Evidence and limits

Raw runs live locally under
`.superpowers/sdd/2026-10-08-psi-legacy-damage-hook/evidence`.
`recovery-startup-16` is the actual injected empty-handler RED;
`green-native-basic-17` restores the bridge; `green-native-matrix-20` covers the
complete native matrix. Mutation runs 21–24 fail respectively for injection at
HEAD (750/600), injection after absorption (600/900), removed ownership guard
(1000/600), and sync=false (missing native owner packet). Restored final
verification and artifact results are recorded in the stage report.

Each new run preserves command/environment/exit, output, XML and related source/
build/config snapshots; newer runs also preserve transformed bytecode, javap and
hashes. Those Minecraft binaries and generated dependency configs remain local.
The original overwritten `red-01` output cannot be reconstructed and is not
counted as evidence. Runs 14/15 are startup diagnostics, not behavioral RED;
18/19 are fixture setup failures (a real potion setup packet and a nonpublic
event listener), not production regressions.

These are controlled native fixtures, not launched client/server/multiplayer
acceptance. Remote `attackEntityFrom` is rejected by native 1.7.10 with no state
change. A separate approved fixture entry reflectively invokes the transformed,
unmodified native `EntityPlayer.damageEntity` in a remote world: local energy
600/cooldown 20 and health 16, with no server snapshot or packet. It does not call
the injected callback or claim a normal client attack performs local deduction.

MixinServiceLaunchWrapper logs `doInit() called during a tweak constructor`
because its heuristic expects a particular `Launch.launch` stack frame/line.
This fixture calls actual MixinTweaker.acceptOptions directly and has no such
game-launch frame. This diagnostic remains visible. Earlier FML side/version/
coremod-list errors have been fixed. Missing optional Fernflower decompilation
and native Netty direct-buffer warnings remain; javap verifies exported bytecode.
Full game launch, production obfuscated loading, multiplayer and Angelica GL
acceptance remain open. Spell/component/message coverage counts do not increase.

## Native bootstrap libraries

The fixed GTNHLib 0.11.52 and GTNHExtLib 1.0.5 manifests both request fastutil
8.5.18, JOML 1.10.8 and Brigadier 1.0.18. Their Java17 manifests request JVM
Downgrader Java API 1.3.5 and 2.0.1 respectively; the native dependency loader
selects 2.0.1-downgraded-17. This is the existing fixed platform's native selection,
not a change to Gradle's approved platform versions. The added runtime URLs and
already-loaded representative class code sources are recorded separately.
Only deploader and fastutil representatives were actually observed loaded from
the added cache; API/JOML/Brigadier URL addition is not claimed as class use.

Gradle locking/strict verification does not cover this native cache. The native
loader supports repository sidecar checksums in sha512/sha256/sha1/md5 order,
rejects a mismatching checksum, but permits missing checksum data with a warning;
its manifests do not embed an expected hash. Recorded SHA-256 hashes establish
the observed bytes and are not claimed as a separate upstream trust anchor.
The extracted declarations, loader bytecode and measured file hashes are in
`evidence/runtime-dependency-audit`. Gradle offline mode does not disable native
bootstrap's own library resolution.

The fixture now assigns and restores Launch.minecraftHome, putting native config
and libraries inside the JUnit TempDir. Evidence runs preserve them before
cleanup. Earlier root `config/`, `falsepattern/` and `.mixin.out/` files remain
local, documented and unstaged; no generated runtime config or binary is shipped.

Final implementation verification `full-test-build-manifest-fixed-35` ran
`test --rerun build --offline --no-daemon --max-workers=1` successfully:
174 tests in 22 suites, zero failures/errors/skips, and all 172 previous test
names/counts retained. Both registration-order suites logged one Psi mixin
application and ran 22 damaged-player cases (23 constructed players including
the untouched transfer destination). The runtime JAR has 72 Java8 base classes,
one config/refmap pair and the early-loader/Tweaker/manifest discovery entries.
All 36 CAD resource bytes and 18 reference hashes match the controller baseline.
The independent [task specification/quality review](reviews/damage-hook/task-1-review.md)
and [whole-stage review](reviews/damage-hook/overall-review.md) passed with no
Critical or Important findings. Two nonblocking Minor output-quality observations
remain: the fixture tweak-constructor heuristic diagnostic and optional/inherited
platform noise.

## Controller verification

On October 28, 2026 the controller independently ran `spotlessApply clean`,
confirmed that main/downgraded/fixture classes and the runtime JAR were absent,
then ran `test --rerun build --offline --no-daemon --max-workers=1` successfully.
Actual XML records 174 tests in 22 suites, zero failures/errors/skips; every
preceding test name/count remains. Each registration-order suite logs one Psi
mixin application and 23 constructed players, covering 22 damaged-player cases.

The resulting JAR has 72 base classes at major52. The 70 common/API/entry/loading/
mixin classes contain no direct Minecraft client, LWJGL or Angelica GLStateManager
symbols. All 36 CAD definitions match source, disk, JAR and HEAD bytes; all 18
reference source hashes remain unchanged. Production files match implementation
HEAD `f3d9807a27686c35233488f46a423373c58db1fe` through Git clean filters.
Both production SRG refmap targets, the sole PREINIT mixin and the manifest's
core-plugin/tweaker/config entries were inspected. Previous Gradle configuration
versions remain fixed.

Controller-built runtime JAR SHA-256:
`005bf631ac6497305e741a4fc6ac78a93bdc00963496df655d3c5bc95a0586bd`.
The earlier full35 artifact has its separate identity in the implementation
report; these hashes identify their respective builds, not a reproducibility claim.

Generated root configuration, native caches and exported Minecraft bytecode were
moved intact into the ignored stage workspace, with checked absolute paths and a
size/hash inventory. They are not shipped. Raw commands, XML, artifact checks,
source snapshots and reviews are retained in the
[text evidence archive](reviews/damage-hook/manifest.json); its SHA-256 manifest
is checked against actual staged and HEAD Git blobs. Native binary evidence
remains local. This establishes neither a game launch nor full
content parity. Spell coverage remains 5/173, CAD components 36/38, messages 3/16.
