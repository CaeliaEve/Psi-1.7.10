package vazkii.psi.common.network.message;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.common.item.ItemExosuitController;

/** Serverbound controller mapping update. */
public final class MessageChangeControllerSlot implements IMessage {

    private int controlSlot;
    private int slot;
    private boolean initialized;

    public MessageChangeControllerSlot() {}

    public MessageChangeControllerSlot(int controlSlot, int slot) {
        this.controlSlot = controlSlot;
        this.slot = slot;
        initialized = true;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        initialized = false;
        controlSlot = buffer.readInt();
        slot = buffer.readInt();
        initialized = true;
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        requirePayload();
        buffer.writeInt(controlSlot).writeInt(slot);
    }

    public int controlSlot() { requirePayload(); return controlSlot; }
    public int slot() { requirePayload(); return slot; }

    public void apply(EntityPlayer player) {
        requirePayload();
        if (player == null || controlSlot < 0 || controlSlot >= ItemExosuitController.CONTROL_SLOT_COUNT || slot < 0)
            return;
        ItemStack held = player.getHeldItem();
        if (held != null && held.getItem() instanceof ItemExosuitController) {
            ItemStack armor = ItemExosuitController.controlledArmor(player.inventory.armorInventory, controlSlot);
            if (ISocketable.isSocketable(armor)) {
                ISocketable magazine = ISocketable.socketable(armor);
                if (!magazine.isSocketSlotAvailable(slot)) return;
                magazine.setSelectedSlot(slot);
            }
            ItemExosuitController.setSelectedControlSlot(held, controlSlot, slot);
            player.inventory.markDirty();
        }
    }

    private void requirePayload() {
        if (!initialized) throw new IllegalStateException("Controller slot has not been decoded");
    }
}
