package vazkii.psi.common.network.message;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;
import vazkii.psi.api.cad.ISocketable;

/** Serverbound selected-slot update for the socketable item currently held by a player. */
public final class MessageChangeSocketableSlot implements IMessage {

    private int slot;
    private boolean initialized;

    public MessageChangeSocketableSlot() {}

    public MessageChangeSocketableSlot(int slot) {
        this.slot = slot;
        initialized = true;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        initialized = false;
        slot = buffer.readInt();
        initialized = true;
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        requirePayload();
        buffer.writeInt(slot);
    }

    public int slot() {
        requirePayload();
        return slot;
    }

    public void apply(EntityPlayer player) {
        requirePayload();
        if (player == null) return;
        ItemStack held = player.getHeldItem();
        if (ISocketable.isSocketable(held)) ISocketable.socketable(held).setSelectedSlot(slot);
    }

    private void requirePayload() {
        if (!initialized) throw new IllegalStateException("Socketable slot has not been decoded");
    }
}
