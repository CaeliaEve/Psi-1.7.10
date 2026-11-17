package vazkii.psi.common.item;

import java.util.ArrayList;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;

import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.common.entity.EntitySpellProjectile;
import vazkii.psi.common.spell.SpellContext;

/** A spell bullet that delays execution until its projectile hits something. */
public final class ItemProjectileSpellBullet extends ItemSpellBullet {

    public ItemProjectileSpellBullet() {
        setUnlocalizedName("psi.spell_bullet_projectile");
        setTextureName("psi:spell_bullet_projectile");
    }

    @Override
    public ArrayList<Entity> castSpell(ItemStack stack, SpellContext context) {
        ItemStack cad = PsiAPI.getPlayerCAD(context.caster);
        ItemStack colorizer = null;
        if (cad != null && cad.getItem() instanceof ICAD) {
            colorizer = ((ICAD) cad.getItem()).getComponentInSlot(cad, EnumCADComponent.DYE);
        }
        EntitySpellProjectile projectile = new EntitySpellProjectile(context.caster.worldObj, context.caster);
        projectile.setInfo(context.caster, colorizer, stack);
        projectile.context = context;
        context.caster.worldObj.spawnEntityInWorld(projectile);
        ArrayList<Entity> entities = new ArrayList<>();
        entities.add(projectile);
        return entities;
    }

    @Override
    public void predictSpell(ItemStack stack, SpellContext context) {
        // Projectile casting has no client prediction prefix.
    }

    @Override
    public double getCostModifier(ItemStack stack) {
        return 1.02D;
    }

    @Override
    public String getBulletType() {
        return "projectile";
    }
}
