package vazkii.psi.common.network.message;

import io.netty.buffer.ByteBuf;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;

public final class MessagePsiOverflow implements EnergyMessage {
    public MessagePsiOverflow() {}
    public MessagePsiOverflow(boolean overflowed) {}
    public void fromBytes(ByteBuf buffer) {}
    public void toBytes(ByteBuf buffer) {}
    public EnergyMessage snapshot() { return this; }
    public void apply(PsiPlayerProperties properties) {}
}
