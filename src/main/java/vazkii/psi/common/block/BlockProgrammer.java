package vazkii.psi.common.block;

import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import vazkii.psi.common.block.tile.TileProgrammer;

/** Native static block entry; the source's model and editor belong to the client port. */
public class BlockProgrammer extends BlockContainer {

    public BlockProgrammer() {
        super(Material.iron);
        setBlockName("psi.programmer");
        setBlockTextureName("psi:programmer_bottom");
        setHardness(5F);
        setResistance(10F);
        setStepSound(soundTypeMetal);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileProgrammer();
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int quadrant = MathHelper.floor_double(placer.rotationYaw * 4D / 360D + 0.5D) & 3;
        int facing = new int[] { 2, 5, 3, 4 }[quadrant];
        world.setBlockMetadataWithNotify(x, y, z, (world.getBlockMetadata(x, y, z) & 8) | facing, 3);
    }

    @Override
    public boolean hasComparatorInputOverride() {
        return true;
    }

    @Override
    public int getComparatorInputOverride(World world, int x, int y, int z, int side) {
        if (!world.blockExists(x, y, z)) return 0;
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileProgrammer)) return 0;
        TileProgrammer programmer = (TileProgrammer) tile;
        return programmer.canCompile(null) ? 2 : programmer.isEnabled() ? 1 : 0;
    }
}
