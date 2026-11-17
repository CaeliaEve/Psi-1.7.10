package vazkii.psi.common.network.message;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/** Clientbound visual effect parameters; effect type 0 is the source craft burst. */
public final class MessageVisualEffect implements IMessage {

    public static final int TYPE_CRAFT = 0;

    private int color;
    private double x, y, z, width, height, offset;
    private int effectType;
    private boolean initialized;

    public MessageVisualEffect() {}

    public MessageVisualEffect(int color, double x, double y, double z, double width, double height, double offset,
        int effectType) {
        this.color = color;
        this.x = x;
        this.y = y;
        this.z = z;
        this.width = width;
        this.height = height;
        this.offset = offset;
        this.effectType = effectType;
        initialized = true;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        initialized = false;
        color = buffer.readInt();
        x = buffer.readDouble();
        y = buffer.readDouble();
        z = buffer.readDouble();
        width = buffer.readDouble();
        height = buffer.readDouble();
        offset = buffer.readDouble();
        effectType = buffer.readInt();
        initialized = true;
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        requirePayload();
        buffer.writeInt(color)
            .writeDouble(x).writeDouble(y).writeDouble(z)
            .writeDouble(width).writeDouble(height).writeDouble(offset)
            .writeInt(effectType);
    }

    public int color() { requirePayload(); return color; }
    public double x() { requirePayload(); return x; }
    public double y() { requirePayload(); return y; }
    public double z() { requirePayload(); return z; }
    public double width() { requirePayload(); return width; }
    public double height() { requirePayload(); return height; }
    public double offset() { requirePayload(); return offset; }
    public int effectType() { requirePayload(); return effectType; }

    public MessageVisualEffect snapshot() {
        requirePayload();
        return new MessageVisualEffect(color, x, y, z, width, height, offset, effectType);
    }

    private void requirePayload() {
        if (!initialized) throw new IllegalStateException("Visual effect has not been decoded");
    }
}
