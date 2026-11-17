package vazkii.psi.common.network.message;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/** Clientbound spell error marker used by the legacy programmer/chat UI. */
public final class MessageSpellError implements IMessage {

    private String message;
    private int x;
    private int y;
    private boolean initialized;

    public MessageSpellError() {}

    public MessageSpellError(String message, int x, int y) {
        this.message = message == null ? "" : message;
        this.x = x;
        this.y = y;
        initialized = true;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        initialized = false;
        message = ByteBufUtils.readUTF8String(buffer);
        x = buffer.readInt();
        y = buffer.readInt();
        initialized = true;
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        requirePayload();
        ByteBufUtils.writeUTF8String(buffer, message);
        buffer.writeInt(x).writeInt(y);
    }

    public String message() {
        requirePayload();
        return message;
    }

    public int x() {
        requirePayload();
        return x;
    }

    public int y() {
        requirePayload();
        return y;
    }

    public MessageSpellError snapshot() {
        requirePayload();
        return new MessageSpellError(message, x, y);
    }

    private void requirePayload() {
        if (!initialized) throw new IllegalStateException("Spell error has not been decoded");
    }
}
