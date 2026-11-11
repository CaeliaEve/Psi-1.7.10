package vazkii.psi.common;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.INetHandler;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import vazkii.psi.common.block.tile.TileProgrammer;
import vazkii.psi.common.network.message.EnergyMessage;
import vazkii.psi.common.network.message.MessageAdditiveMotion;
import vazkii.psi.common.network.message.MessageBlink;

/** Dedicated-server boundary; only the injected client proxy may accept client packets. */
public class CommonProxy {

    /** Modern living entities use their head yaw for the current view vector. */
    public float entityViewYaw(Entity entity) {
        return entity instanceof EntityLivingBase ? ((EntityLivingBase) entity).rotationYawHead : entity.rotationYaw;
    }

    public float colorizerTime() {
        return 0F;
    }

    public net.minecraft.util.IIcon colorizerIcon(vazkii.psi.common.item.component.ItemCADColorizer item, int pass) {
        return null;
    }

    public void registerHandlers() {}

    public void conjuredParticles(vazkii.psi.common.block.tile.TileConjured tile) {}

    public void recordPredictedBlink(double x, double y, double z) {}

    public void enqueue(INetHandler connection, MessageBlink message) {
        throw new IllegalStateException("Client blink packet received through the server proxy");
    }

    public void recordPredictedMotion(double x, double y, double z) {}

    public void enqueue(INetHandler connection, MessageAdditiveMotion message) {
        throw new IllegalStateException("Client motion packet received through the server proxy");
    }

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
