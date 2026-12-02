package vazkii.psi.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** Gravity-affected projectile that settles and casts after its fuse expires. */
public class EntitySpellGrenade extends EntitySpellProjectile {

    private static final int LANDED_WATCHER = 20;
    private static final String TAG_LANDED = "landed";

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
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(LANDED_WATCHER, (byte) 0);
    }

    private boolean hasLanded() {
        return dataWatcher.getWatchableObjectByte(LANDED_WATCHER) != 0;
    }

    private void setLanded(boolean landed) {
        dataWatcher.updateObject(LANDED_WATCHER, (byte) (landed ? 1 : 0));
        if (landed) motionX = motionY = motionZ = 0D;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!worldObj.isRemote && !isDead && timeAlive > 60 && explodes()) doExplosion();
    }

    @Override
    protected void updateFlight() {
        if (!hasLanded()) {
            super.updateFlight();
        } else {
            // Keep ticking the entity and fuse without projectile collision or water movement.
            lastTickPosX = posX;
            lastTickPosY = posY;
            lastTickPosZ = posZ;
            onEntityUpdate();
            motionX = motionY = motionZ = 0D;
        }
    }

    @Override
    protected float getGravityVelocity() {
        return hasLanded() ? 0F : 0.05F;
    }

    @Override
    protected void onImpact(MovingObjectPosition position) {
        if (hasLanded()) return;
        setLanded(true);
        if (position.entityHit instanceof EntityLivingBase) {
            attackTarget = (EntityLivingBase) position.entityHit;
        }
        if (!worldObj.isRemote && !fuseSound && explodes()) {
            worldObj.playSoundEffect(posX, posY, posZ, "game.tnt.primed", 2F, 1F);
            fuseSound = true;
        }
        if (position.hitVec != null)
            setPosition(position.hitVec.xCoord, position.hitVec.yCoord, position.hitVec.zCoord);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean(TAG_LANDED, hasLanded());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setLanded(tag.getBoolean(TAG_LANDED));
    }

    public void doExplosion() {
        if (worldObj.isRemote || isDead) return;
        EntityLivingBase target = getAttackTarget();
        if (target != null) {
            cast(spell -> spell.attackedEntity = target);
        } else {
            cast(null);
        }
        worldObj.playSoundEffect(posX, posY, posZ, "random.explode", 0.5F, 1F);
        if (worldObj instanceof WorldServer) {
            ((WorldServer) worldObj).func_147487_a("largeexplode", posX, posY, posZ, 20, 0.2D, 0.15D, 0.2D, 0.1D);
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
