package vazkii.psi.common.legacy.cad;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;
import vazkii.psi.common.legacy.spell.SpellDocument;

/** Programs the selected bullet copy, then commits it to this CAD's magazine on the server. */
public final class LegacyCADSpellAcceptor implements ISpellAcceptor {

    private final ItemStack cad;

    public LegacyCADSpellAcceptor(ItemStack cad) {
        this.cad = cad;
    }

    @Override
    public void setSpell(EntityPlayer player, SpellDocument spell) {
        if (player == null || player.worldObj.isRemote) return;
        ISocketable magazine = ISocketable.socketable(cad);
        int slot = magazine.getSelectedSlot();
        ItemStack bullet = magazine.getBulletInSocket(slot);
        if (!ISpellAcceptor.isAcceptor(bullet)) return;
        ISpellAcceptor.acceptor(bullet)
            .setSpell(player, spell);
        magazine.setBulletInSocket(slot, bullet);
        PsiPlayerProperties.get(player)
            .setCADProgrammingCooldown(10);
    }

    @Override
    public SpellDocument getSpell() {
        return null;
    }

    @Override
    public boolean requiresSneakForSpellSet() {
        return true;
    }
}
