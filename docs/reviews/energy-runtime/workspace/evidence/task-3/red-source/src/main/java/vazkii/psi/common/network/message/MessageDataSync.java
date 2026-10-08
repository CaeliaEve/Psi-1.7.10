package vazkii.psi.common.network.message;

import net.minecraft.nbt.NBTTagCompound;
import io.netty.buffer.ByteBuf;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;

public final class MessageDataSync implements EnergyMessage {
    public MessageDataSync() {}
    public MessageDataSync(NBTTagCompound tag) {}
    public void fromBytes(ByteBuf buffer) {}
    public void toBytes(ByteBuf buffer) {}
    public EnergyMessage snapshot() { return this; }
    public void apply(PsiPlayerProperties properties) {}
}
