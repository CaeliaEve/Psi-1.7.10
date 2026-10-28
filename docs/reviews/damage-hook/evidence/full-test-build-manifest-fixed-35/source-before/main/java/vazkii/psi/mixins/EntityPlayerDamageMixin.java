package vazkii.psi.mixins;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import vazkii.psi.common.legacy.player.PsiDamageHook;

@Mixin(EntityPlayer.class)
public abstract class EntityPlayerDamageMixin {

    @Inject(
        method = "damageEntity(Lnet/minecraft/util/DamageSource;F)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/player/EntityPlayer;getAbsorptionAmount()F",
            ordinal = 0),
        require = 1,
        expect = 1,
        allow = 1)
    private void psi$damage(DamageSource source, float amount, CallbackInfo ci) {
        PsiDamageHook.onPlayerDamage((EntityPlayer) (Object) this, amount);
    }
}
