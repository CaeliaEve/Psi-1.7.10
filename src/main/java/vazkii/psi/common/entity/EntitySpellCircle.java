package vazkii.psi.common.entity;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.api.spell.ISpellImmune;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.spell.SpellContext;

/** Persistent five-tick loopcast entity used by circle-style spell casting. */
public final class EntitySpellCircle extends Entity implements ISpellImmune, IEntityAdditionalSpawnData {

    public static final int CAST_TIMES = 20;
    public static final int CAST_DELAY = 5;

    private ItemStack bullet;
    private ItemStack colorizer;
    private UUID casterUuid;
    private int timeAlive;
    private int timesCast;
    private int lifetime = (CAST_TIMES + 2) * CAST_DELAY;
    private double directionX;
    private double directionY = 1D;
    private double directionZ;
    private double lookX;
    private double lookY = 1D;
    private double lookZ;
    private float scale = 1F;

    public EntitySpellCircle(World world) {
        super(world);
        setSize(0.25F, 0.25F);
    }

    public EntitySpellCircle setInfo(EntityPlayer player, ItemStack colorizer, ItemStack bullet) {
        this.colorizer = colorizer == null ? null : colorizer.copy();
        this.bullet = bullet == null ? null : bullet.copy();
        casterUuid = player == null ? null : player.getUniqueID();
        if (player != null) {
            Vec3 look = player.getLookVec();
            lookX = look.xCoord;
            lookY = look.yCoord;
            lookZ = look.zCoord;
        }
        return this;
    }

    public EntitySpellCircle setDirection(Vec3 direction) {
        if (direction != null) {
            directionX = direction.xCoord;
            directionY = direction.yCoord;
            directionZ = direction.zCoord;
        }
        return this;
    }

    public EntitySpellCircle setDirection(vazkii.psi.api.internal.Vector3 direction) {
        return setDirection(direction == null ? null : direction.toVec3D());
    }

    public Vec3 getDirection() {
        return Vec3.createVectorHelper(directionX, directionY, directionZ);
    }

    public EntitySpellCircle setLookAngle(Vec3 direction) {
        if (direction != null) {
            lookX = direction.xCoord;
            lookY = direction.yCoord;
            lookZ = direction.zCoord;
        }
        return this;
    }

    public EntitySpellCircle setLookAngle(vazkii.psi.api.internal.Vector3 direction) {
        return setLookAngle(direction == null ? null : direction.toVec3D());
    }

    public Vec3 getLookAngle() {
        return Vec3.createVectorHelper(lookX, lookY, lookZ);
    }

    public float getScale() {
        return scale;
    }

    public void setScale(float scale) {
        this.scale = Math.max(0.01F, scale);
    }

    public void setLifetime(int lifetime) {
        this.lifetime = Math.max(1, lifetime);
    }

    public int getLifetime() {
        return lifetime;
    }

    @Override
    protected void entityInit() {}

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (timeAlive > lifetime) {
            setDead();
            return;
        }
        if (!worldObj.isRemote && timeAlive > CAST_DELAY && timeAlive % CAST_DELAY == 0 && timesCast < CAST_TIMES) {
            EntityLivingBase caster = getCaster();
            if (caster instanceof EntityPlayer && bullet != null && ISpellAcceptor.isContainer(bullet)) {
                SpellDocument spell = ISpellAcceptor.acceptor(bullet).getSpell();
                timesCast++;
                if (spell != null) {
                    SpellContext context = new SpellContext().setPlayer((EntityPlayer) caster).setSpell(spell);
                    context.focalPoint = this;
                    context.loopcastIndex = timesCast - 1;
                    context.safeExecute();
                }
            }
        }
        timeAlive++;
    }

    public EntityLivingBase getCaster() {
        if (casterUuid == null || worldObj == null) return null;
        for (Object value : worldObj.playerEntities) {
            if (value instanceof EntityPlayer && casterUuid.equals(((EntityPlayer) value).getUniqueID()))
                return (EntityPlayer) value;
        }
        return null;
    }

    public ItemStack getColorizer() {
        return colorizer == null ? null : colorizer.copy();
    }

    public ItemStack getBullet() {
        return bullet == null ? null : bullet.copy();
    }

    public int getTimeAlive() {
        return timeAlive;
    }

    public int getTimesCast() {
        return timesCast;
    }

    @Override
    public boolean isImmune() {
        return true;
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
        buffer.writeInt(timeAlive);
        buffer.writeInt(timesCast);
        buffer.writeInt(lifetime);
        buffer.writeDouble(directionX).writeDouble(directionY).writeDouble(directionZ);
        buffer.writeDouble(lookX).writeDouble(lookY).writeDouble(lookZ);
        buffer.writeFloat(scale);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        casterUuid = buffer.readBoolean() ? new UUID(buffer.readLong(), buffer.readLong()) : null;
        bullet = ByteBufUtils.readItemStack(buffer);
        colorizer = ByteBufUtils.readItemStack(buffer);
        timeAlive = buffer.readInt();
        timesCast = buffer.readInt();
        lifetime = buffer.readInt();
        directionX = buffer.readDouble();
        directionY = buffer.readDouble();
        directionZ = buffer.readDouble();
        lookX = buffer.readDouble();
        lookY = buffer.readDouble();
        lookZ = buffer.readDouble();
        scale = buffer.readFloat();
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        if (bullet != null) tag.setTag("bullet", bullet.writeToNBT(new NBTTagCompound()));
        if (colorizer != null) tag.setTag("colorizer", colorizer.writeToNBT(new NBTTagCompound()));
        if (casterUuid != null) tag.setString("caster", casterUuid.toString());
        tag.setInteger("timeAlive", timeAlive);
        tag.setInteger("timesCast", timesCast);
        tag.setInteger("lifetime", lifetime);
        tag.setDouble("directionX", directionX);
        tag.setDouble("directionY", directionY);
        tag.setDouble("directionZ", directionZ);
        tag.setDouble("savedLookX", lookX);
        tag.setDouble("savedLookY", lookY);
        tag.setDouble("savedLookZ", lookZ);
        tag.setFloat("scale", scale);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        bullet = tag.hasKey("bullet", 10)
            ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("bullet")) : null;
        colorizer = tag.hasKey("colorizer", 10)
            ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("colorizer")) : null;
        if (tag.hasKey("caster", 8)) {
            try {
                casterUuid = UUID.fromString(tag.getString("caster"));
            } catch (IllegalArgumentException ignored) {
                casterUuid = null;
            }
        }
        timeAlive = tag.getInteger("timeAlive");
        timesCast = tag.getInteger("timesCast");
        lifetime = tag.hasKey("lifetime", 3) ? tag.getInteger("lifetime") : lifetime;
        directionX = tag.getDouble("directionX");
        directionY = tag.hasKey("directionY", 6) ? tag.getDouble("directionY") : 1D;
        directionZ = tag.getDouble("directionZ");
        lookX = tag.hasKey("savedLookX", 6) ? tag.getDouble("savedLookX") : tag.getDouble("lookX");
        lookY = tag.hasKey("savedLookY", 6) ? tag.getDouble("savedLookY") : 1D;
        lookZ = tag.hasKey("savedLookZ", 6) ? tag.getDouble("savedLookZ") : tag.getDouble("lookZ");
        scale = tag.hasKey("scale", 5) ? tag.getFloat("scale") : 1F;
    }
}
