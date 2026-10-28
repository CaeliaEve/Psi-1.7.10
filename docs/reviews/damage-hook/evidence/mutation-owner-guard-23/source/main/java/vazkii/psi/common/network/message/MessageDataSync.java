package vazkii.psi.common.network.message;

import net.minecraft.nbt.NBTTagCompound;

import cpw.mods.fml.common.network.ByteBufUtils;
import io.netty.buffer.ByteBuf;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;

/** Full persisted state, isolated both at construction and after native decoding. */
public final class MessageDataSync implements EnergyMessage {

    private NBTTagCompound payload;

    public MessageDataSync() {}

    public MessageDataSync(NBTTagCompound tag) {
        if (tag == null) throw new IllegalArgumentException("Missing full state");
        payload = (NBTTagCompound) tag.copy();
    }

    public void fromBytes(ByteBuf buffer) {
        payload = null;
        NBTTagCompound decoded = ByteBufUtils.readTag(buffer);
        if (decoded == null) throw new IllegalArgumentException("Missing full state");
        payload = (NBTTagCompound) decoded.copy();
    }

    public void toBytes(ByteBuf buffer) {
        ByteBufUtils.writeTag(buffer, state());
    }

    public EnergyMessage snapshot() {
        return new MessageDataSync(state());
    }

    public void apply(PsiPlayerProperties properties) {
        NBTTagCompound tag = state();
        properties.energyView()
            .capture(
                properties.state()
                    .availablePsi());
        properties.state()
            .read(tag);
    }

    private NBTTagCompound state() {
        if (payload == null) throw new IllegalStateException("Full state has not been decoded");
        return payload;
    }
}
