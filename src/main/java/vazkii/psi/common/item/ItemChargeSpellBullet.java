package vazkii.psi.common.item;

import java.util.ArrayList;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.common.entity.EntitySpellCharge;
import vazkii.psi.common.spell.SpellContext;

/** Long-lived charge bullet; the detonate spell owns its final execution. */
public final class ItemChargeSpellBullet extends ItemSpellBullet {

    public ItemChargeSpellBullet() {
        setUnlocalizedName("psi.spell_bullet_charge");
        setTextureName("psi:spell_bullet_charge");
    }

    @Override
    public ArrayList<Entity> castSpell(ItemStack stack, SpellContext context) {
        ItemStack cad = PsiAPI.getPlayerCAD(context.caster);
        ItemStack colorizer = cad != null && cad.getItem() instanceof ICAD
            ? ((ICAD) cad.getItem()).getComponentInSlot(cad, EnumCADComponent.DYE)
            : null;
        EntitySpellCharge projectile = new EntitySpellCharge(context.caster.worldObj, context.caster);
        projectile.setInfo(context.caster, colorizer, stack);
        projectile.context = context;
        context.caster.worldObj.spawnEntityInWorld(projectile);
        ArrayList<Entity> entities = new ArrayList<>();
        entities.add(projectile);
        return entities;
    }

    @Override
    public void predictSpell(ItemStack stack, SpellContext context) {}

    @Override
    public double getCostModifier(ItemStack stack) {
        return 1.151D;
    }

    @Override
    public String getBulletType() {
        return "charge";
    }
}
