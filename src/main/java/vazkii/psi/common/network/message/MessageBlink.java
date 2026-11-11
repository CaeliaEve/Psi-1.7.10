package vazkii.psi.common.network.message;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/** Relative player offset; no entity id or vanilla teleport acknowledgement. */
public final class MessageBlink implements IMessage {

    private double x, y, z;
    private boolean predictionEligible;
    private boolean initialized;

    public MessageBlink() {}

    public MessageBlink(double x, double y, double z, boolean predictionEligible) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.predictionEligible = predictionEligible;
        initialized = true;
    }

    public void fromBytes(ByteBuf buffer) {
        initialized = false;
        double dx = buffer.readDouble(), dy = buffer.readDouble(), dz = buffer.readDouble();
        boolean eligible = buffer.readBoolean();
        x = dx;
        y = dy;
        z = dz;
        predictionEligible = eligible;
        initialized = true;
    }

    public void toBytes(ByteBuf buffer) {
        requirePayload();
        buffer.writeDouble(x)
            .writeDouble(y)
            .writeDouble(z)
            .writeBoolean(predictionEligible);
    }

    public MessageBlink snapshot() {
        requirePayload();
        return new MessageBlink(x, y, z, predictionEligible);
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
        if (!initialized) throw new IllegalStateException("Blink has not been decoded");
    }
}
