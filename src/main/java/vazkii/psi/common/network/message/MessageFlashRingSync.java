package vazkii.psi.common.network.message;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;

/** Serverbound flash ring editor update using the legacy spell document codec. */
public final class MessageFlashRingSync implements IMessage {

    private SpellDocument spell;

    public MessageFlashRingSync() {}

    public MessageFlashRingSync(SpellDocument spell) {
        if (spell == null) throw new IllegalArgumentException("Missing flash ring spell");
        this.spell = SpellDocumentCodec.read(SpellDocumentCodec.write(spell));
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        spell = null;
        NBTTagCompound tag = ByteBufUtils.readTag(buffer);
        if (tag == null) throw new IllegalArgumentException("Missing flash ring spell");
        spell = SpellDocumentCodec.read(tag);
        if (spell == null) throw new IllegalArgumentException("Invalid flash ring spell");
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        if (spell == null) throw new IllegalStateException("Flash ring spell has not been decoded");
        ByteBufUtils.writeTag(buffer, SpellDocumentCodec.write(spell));
    }

    public SpellDocument spell() {
        if (spell == null) throw new IllegalStateException("Flash ring spell has not been decoded");
        return spell.copy();
    }

    public void apply(EntityPlayer player) {
        if (spell == null || player == null) return;
        apply(player, player.getHeldItem());
        if (!ISpellAcceptor.isAcceptor(player.getHeldItem())) apply(player, player.getCurrentEquippedItem());
    }

    private boolean apply(EntityPlayer player, ItemStack stack) {
        if (!ISpellAcceptor.isAcceptor(stack)) return false;
        ISpellAcceptor acceptor = ISpellAcceptor.acceptor(stack);
        if (acceptor.requiresSneakForSpellSet() && !player.isSneaking()) return false;
        acceptor.setSpell(player, spell.copy());
        return true;
    }
}
