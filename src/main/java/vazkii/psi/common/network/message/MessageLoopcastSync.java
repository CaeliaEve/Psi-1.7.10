package vazkii.psi.common.network.message;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/** Clientbound loopcast state for a tracked player entity. */
public final class MessageLoopcastSync implements IMessage {

    private int entityId;
    private byte loopcastState;
    private boolean initialized;

    public MessageLoopcastSync() {}

    public MessageLoopcastSync(int entityId, boolean loopcasting, int hand) {
        this(entityId, (byte) ((loopcasting ? 1 : 0) | (loopcasting && hand > 0 ? 2 : 0)));
    }

    public MessageLoopcastSync(int entityId, byte loopcastState) {
        this.entityId = entityId;
        this.loopcastState = loopcastState;
        initialized = true;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        initialized = false;
        entityId = buffer.readInt();
        loopcastState = buffer.readByte();
        initialized = true;
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        requirePayload();
        buffer.writeInt(entityId).writeByte(loopcastState);
    }

    public int entityId() {
        requirePayload();
        return entityId;
    }

    public boolean loopcasting() {
        requirePayload();
        return (loopcastState & 1) != 0;
    }

    public byte loopcastState() {
        requirePayload();
        return loopcastState;
    }

    public int hand() {
        requirePayload();
        return (loopcastState & 2) != 0 ? 1 : 0;
    }

    public MessageLoopcastSync snapshot() {
        requirePayload();
        return new MessageLoopcastSync(entityId, loopcastState);
    }

    private void requirePayload() {
        if (!initialized) throw new IllegalStateException("Loopcast sync has not been decoded");
    }
}
