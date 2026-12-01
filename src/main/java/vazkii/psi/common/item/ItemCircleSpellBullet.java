package vazkii.psi.common.item;

import java.util.ArrayList;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.common.util.ForgeDirection;

import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.entity.EntitySpellCircle;
import vazkii.psi.common.spell.SpellContext;

/** Places a persistent spell circle at the first block hit in the caster's view. */
public final class ItemCircleSpellBullet extends ItemSpellBullet {

    public ItemCircleSpellBullet() {
        setUnlocalizedName("psi.spell_bullet_circle");
        setTextureName("psi:spell_bullet_circle");
    }

    @Override
    public ArrayList<Entity> castSpell(ItemStack stack, SpellContext context) {
        ItemStack cad = PsiAPI.getPlayerCAD(context.caster);
        ItemStack colorizer = cad != null && cad.getItem() instanceof ICAD
            ? ((ICAD) cad.getItem()).getComponentInSlot(cad, EnumCADComponent.DYE)
            : null;
        Vec3 look = context.caster.getLookVec();
        Vec3 start = Vec3.createVectorHelper(
            context.caster.posX,
            context.caster.posY + context.caster.getEyeHeight(),
            context.caster.posZ);
        Vec3 end = start.addVector(look.xCoord * 32D, look.yCoord * 32D, look.zCoord * 32D);
        MovingObjectPosition hit = context.caster.worldObj.rayTraceBlocks(start, end, false);
        if (hit == null || hit.hitVec == null) return new ArrayList<>();
        EntitySpellCircle circle = new EntitySpellCircle(context.caster.worldObj)
            .setInfo(context.caster, colorizer, stack);
        ForgeDirection dir = ForgeDirection.getOrientation(hit.sideHit);
        circle.setDirection(new Vector3(dir.offsetX, dir.offsetY, dir.offsetZ));
        circle.setPosition(hit.hitVec.xCoord, hit.hitVec.yCoord, hit.hitVec.zCoord);
        context.caster.worldObj.spawnEntityInWorld(circle);
        ArrayList<Entity> entities = new ArrayList<>();
        entities.add(circle);
        return entities;
    }

    @Override
    public void predictSpell(ItemStack stack, SpellContext context) {}

    @Override
    public double getCostModifier(ItemStack stack) {
        return EntitySpellCircle.CAST_TIMES * 0.75D;
    }

    @Override
    public String getBulletType() {
        return "circle";
    }

    @Override
    public boolean isCADOnlyContainer(ItemStack stack) {
        return true;
    }
}
