package vazkii.psi.common.network.message;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;
import vazkii.psi.common.item.ItemFlashRing;
import vazkii.psi.common.item.ItemSpellDrive;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;

/** Serverbound flash ring editor update using the legacy spell document codec. */
public final class MessageFlashRingSync implements IMessage {

    private SpellDocument spell;
    private boolean initialized;

    public MessageFlashRingSync() {}

    public MessageFlashRingSync(SpellDocument spell) {
        this.spell = spell == null ? null : SpellDocumentCodec.read(SpellDocumentCodec.write(spell));
        initialized = true;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        initialized = false;
        NBTTagCompound tag = ByteBufUtils.readTag(buffer);
        spell = tag == null ? null : SpellDocumentCodec.read(tag);
        initialized = true;
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        requirePayload();
        ByteBufUtils.writeTag(buffer, spell == null ? null : SpellDocumentCodec.write(spell));
    }

    public SpellDocument spell() {
        requirePayload();
        return spell == null ? null : spell.copy();
    }

    public MessageFlashRingSync snapshot() {
        MessageFlashRingSync snapshot = new MessageFlashRingSync();
        snapshot.spell = spell();
        snapshot.initialized = true;
        return snapshot;
    }

    public void apply(EntityPlayer player) {
        if (!initialized || player == null) return;
        ItemStack stack = player.getHeldItem();
        if (stack == null || !(stack.getItem() instanceof ItemFlashRing)) return;
        ItemSpellDrive.setSpell(stack, isBlank(spell) ? null : spell);
        if (player instanceof EntityPlayerMP) player.inventoryContainer.detectAndSendChanges();
    }

    private static boolean isBlank(SpellDocument document) {
        if (document == null) return true;
        if (!document.name().isEmpty()) return false;
        for (int x = 0; x < SpellDocument.GRID_SIZE; x++) {
            for (int y = 0; y < SpellDocument.GRID_SIZE; y++) {
                if (document.get(x, y) != null) return false;
            }
        }
        return true;
    }

    private void requirePayload() {
        if (!initialized) throw new IllegalStateException("Flash ring spell has not been decoded");
    }
}
