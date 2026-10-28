package vazkii.psi.common.network.message;

import io.netty.buffer.ByteBuf;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;

public final class MessagePsiOverflow implements EnergyMessage {

    private boolean overflowed, initialized;

    public MessagePsiOverflow() {}

    public MessagePsiOverflow(boolean overflowed) {
        this.overflowed = overflowed;
        initialized = true;
    }

    public void fromBytes(ByteBuf buffer) {
        initialized = false;
        overflowed = buffer.readBoolean();
        initialized = true;
    }

    public void toBytes(ByteBuf buffer) {
        requirePayload();
        buffer.writeBoolean(overflowed);
    }

    public EnergyMessage snapshot() {
        requirePayload();
        return new MessagePsiOverflow(overflowed);
    }

    public void apply(PsiPlayerProperties properties) {
        requirePayload();
        properties.state()
            .overflowed(overflowed);
    }

    private void requirePayload() {
        if (!initialized) throw new IllegalStateException("Overflow has not been decoded");
    }
}
