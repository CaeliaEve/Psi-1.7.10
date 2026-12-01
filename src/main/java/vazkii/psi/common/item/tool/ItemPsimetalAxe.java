package vazkii.psi.common.item.tool;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import vazkii.psi.common.block.BlockProgrammer;

public final class ItemPsimetalAxe extends ItemAxe implements IPsimetalTool {

    public ItemPsimetalAxe(ToolMaterial material) {
        super(material);
        setUnlocalizedName("psi.psimetal_axe");
        setTextureName("psi:psimetal_axe");
    }

    @Override
    public boolean onBlockDestroyed(ItemStack stack, World world, Block block, int x, int y, int z,
        EntityLivingBase entity) {
        PsimetalToolHelper.onBlockDestroyed(stack, world, block, x, y, z, entity);
        return super.onBlockDestroyed(stack, world, block, x, y, z, entity);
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
