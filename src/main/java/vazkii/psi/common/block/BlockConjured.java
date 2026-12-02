package vazkii.psi.common.block;

import java.util.Random;

import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import vazkii.psi.Psi;
import vazkii.psi.common.block.tile.TileConjured;

/** One native block identity for both spell modes; removal uses the world's scheduled queue. */
public class BlockConjured extends BlockContainer {

    public static final int SOLID = 1, LIGHT = 2;

    public BlockConjured() {
        super(Material.glass);
        setBlockName("psi.conjured");
        setBlockTextureName("psi:psidust_block");
        setHardness(0F);
        setStepSound(soundTypeGlass);
        setLightOpacity(0);
    }

    private boolean solid(IBlockAccess world, int x, int y, int z) {
        return (world.getBlockMetadata(x, y, z) & SOLID) != 0;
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
    public boolean isNormalCube() {
        return false;
    }

    @Override
    public boolean isNormalCube(IBlockAccess world, int x, int y, int z) {
        return false;
    }

    @Override
    public int getRenderType() {
        return -1;
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return null;
    }

    @Override
    public boolean canCreatureSpawn(EnumCreatureType type, IBlockAccess world, int x, int y, int z) {
        return false;
    }

    @Override
    public boolean isSideSolid(IBlockAccess world, int x, int y, int z, ForgeDirection side) {
        return solid(world, x, y, z);
    }

    @Override
    public boolean getBlocksMovement(IBlockAccess world, int x, int y, int z) {
        return !solid(world, x, y, z);
    }

    @Override
    public int getLightValue(IBlockAccess world, int x, int y, int z) {
        return (world.getBlockMetadata(x, y, z) & LIGHT) != 0 ? 15 : 0;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return solid(world, x, y, z) ? AxisAlignedBB.getBoundingBox(x, y, z, x + 1D, y + 1D, z + 1D) : null;
    }

    @Override
    public AxisAlignedBB getSelectedBoundingBoxFromPool(World world, int x, int y, int z) {
        double inset = solid(world, x, y, z) ? 0D : .25D;
        return AxisAlignedBB
            .getBoundingBox(x + inset, y + inset, z + inset, x + 1D - inset, y + 1D - inset, z + 1D - inset);
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        float inset = solid(world, x, y, z) ? 0F : .25F;
        setBlockBounds(inset, inset, inset, 1F - inset, 1F - inset, 1F - inset);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileConjured();
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        world.setBlockToAir(x, y, z);
    }

    @Override
    public void randomDisplayTick(World world, int x, int y, int z, Random random) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof TileConjured) Psi.proxy.conjuredParticles((TileConjured) tile);
    }
}
