package vazkii.psi.common.network.message;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/** Double precision additive delta, distinct from vanilla's absolute velocity packet. */
public final class MessageAdditiveMotion implements IMessage {

    private int entityId;
    private double x, y, z;
    private boolean predictionEligible;
    private boolean initialized;

    public MessageAdditiveMotion() {}

    public MessageAdditiveMotion(int entityId, double x, double y, double z, boolean predictionEligible) {
        this.entityId = entityId;
        this.x = x;
        this.y = y;
        this.z = z;
        this.predictionEligible = predictionEligible;
        initialized = true;
    }

    public void fromBytes(ByteBuf buffer) {
        initialized = false;
        int id = buffer.readInt();
        double dx = buffer.readDouble(), dy = buffer.readDouble(), dz = buffer.readDouble();
        boolean eligible = buffer.readBoolean();
        entityId = id;
        x = dx;
        y = dy;
        z = dz;
        predictionEligible = eligible;
        initialized = true;
    }

    public void toBytes(ByteBuf buffer) {
        requirePayload();
        buffer.writeInt(entityId)
            .writeDouble(x)
            .writeDouble(y)
            .writeDouble(z)
            .writeBoolean(predictionEligible);
    }

    public MessageAdditiveMotion snapshot() {
        requirePayload();
        return new MessageAdditiveMotion(entityId, x, y, z, predictionEligible);
    }

    public int entityId() {
        requirePayload();
        return entityId;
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

    public boolean predictionEligible() {
        requirePayload();
        return predictionEligible;
    }

    private void requirePayload() {
        if (!initialized) throw new IllegalStateException("Motion has not been decoded");
    }
}
