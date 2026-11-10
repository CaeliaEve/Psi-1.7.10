package vazkii.psi.common.block;

import net.minecraft.entity.player.EntityPlayer;

import vazkii.psi.common.legacy.spell.SpellDocument;

public interface SpellProgrammer {

    void setSpellFromEditor(EntityPlayer player, SpellDocument spell);

    boolean canCompile(EntityPlayer player);

    SpellDocument getSpellForDrive();

    boolean setSpellFromDrive(EntityPlayer player, SpellDocument spell);
}
