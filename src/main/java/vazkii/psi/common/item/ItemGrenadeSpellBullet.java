package vazkii.psi.common.item;

import java.util.ArrayList;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.common.entity.EntitySpellGrenade;
import vazkii.psi.common.spell.SpellContext;

/** Gravity-affected spell bullet that detonates after it lands or times out. */
public final class ItemGrenadeSpellBullet extends ItemSpellBullet {

    public ItemGrenadeSpellBullet() {
        setUnlocalizedName("psi.spell_bullet_grenade");
        setTextureName("psi:spell_bullet_grenade");
    }

    @Override
    public ArrayList<Entity> castSpell(ItemStack stack, SpellContext context) {
        ItemStack cad = PsiAPI.getPlayerCAD(context.caster);
        ItemStack colorizer = cad != null && cad.getItem() instanceof ICAD
            ? ((ICAD) cad.getItem()).getComponentInSlot(cad, EnumCADComponent.DYE)
            : null;
        EntitySpellGrenade projectile = new EntitySpellGrenade(context.caster.worldObj, context.caster);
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
        return 1.05D;
    }

    @Override
    public String getBulletType() {
        return "grenade";
    }
}
