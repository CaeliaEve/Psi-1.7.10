package vazkii.psi.common.network.message;

import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;
import vazkii.psi.api.internal.Vector3;

/** Clientbound sparkle trail emitted by the Particle Trail trick. */
public final class MessageParticleTrail implements IMessage {

    private double x, y, z;
    private double dx, dy, dz;
    private double length;
    private int time;
    private ItemStack cad;
    private boolean initialized;

    public MessageParticleTrail() {}

    public MessageParticleTrail(Vector3 position, Vector3 direction, double length, int time, ItemStack cad) {
        if (position == null || direction == null) throw new IllegalArgumentException("Missing trail vector");
        x = position.x;
        y = position.y;
        z = position.z;
        dx = direction.x;
        dy = direction.y;
        dz = direction.z;
        this.length = length;
        this.time = time;
        this.cad = cad == null ? null : cad.copy();
        initialized = true;
    }

    public void fromBytes(ByteBuf buffer) {
        initialized = false;
        x = buffer.readDouble();
        y = buffer.readDouble();
        z = buffer.readDouble();
        dx = buffer.readDouble();
        dy = buffer.readDouble();
        dz = buffer.readDouble();
        length = buffer.readDouble();
        time = buffer.readInt();
        cad = ByteBufUtils.readItemStack(buffer);
        initialized = true;
    }

    public void toBytes(ByteBuf buffer) {
        requirePayload();
        buffer.writeDouble(x)
            .writeDouble(y)
            .writeDouble(z)
            .writeDouble(dx)
            .writeDouble(dy)
            .writeDouble(dz)
            .writeDouble(length)
            .writeInt(time);
        ByteBufUtils.writeItemStack(buffer, cad);
    }

    public MessageParticleTrail snapshot() {
        requirePayload();
        return new MessageParticleTrail(new Vector3(x, y, z), new Vector3(dx, dy, dz), length, time, cad);
    }

    public double x() {
        requirePayload();
        return x;
    }

    public double y() {
        requirePayload();
        return y;
    }

    public double z() {
        requirePayload();
        return z;
    }

    public double dx() {
        requirePayload();
        return dx;
    }

    public double dy() {
        requirePayload();
        return dy;
    }

    public double dz() {
        requirePayload();
        return dz;
    }

    public double length() {
        requirePayload();
        return length;
    }

    public int time() {
        requirePayload();
        return time;
    }

    public ItemStack cad() {
        requirePayload();
        return cad == null ? null : cad.copy();
    }

    private void requirePayload() {
        if (!initialized) throw new IllegalStateException("Particle trail has not been decoded");
    }
}
