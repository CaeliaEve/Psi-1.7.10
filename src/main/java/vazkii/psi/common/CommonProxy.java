package vazkii.psi.common;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.INetHandler;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import vazkii.psi.common.block.tile.TileProgrammer;
import vazkii.psi.common.network.message.EnergyMessage;

/** Dedicated-server boundary; only the injected client proxy may accept client packets. */
public class CommonProxy {

    public void registerHandlers() {}

    public void openProgrammer(World world, EntityPlayer player, TileProgrammer tile) {}

    public AxisAlignedBB programmerRenderBounds(TileProgrammer tile) {
        return AxisAlignedBB.getBoundingBox(
            tile.xCoord,
            tile.yCoord,
            tile.zCoord,
            tile.xCoord + 1D,
            tile.yCoord + 1.65D,
            tile.zCoord + 1D);
    }

    public void enqueue(INetHandler connection, EnergyMessage message) {
        throw new IllegalStateException("Client energy packet received through the server proxy");
    }
}
