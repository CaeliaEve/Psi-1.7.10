package vazkii.psi.common.item.tool;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import vazkii.psi.common.block.BlockProgrammer;

public final class ItemPsimetalSword extends ItemSword implements IPsimetalTool {

    public ItemPsimetalSword(ToolMaterial material) {
        super(material);
        setUnlocalizedName("psi.psimetal_sword");
        setTextureName("psi:psimetal_sword");
    }

    @Override
    public boolean hitEntity(ItemStack stack, EntityLivingBase target, EntityLivingBase attacker) {
        PsimetalToolHelper.hitEntity(stack, target, attacker);
        return super.hitEntity(stack, target, attacker);
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        PsimetalToolHelper.regen(stack, entity);
    }

    @Override
    public boolean getIsRepairable(ItemStack toRepair, ItemStack repair) {
        return PsimetalToolHelper.isRepairMaterial(repair);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        return BlockProgrammer.setSpell(world, x, y, z, player, stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(PsimetalToolHelper.selectedSpellTooltip(stack));
    }
}
