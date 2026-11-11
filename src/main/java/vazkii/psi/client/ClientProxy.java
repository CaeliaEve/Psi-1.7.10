package vazkii.psi.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.INetHandler;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.blockstate.properties.BooleanBlockProperty;
import com.gtnewhorizon.gtnhlib.blockstate.properties.DirectionBlockProperty;
import com.gtnewhorizon.gtnhlib.blockstate.registry.BlockPropertyRegistry;
import com.gtnewhorizon.gtnhlib.client.model.loading.ModelRegistry;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import vazkii.psi.client.gui.GuiProgrammer;
import vazkii.psi.client.programmer.ProgrammerClientSession;
import vazkii.psi.client.programmer.ProgrammerPieceCatalog;
import vazkii.psi.client.render.tile.ProgrammerRenderBounds;
import vazkii.psi.client.render.tile.RenderTileProgrammer;
import vazkii.psi.common.CommonProxy;
import vazkii.psi.common.block.base.ModProgrammerBlock;
import vazkii.psi.common.block.tile.TileProgrammer;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.network.message.EnergyMessage;
import vazkii.psi.common.network.message.MessageAdditiveMotion;
import vazkii.psi.common.network.message.MessageBlink;

/** The only boundary that links Minecraft's client singleton. */
public final class ClientProxy extends CommonProxy {

    private final ClientEnergyInbox inbox = new ClientEnergyInbox();
    private final ClientMotionInbox motionInbox = new ClientMotionInbox();
    private final ClientBlinkInbox blinkInbox = new ClientBlinkInbox();
    private boolean registered;
    private int ticksInGame;
    private float partialTicks;
    private float total;

    @Override
    public float entityViewYaw(Entity entity) {
        if (entity instanceof EntityPlayerSP && entity.ridingEntity == null) return entity.rotationYaw;
        return super.entityViewYaw(entity);
    }

    @Override
    public AxisAlignedBB programmerRenderBounds(TileProgrammer tile) {
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        SpellDocument document = tile.getSpellForDrive();
        if (font == null || document == null) return super.programmerRenderBounds(tile);
        String label = I18n.format("psimisc.name");
        String name = document.name();
        double labelExtent = Math.max(0, font.getStringWidth(label)) + (double) label.length() + 2D;
        double nameExtent = Math.max(0, font.getStringWidth(name)) + (double) name.length() + 2D;
        return ProgrammerRenderBounds
            .at(tile.xCoord, tile.yCoord, tile.zCoord, labelExtent, nameExtent, font.FONT_HEIGHT);
    }

    @Override
    public void openProgrammer(World world, EntityPlayer player, TileProgrammer tile) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.getNetHandler() == null || world == null
            || !world.isRemote
            || mc.theWorld != world
            || mc.thePlayer != player
            || tile == null
            || tile.getWorldObj() != world
            || tile.isInvalid()
            || !world.blockExists(tile.xCoord, tile.yCoord, tile.zCoord)
            || world.getTileEntity(tile.xCoord, tile.yCoord, tile.zCoord) != tile
            || !tile.canPlayerInteract(player)) return;
        mc.displayGuiScreen(
            new GuiProgrammer(
                new ProgrammerClientSession(
                    mc.getNetHandler()
                        .getNetworkManager(),
                    world,
                    player,
                    tile),
                ProgrammerPieceCatalog.create(),
                tile.xCoord,
                tile.yCoord,
                tile.zCoord));
    }

    @Override
    public void conjuredParticles(vazkii.psi.common.block.tile.TileConjured tile) {
        vazkii.psi.client.fx.ConjuredParticles.emit(tile);
    }

    @Override
    public synchronized void registerHandlers() {
        if (registered) return;
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(new vazkii.psi.client.core.handler.ColorizerTextures());
        ModelRegistry.registerModid("psi");
        BlockPropertyRegistry.registerBlockItemProperty(
            ModProgrammerBlock.BLOCK,
            DirectionBlockProperty.facing(
                7,
                ForgeDirection::ordinal,
                meta -> meta >= 2 && meta <= 5 ? ForgeDirection.getOrientation(meta) : ForgeDirection.SOUTH),
            ForgeDirection.SOUTH);
        BlockPropertyRegistry
            .registerBlockItemProperty(ModProgrammerBlock.BLOCK, BooleanBlockProperty.flag("enabled", 8), false);
        ClientRegistry.bindTileEntitySpecialRenderer(TileProgrammer.class, new RenderTileProgrammer(this));
        FMLCommonHandler.instance()
            .bus()
            .register(this);
        registered = true;
    }

    @Override
    public void enqueue(INetHandler connection, EnergyMessage message) {
        inbox.enqueue(connection, message);
    }

    @Override
    public void recordPredictedMotion(double x, double y, double z) {
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        motionInbox.record(player == null ? 0 : player.ticksExisted, x, y, z);
    }

    @Override
    public void enqueue(INetHandler connection, MessageAdditiveMotion message) {
        motionInbox.enqueue(connection, message);
    }

    @Override
    public void recordPredictedBlink(double x, double y, double z) {
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        blinkInbox.record(player == null ? 0 : player.ticksExisted, x, y, z);
    }

    @Override
    public void enqueue(INetHandler connection, MessageBlink message) {
        blinkInbox.enqueue(connection, message);
    }

    @SubscribeEvent
    public void connected(FMLNetworkEvent.ClientConnectedToServerEvent event) {
        inbox.connected(event.handler);
        motionInbox.connected(event.handler);
        blinkInbox.connected(event.handler);
    }

    @SubscribeEvent
    public void disconnected(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        inbox.disconnected(event.handler);
        motionInbox.disconnected(event.handler);
        blinkInbox.disconnected(event.handler);
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (event.phase == TickEvent.Phase.START) {
            inbox.drain(minecraft.getNetHandler(), minecraft.thePlayer);
            motionInbox.drain(minecraft.getNetHandler(), minecraft.thePlayer);
            blinkInbox.drain(minecraft.getNetHandler(), minecraft.thePlayer);
        } else {
            if (!minecraft.isGamePaused()) {
                ++ticksInGame;
                partialTicks = 0F;
            }
            total = (float) ticksInGame + partialTicks;
        }
    }

    @SubscribeEvent
    public void renderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        partialTicks = event.renderTickTime;
        total = (float) ticksInGame + partialTicks;
    }

    @Override
    public float colorizerTime() {
        return total;
    }

    @Override
    public net.minecraft.util.IIcon colorizerIcon(vazkii.psi.common.item.component.ItemCADColorizer item, int pass) {
        return vazkii.psi.client.core.handler.ColorizerTextures.get(item.texture(pass));
    }

    public float programmerRenderTime() {
        return total;
    }
}
