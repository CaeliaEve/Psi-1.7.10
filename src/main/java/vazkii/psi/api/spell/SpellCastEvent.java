package vazkii.psi.api.spell;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.eventhandler.Event;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.spell.SpellContext;

/** Posted after dispatch, including handled spell runtime failures. */
public class SpellCastEvent extends Event {

    public final SpellDocument spell;
    public final SpellContext context;
    public final EntityPlayer player;
    public final PsiPlayerProperties playerData;
    public final ItemStack cad;
    public final ItemStack bullet;

    public SpellCastEvent(SpellDocument spell, SpellContext context, EntityPlayer player,
        PsiPlayerProperties playerData, ItemStack cad, ItemStack bullet) {
        this.spell = spell;
        this.context = context;
        this.player = player;
        this.playerData = playerData;
        this.cad = cad;
        this.bullet = bullet;
    }
}
