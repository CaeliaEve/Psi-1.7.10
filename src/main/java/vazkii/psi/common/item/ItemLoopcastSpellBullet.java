package vazkii.psi.common.item;

import java.util.ArrayList;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import vazkii.psi.common.legacy.player.NetworkPlayerPsiSync;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;
import vazkii.psi.common.spell.SpellContext;

/** CAD-only bullet that executes its spell once per continued loopcast. */
public final class ItemLoopcastSpellBullet extends ItemSpellBullet {

    public ItemLoopcastSpellBullet() {
        setUnlocalizedName("psi.spell_bullet_loop");
        setTextureName("psi:spell_bullet_loop");
    }

    @Override
    public ArrayList<Entity> castSpell(ItemStack stack, SpellContext context) {
        PsiPlayerProperties data = PsiPlayerProperties.get(context.caster);
        int hand = context.caster.inventory.currentItem;
        if (!data.loopcasting() || data.loopcastHand() != hand) {
            data.setLoopcastState(true, hand);
            context.safeExecute();
            NetworkPlayerPsiSync.INSTANCE.sendLoopcast(context.caster, true, hand);
        }
        return new ArrayList<>();
    }

    @Override
    public void predictSpell(ItemStack stack, SpellContext context) {
        if (context.caster.worldObj.isRemote) {
            PsiPlayerProperties data = PsiPlayerProperties.get(context.caster);
            int hand = context.caster.inventory.currentItem;
            if (!data.loopcasting() || data.loopcastHand() != hand) {
                data.setLoopcastState(true, hand);
                context.safePredict();
            }
        }
    }

    /** Called by the CAD continuation path when a loopcast tick is accepted. */
    public boolean loopcastSpell(ItemStack stack, SpellContext context) {
        context.safeExecute();
        return true;
    }

    @Override
    public boolean predictLoopcastSpell(ItemStack stack, SpellContext context) {
        context.safePredict();
        return true;
    }

    @Override
    public double getCostModifier(ItemStack stack) {
        return 1.0D;
    }

    @Override
    public String getBulletType() {
        return "loopcast";
    }

    @Override
    public boolean isCADOnlyContainer(ItemStack stack) {
        return true;
    }
}
