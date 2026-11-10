package vazkii.psi.common.block;

import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import vazkii.psi.Psi;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.common.block.tile.TileProgrammer;
import vazkii.psi.common.item.ItemSpellDrive;

/** Native block entry with source geometry loaded by the client model system. */
public class BlockProgrammer extends BlockContainer {

    public BlockProgrammer() {
        super(Material.iron);
        setBlockName("psi.programmer");
        setBlockTextureName("psi:cad_assembler_bottom");
        setHardness(5F);
        setResistance(10F);
        setStepSound(soundTypeMetal);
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
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileProgrammer();
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        return setSpell(world, x, y, z, player, player == null ? null : player.getHeldItem());
    }

    /** Shared native block/item entry so sneaking item use follows the same programming rules. */
    public static boolean setSpell(World world, int x, int y, int z, EntityPlayer player, ItemStack stack) {
        if (!world.blockExists(x, y, z) || !(world.getBlock(x, y, z) instanceof BlockProgrammer)) return false;
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileProgrammer)) return false;
        TileProgrammer programmer = (TileProgrammer) tile;
        if (!programmer.canPlayerInteract(player)) return false;
        // Drives own import/export and must reach onItemUse without acquiring an editor lock here.
        if (stack != null && stack.getItem() instanceof ItemSpellDrive) return false;
        ISpellAcceptor acceptor = ISpellAcceptor.isAcceptor(stack) ? ISpellAcceptor.acceptor(stack) : null;
        boolean programming = programmer.isEnabled() && acceptor != null
            && (player.isSneaking() || !acceptor.requiresSneakForSpellSet());
        if (world.isRemote && !programming) Psi.proxy.openProgrammer(world, player, programmer);
        if (!world.isRemote) {
            if (programming) {
                boolean completed = programmer.program(player, acceptor);
                world.playSoundEffect(
                    x + 0.5D,
                    y + 0.5D,
                    z + 0.5D,
                    completed ? "psi:bullet_create" : "psi:compile_error",
                    0.5F,
                    1F);
            } else {
                programmer.beginEditing(player);
            }
            if (player instanceof EntityPlayerMP) {
                ((EntityPlayerMP) player).playerNetServerHandler.sendPacket(programmer.getDescriptionPacket());
            }
        }
        return true;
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
