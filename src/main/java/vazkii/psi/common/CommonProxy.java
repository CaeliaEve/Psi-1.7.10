package vazkii.psi.common;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.network.INetHandler;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import vazkii.psi.common.block.tile.TileProgrammer;
import vazkii.psi.common.block.tile.ContainerCADAssembler;
import vazkii.psi.common.block.tile.TileCADAssembler;
import vazkii.psi.common.network.message.EnergyMessage;
import vazkii.psi.common.network.message.MessageAdditiveMotion;
import vazkii.psi.common.network.message.MessageBlink;
import vazkii.psi.common.network.message.MessageParticleTrail;
import vazkii.psi.common.network.message.MessageEidosSync;
import vazkii.psi.common.network.message.MessageLoopcastSync;
import vazkii.psi.common.network.message.MessageSpamlessChat;
import vazkii.psi.common.network.message.MessageSpellError;
import vazkii.psi.common.network.message.MessageVisualEffect;

/** Dedicated-server boundary; only the injected client proxy may accept client packets. */
public class CommonProxy {

    /** Modern living entities use their head yaw for the current view vector. */
    public float entityViewYaw(Entity entity) {
        return entity instanceof EntityLivingBase ? ((EntityLivingBase) entity).rotationYawHead : entity.rotationYaw;
    }

    public float colorizerTime() {
        return 0F;
    }

    public IIcon colorizerIcon(vazkii.psi.common.item.component.ItemCADColorizer item, int pass) {
        return null;
    }

    public IIcon cadIcon(ItemStack assembly, int pass) {
        return null;
    }

    public IIcon flashRingIcon(boolean active) {
        return null;
    }

    public IIcon sensorIcon(int pass) {
        return null;
    }

    public IIcon spellBulletActiveIcon(String baseTexture) {
        return null;
    }

    public IIcon exosuitHelmetIcon(boolean sensor) {
        return null;
    }

    public boolean isShiftKeyDown() {
        return false;
    }

    /** Dedicated servers only require common dependencies verified through @Mod. */
    public void verifyDependencies() {}

    public void registerHandlers() {}

    public void conjuredParticles(vazkii.psi.common.block.tile.TileConjured tile) {}

    public void spellProjectileParticle(World world, double x, double y, double z, float size, float r, float g,
        float b, int lifetime, double mx, double my, double mz) {}

    public void spawnParticleTrail(World world, double x, double y, double z, double dx, double dy, double dz,
        double length, int time, ItemStack cad) {}

    public void spawnCastParticles(World world, EntityPlayer player, ItemStack cad, int particles) {}

    public void recordPredictedBlink(double x, double y, double z) {}

    public void enqueue(INetHandler connection, MessageBlink message) {
        throw new IllegalStateException("Client blink packet received through the server proxy");
    }

    public void enqueue(INetHandler connection, MessageParticleTrail message) {
        throw new IllegalStateException("Client particle trail packet received through the server proxy");
    }

    public void enqueue(INetHandler connection, MessageEidosSync message) {
        throw new IllegalStateException("Client Eidos packet received through the server proxy");
    }

    public void enqueue(INetHandler connection, MessageLoopcastSync message) {
        throw new IllegalStateException("Client loopcast packet received through the server proxy");
    }

    public void enqueue(INetHandler connection, MessageSpamlessChat message) {
        throw new IllegalStateException("Client chat packet received through the server proxy");
    }

    public void enqueue(INetHandler connection, MessageSpellError message) {
        throw new IllegalStateException("Client spell error packet received through the server proxy");
    }

    public void enqueue(INetHandler connection, MessageVisualEffect message) {
        throw new IllegalStateException("Client visual effect packet received through the server proxy");
    }

    public void recordPredictedMotion(double x, double y, double z) {}

    public void enqueue(INetHandler connection, MessageAdditiveMotion message) {
        throw new IllegalStateException("Client motion packet received through the server proxy");
    }

    public void openProgrammer(World world, EntityPlayer player, TileProgrammer tile) {}

    public void openFlashRing(EntityPlayer player, ItemStack stack) {}

    /** Opens the client-side native replacement for Patchouli's guide book. */
    public void openEncyclopaedia() {}

    public Object createCADAssemblerGui(ContainerCADAssembler container, TileCADAssembler tile, EntityPlayer player) {
        return null;
    }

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
