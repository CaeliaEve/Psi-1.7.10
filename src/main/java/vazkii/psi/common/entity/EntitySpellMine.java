package vazkii.psi.common.entity;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

/** Charge variant that arms on nearby living entities and detonates after they leave. */
public final class EntitySpellMine extends EntitySpellGrenade {

    private boolean triggered;
    private boolean triggerSound;

    public EntitySpellMine(World world) {
        super(world);
    }

    public EntitySpellMine(World world, EntityLivingBase thrower) {
        super(world, thrower);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) return;
        List<?> entities = worldObj.getEntitiesWithinAABB(
            EntityLivingBase.class,
            boundingBox.expand(1D, 1D, 1D));
        Entity owner = getOwner();
        if (owner != null && timeAlive < 30) entities.remove(owner);
        if (!entities.isEmpty()) {
            if (!triggered && !worldObj.isRemote && !triggerSound) {
                worldObj.playSoundEffect(posX, posY, posZ, "random.click", 0.5F, 0.6F);
                triggerSound = true;
            }
            triggered = true;
            Object target = entities.get(0);
            if (target instanceof EntityLivingBase) setAttackTarget((EntityLivingBase) target);
        } else if (triggered) {
            doExplosion();
        }
    }

    @Override
    public int getParticleCount() {
        return 1;
    }

    @Override
    public int getLiveTime() {
        return 6000;
    }

    @Override
    public boolean explodes() {
        return false;
    }
}
