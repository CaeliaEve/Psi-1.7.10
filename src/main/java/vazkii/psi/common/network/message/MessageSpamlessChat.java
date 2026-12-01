package vazkii.psi.common.network.message;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/** Clientbound debug text with a stable magic value for replacing a chat line. */
public final class MessageSpamlessChat implements IMessage {

    private static final int BASE_MAGIC = 696969;
    private String message;
    private int magic;
    private boolean initialized;

    public MessageSpamlessChat() {}

    public MessageSpamlessChat(String message, int magic) {
        this.message = message == null ? "" : message;
        this.magic = BASE_MAGIC + magic;
        initialized = true;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        initialized = false;
        message = ByteBufUtils.readUTF8String(buffer);
        magic = buffer.readInt();
        initialized = true;
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        requirePayload();
        ByteBufUtils.writeUTF8String(buffer, message);
        buffer.writeInt(magic);
    }

    public String message() {
        requirePayload();
        return message;
    }

    public int magic() {
        requirePayload();
        return magic;
    }

    public MessageSpamlessChat snapshot() {
        requirePayload();
        return new MessageSpamlessChat(message, magic - BASE_MAGIC);
    }

    private void requirePayload() {
        if (!initialized) throw new IllegalStateException("Spamless chat has not been decoded");
    }
}
