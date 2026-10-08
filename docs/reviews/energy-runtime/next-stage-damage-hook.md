# Precise incoming-damage hook prerequisite

This is read-only research, not implemented behavior.

The mapped Forge 10.13.4.1614 EntityPlayer.damageEntity bytecode in
`evidence/EntityPlayer.javap.txt` calls ForgeHooks.onLivingHurt at bytecode 10,
then blocking, ISpecialArmor.ArmorProperties.ApplyArmor at 60, and
applyPotionDamageCalculations at 74. Its first getAbsorptionAmount call is at 82;
the incoming amount local has already been overwritten with reduced damage.
The modern Fabric MixinLivingEntityDamage injects at the first absorption read;
NeoForge uses LivingDamageEvent.Pre. Therefore an ordinary 1.7 LivingHurt
listener would charge for unmitigated damage and cannot establish full parity.

The next hook plan must target the actual reduced local before absorption,
validate ordinary armor, special armor, resistance/enchantments, blocking,
absorption and a hurt-event modifier, and execute the transformed method.
A test that posts synthetic LivingHurtEvent alone cannot establish this parity.
EntityPlayer overrides EntityLivingBase.damageEntity, so transforming only the
base method would miss players. Existing numeric double 0.02 and shatter
behavior remain the charge calculation; runtime `damage` will be ready.
UniMixins is in the approved platform baseline, but this checkout currently has
usesMixins=false. Enabling a hook requires its own verified build/runtime setup.
Do not change dependency locking/verification simply to get a compile.

Network follow-up verification: a full sync queued before a client player exists
must remain unapplied; connection/disconnection identity must prevent old tasks
from applying after reconnect. Review queue code for whether it preserves a
valid same-connection update until a player is available, instead of losing the
initial login full sync.

## Additional platform facts checked during Task 3

The current locked runtime already includes UniMixins 0.3.1 (regular and dev
artifact verification entries are present). The GTNH ExampleMod properties
document that usesMixins=true also declares UniMixins required, and that
mixinsPackage/separateMixinSourceSet configure generated JSON and compilation.
This does not prove the annotation processor or runtime bootstrap is ready;
enabling those settings belongs to a separate verified task and must retain
strict dependency verification.

The mapped EntityPlayer source confirms the bytecode ordering: Forge hurt,
blocking, ArmorProperties.ApplyArmor, potion/enchantment reduction, a saved
reduced float, then the first absorption read. A narrow EntityPlayer mixin can
follow the modern Fabric pattern: an Inject at ordinal0 getAbsorptionAmount
inside damageEntity, reading the then-current float argument. It must require
the expected injection count and be tested after actual Mixin transformation.
Annotation presence or a synthetic callback invocation alone is insufficient.

The hook must preserve the original damage control flow and amount, affect
players only, use pure PsiPlayerProperties.get rather than rebinding entities,
and call the actual accepted runtime/network transport. Full armor cancellation,
hurt cancellation and invulnerability skip charging; absorption does not reduce
the amount used for Psi deduction. Overload-generated damage and listeners that
change energy during hurt need explicit recursion/order coverage when this hook
is installed. Existing overload fixture expectations may need to account for
the newly installed legitimate incoming-damage stage, with the change recorded
rather than hidden by disabling native hooks.

Read-only checks used the actual local sources and locked metadata; no mixin,
dependency, lock, build setting or damage listener was added during Task 3.
