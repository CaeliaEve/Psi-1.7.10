package vazkii.psi.common.entity;

import java.util.Random;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import vazkii.psi.common.spell.SpellContext;

/** Gravity-affected projectile that settles and casts after its fuse expires. */
public class EntitySpellGrenade extends EntitySpellProjectile {

    private EntityLivingBase attackTarget;
    private boolean fuseSound;

    public EntitySpellGrenade(World world) {
        super(world);
    }

    public EntitySpellGrenade(World world, EntityLivingBase thrower) {
        super(world, thrower);
        motionX *= 0.65D;
        motionY *= 0.65D;
        motionZ *= 0.65D;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!worldObj.isRemote && !isDead && timeAlive > 60 && explodes()) doExplosion();
    }

    @Override
    protected float getGravityVelocity() {
        return 0.05F;
    }

    @Override
    protected void onImpact(MovingObjectPosition position) {
        if (position.entityHit instanceof EntityLivingBase) {
            attackTarget = (EntityLivingBase) position.entityHit;
        }
        if (!worldObj.isRemote && !fuseSound && explodes()) {
            worldObj.playSoundEffect(posX, posY, posZ, "random.fuse", 2F, 1F);
            fuseSound = true;
        }
        motionX = motionY = motionZ = 0D;
        if (position.hitVec != null)
            setPosition(position.hitVec.xCoord, position.hitVec.yCoord, position.hitVec.zCoord);
    }

    public void doExplosion() {
        EntityLivingBase target = getAttackTarget();
        if (target != null) {
            cast(spell -> spell.attackedEntity = target);
        } else {
            cast(null);
        }
        if (!worldObj.isRemote) {
            worldObj.playSoundEffect(posX, posY, posZ, "random.explode", 0.5F, 1F);
            Random random = worldObj.rand;
            for (int i = 0; i < 20; i++) {
                worldObj.spawnParticle(
                    "largeexplode",
                    posX + (random.nextDouble() - 0.5D) * 0.75D,
                    posY + random.nextDouble() * 0.5D,
                    posZ + (random.nextDouble() - 0.5D) * 0.75D,
                    random.nextGaussian() * 0.1D,
                    random.nextGaussian() * 0.1D,
                    random.nextGaussian() * 0.1D);
            }
        }
    }

    public boolean explodes() {
        return true;
    }

    public EntityLivingBase getAttackTarget() {
        return attackTarget;
    }

    public void setAttackTarget(EntityLivingBase target) {
        attackTarget = target;
    }
}
