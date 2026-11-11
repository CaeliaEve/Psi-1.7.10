package vazkii.psi.api.spell;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.entity.projectile.EntityThrowable;

/** Legacy spell-immunity provider. An IEEP at PROPERTY_KEY takes precedence over the entity's own interface. */
public interface ISpellImmune {

    String PROPERTY_KEY = "psi:spell_immune";

    boolean isImmune();

    static boolean isImmune(Entity entity) {
        // Match modern canUsePortal(false) overrides before consulting a custom provider.
        if (entity instanceof EntityFishHook || entity instanceof EntityDragon || entity instanceof EntityWither)
            return true;
        if (!(entity instanceof EntityThrowable) && (entity.ridingEntity != null || !entity.isEntityAlive()
            || (entity instanceof EntityLivingBase && ((EntityLivingBase) entity).isPlayerSleeping()))) return true;
        Object properties = entity.getExtendedProperties(PROPERTY_KEY);
        ISpellImmune provider = properties instanceof ISpellImmune ? (ISpellImmune) properties
            : entity instanceof ISpellImmune ? (ISpellImmune) entity : null;
        return provider != null && provider.isImmune();
    }
}
