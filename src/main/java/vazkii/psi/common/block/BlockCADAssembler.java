package vazkii.psi.common.block;

import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import vazkii.psi.Psi;
import vazkii.psi.common.block.tile.TileCADAssembler;

/** Legacy CAD assembler block. The tile owns the component and bullet inventory. */
public final class BlockCADAssembler extends BlockContainer {

    public BlockCADAssembler() {
        super(Material.iron);
        setBlockName("psi.cad_assembler");
        setBlockTextureName("psi:cad_assembler_bottom_top");
        setHardness(5F);
        setResistance(10F);
        setStepSound(soundTypeMetal);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileCADAssembler();
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public int getRenderType() {
        return 0;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (!world.isRemote) player.openGui(Psi.INSTANCE, vazkii.psi.common.block.base.ModCADAssemblerBlock.GUI_ID, world, x, y, z);
        return true;
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int quadrant = MathHelper.floor_double(placer.rotationYaw * 4D / 360D + 0.5D) & 3;
        int facing = new int[] { 2, 5, 3, 4 }[quadrant];
        world.setBlockMetadataWithNotify(x, y, z, facing, 3);
    }

    @Override
    public boolean hasComparatorInputOverride() {
        return true;
    }

    @Override
    public int getComparatorInputOverride(World world, int x, int y, int z, int side) {
        TileEntity tile = world.getTileEntity(x, y, z);
        return tile instanceof TileCADAssembler ? ((TileCADAssembler) tile).getComparatorValue() : 0;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, net.minecraft.block.Block oldBlock, int oldMeta) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof TileCADAssembler) {
            ((TileCADAssembler) tile).dropContents(world, x, y, z);
        }
        super.breakBlock(world, x, y, z, oldBlock, oldMeta);
    }
}
