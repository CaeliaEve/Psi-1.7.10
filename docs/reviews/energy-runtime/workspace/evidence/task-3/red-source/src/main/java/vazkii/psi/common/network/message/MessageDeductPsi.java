package vazkii.psi.common.network.message;

import io.netty.buffer.ByteBuf;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;

public final class MessageDeductPsi implements EnergyMessage {
    public MessageDeductPsi() {}
    public MessageDeductPsi(int previous, int current, int cooldown, boolean shatter) {}
    public void fromBytes(ByteBuf buffer) {}
    public void toBytes(ByteBuf buffer) {}
    public EnergyMessage snapshot() { return this; }
    public void apply(PsiPlayerProperties properties) {}
}
