package vazkii.psi.common.block;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import cpw.mods.fml.common.network.IGuiHandler;
import vazkii.psi.Psi;
import vazkii.psi.common.block.base.ModCADAssemblerBlock;
import vazkii.psi.common.block.tile.ContainerCADAssembler;
import vazkii.psi.common.block.tile.TileCADAssembler;

/** Forge GUI bridge that keeps client-only GUI classes behind the sided proxy. */
public final class CADAssemblerGuiHandler implements IGuiHandler {

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id != ModCADAssemblerBlock.GUI_ID) return null;
        if (!(world.getTileEntity(x, y, z) instanceof TileCADAssembler)) return null;
        return new ContainerCADAssembler(player.inventory, (TileCADAssembler) world.getTileEntity(x, y, z));
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id != ModCADAssemblerBlock.GUI_ID) return null;
        if (!(world.getTileEntity(x, y, z) instanceof TileCADAssembler)) return null;
        TileCADAssembler tile = (TileCADAssembler) world.getTileEntity(x, y, z);
        ContainerCADAssembler container = new ContainerCADAssembler(player.inventory, tile);
        return Psi.proxy.createCADAssemblerGui(container, tile, player);
    }
}
