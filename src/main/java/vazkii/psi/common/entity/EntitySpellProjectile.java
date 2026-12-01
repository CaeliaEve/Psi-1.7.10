package vazkii.psi.common.entity;

import java.util.UUID;
import java.util.function.Consumer;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;
import vazkii.psi.Psi;
import vazkii.psi.api.cad.CADComponentLookup;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.spell.SpellContext;

/** Legacy EntityThrowable bridge for Psi's ordinary projectile bullet. */
public class EntitySpellProjectile extends EntityThrowable implements IEntityAdditionalSpawnData {

    private static final String TAG_COLORIZER = "colorizer";
    private static final String TAG_BULLET = "bullet";
    private static final String TAG_TIME_ALIVE = "timeAlive";
    private static final String TAG_LAST_MOTION_X = "lastMotionX";
    private static final String TAG_LAST_MOTION_Y = "lastMotionY";
    private static final String TAG_LAST_MOTION_Z = "lastMotionZ";
    private static final String TAG_CASTER_UUID = "casterUUID";

    private ItemStack colorizer;
    private ItemStack bullet;
    private UUID casterUuid;
    private boolean impactHandled;
    public SpellContext context;
    public int timeAlive;

    public EntitySpellProjectile(World world) {
        super(world);
        setSize(0F, 0F);
    }

    public EntitySpellProjectile(World world, EntityLivingBase thrower) {
        super(world, thrower);
        setSize(0F, 0F);
        setRotation(thrower.rotationYaw + 180F, -thrower.rotationPitch);
        float speed = 1.5F;
        float yaw = rotationYaw / 180F * (float) Math.PI;
        float pitch = rotationPitch / 180F * (float) Math.PI;
        motionX = MathHelper.sin(yaw) * MathHelper.cos(pitch) * speed / 2D;
        motionZ = -(MathHelper.cos(yaw) * MathHelper.cos(pitch) * speed) / 2D;
        motionY = MathHelper.sin(pitch) * speed / 2D;
        casterUuid = thrower.getUniqueID();
    }

    public EntitySpellProjectile setInfo(EntityPlayer player, ItemStack colorizer, ItemStack bullet) {
        this.colorizer = colorizer == null ? null : colorizer.copy();
        this.bullet = bullet == null ? null : bullet.copy();
        casterUuid = player == null ? null : player.getUniqueID();
        return this;
    }

    @Override
    public void onUpdate() {
        updateFlight();
        timeAlive++;
        if (timeAlive > getLiveTime()) setDead();

        if (worldObj.isRemote) {
            int color = CADComponentLookup.color(colorizer);
            float r = (color >> 16 & 255) / 255F;
            float g = (color >> 8 & 255) / 255F;
            float b = (color & 255) / 255F;
            VectorMotion lookOrig = new VectorMotion(motionX, motionY, motionZ).normalize();
            for (int i = 0; i < getParticleCount(); i++) {
                VectorMotion look = lookOrig.copy();
                double spread = 0.6D;
                double distance = 0.15D;
                if (this instanceof EntitySpellGrenade) {
                    look.y += 1D;
                    distance = 0.05D;
                }
                look.x += (Math.random() - .5D) * spread;
                look.y += (Math.random() - .5D) * spread;
                look.z += (Math.random() - .5D) * spread;
                look.normalize().multiply(distance);
                Psi.proxy.spellProjectileParticle(
                    worldObj,
                    posX,
                    posY,
                    posZ,
                    1.2F,
                    r,
                    g,
                    b,
                    12,
                    look.x,
                    look.y,
                    look.z);
            }
        }
    }

    protected void updateFlight() {
        super.onUpdate();
    }

    public int getLiveTime() {
        return 600;
    }

    public int getParticleCount() {
        return 5;
    }

    @Override
    protected void onImpact(MovingObjectPosition position) {
        if (impactHandled) return;
        impactHandled = true;
        if (position.entityHit instanceof EntityLivingBase) {
            final EntityLivingBase attacked = (EntityLivingBase) position.entityHit;
            cast(spell -> spell.attackedEntity = attacked);
        } else {
            cast(null);
        }
    }

    public void cast(Consumer<SpellContext> callback) {
        EntityLivingBase thrower = getOwner();
        boolean canCast = false;
        if (thrower instanceof EntityPlayer && bullet != null && bullet.stackSize > 0
            && ISpellAcceptor.isContainer(bullet)) {
            SpellDocument spell = ISpellAcceptor.acceptor(bullet).getSpell();
            if (spell != null) {
                canCast = true;
                if (context == null) {
                    context = new SpellContext().setPlayer((EntityPlayer) thrower).setSpell(spell);
                }
                context.focalPoint = this;
            }
        }
        if (callback != null && context != null) callback.accept(context);
        if (canCast && context != null) context.safeExecute();
        setDead();
    }

    public EntityLivingBase getOwner() {
        EntityLivingBase owner = getThrower();
        if (owner != null) return owner;
        if (casterUuid == null || worldObj == null) return null;
        for (Object value : worldObj.playerEntities) {
            if (value instanceof EntityPlayer && casterUuid.equals(((EntityPlayer) value).getUniqueID())) {
                return (EntityPlayer) value;
            }
        }
        return null;
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeBoolean(casterUuid != null);
        if (casterUuid != null) {
            buffer.writeLong(casterUuid.getMostSignificantBits());
            buffer.writeLong(casterUuid.getLeastSignificantBits());
        }
        ByteBufUtils.writeItemStack(buffer, bullet);
        ByteBufUtils.writeItemStack(buffer, colorizer);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        casterUuid = buffer.readBoolean() ? new UUID(buffer.readLong(), buffer.readLong()) : null;
        bullet = ByteBufUtils.readItemStack(buffer);
        colorizer = ByteBufUtils.readItemStack(buffer);
    }

    @Override
    protected float getGravityVelocity() {
        return 0F;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        if (colorizer != null && colorizer.stackSize > 0 && colorizer.getItem() != null) {
            tag.setTag(TAG_COLORIZER, colorizer.writeToNBT(new NBTTagCompound()));
        }
        if (bullet != null && bullet.stackSize > 0 && bullet.getItem() != null) {
            tag.setTag(TAG_BULLET, bullet.writeToNBT(new NBTTagCompound()));
        }
        tag.setInteger(TAG_TIME_ALIVE, timeAlive);
        tag.setDouble(TAG_LAST_MOTION_X, motionX);
        tag.setDouble(TAG_LAST_MOTION_Y, motionY);
        tag.setDouble(TAG_LAST_MOTION_Z, motionZ);
        if (casterUuid != null) tag.setString(TAG_CASTER_UUID, casterUuid.toString());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        colorizer = tag.hasKey(TAG_COLORIZER, 10)
            ? ItemStack.loadItemStackFromNBT((NBTTagCompound) tag.getCompoundTag(TAG_COLORIZER).copy()) : null;
        bullet = tag.hasKey(TAG_BULLET, 10)
            ? ItemStack.loadItemStackFromNBT((NBTTagCompound) tag.getCompoundTag(TAG_BULLET).copy()) : null;
        timeAlive = tag.getInteger(TAG_TIME_ALIVE);
        motionX = tag.getDouble(TAG_LAST_MOTION_X);
        motionY = tag.getDouble(TAG_LAST_MOTION_Y);
        motionZ = tag.getDouble(TAG_LAST_MOTION_Z);
        if (tag.hasKey(TAG_CASTER_UUID, 8)) {
            try {
                casterUuid = UUID.fromString(tag.getString(TAG_CASTER_UUID));
            } catch (IllegalArgumentException ignored) {
                casterUuid = null;
            }
        } else casterUuid = null;
        impactHandled = false;
    }

    private static final class VectorMotion {

        private double x;
        private double y;
        private double z;

        private VectorMotion(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        private VectorMotion copy() {
            return new VectorMotion(x, y, z);
        }

        private VectorMotion normalize() {
            double length = Math.sqrt(x * x + y * y + z * z);
            if (length > 1.0E-9D) {
                x /= length;
                y /= length;
                z /= length;
            }
            return this;
        }

        private VectorMotion multiply(double value) {
            x *= value;
            y *= value;
            z *= value;
            return this;
        }
    }
}
