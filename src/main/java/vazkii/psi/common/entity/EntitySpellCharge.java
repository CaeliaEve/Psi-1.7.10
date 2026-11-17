package vazkii.psi.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.detonator.IDetonationHandler;

/** Long-lived grenade variant that only detonates through the detonation spell. */
public final class EntitySpellCharge extends EntitySpellGrenade implements IDetonationHandler {

    public EntitySpellCharge(World world) {
        super(world);
    }

    public EntitySpellCharge(World world, EntityLivingBase thrower) {
        super(world, thrower);
    }

    @Override
    public int getParticleCount() {
        return 2;
    }

    @Override
    public int getLiveTime() {
        return 6000;
    }

    @Override
    public boolean explodes() {
        return false;
    }

    @Override
    public Vector3 objectLocus() {
        return Vector3.fromEntity(this);
    }

    @Override
    public void detonate() {
        doExplosion();
    }
}
