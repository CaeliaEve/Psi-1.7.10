package vazkii.psi.common.network.message;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/** Clientbound Eidos reversal timer synchronization. */
public final class MessageEidosSync implements IMessage {

    private int reversionTime;
    private boolean initialized;

    public MessageEidosSync() {}

    public MessageEidosSync(int reversionTime) {
        this.reversionTime = Math.max(0, reversionTime);
        initialized = true;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        initialized = false;
        reversionTime = Math.max(0, buffer.readInt());
        initialized = true;
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        requirePayload();
        buffer.writeInt(reversionTime);
    }

    public int reversionTime() {
        requirePayload();
        return reversionTime;
    }

    public MessageEidosSync snapshot() {
        requirePayload();
        return new MessageEidosSync(reversionTime);
    }

    private void requirePayload() {
        if (!initialized) throw new IllegalStateException("Eidos sync has not been decoded");
    }
}
