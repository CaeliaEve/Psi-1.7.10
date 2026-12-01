package vazkii.psi.common.item.tool;

import net.minecraft.item.ItemStack;

import vazkii.psi.api.spell.ISpellAcceptor;

/** A Psimetal tool programs the bullet in its selected socket. */
public interface IPsimetalTool extends ISpellAcceptor.Provider {

    @Override
    default ISpellAcceptor getSpellAcceptor(ItemStack stack) {
        return PsimetalToolHelper.spellAcceptor(stack);
    }
}
