package vazkii.psi.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.network.INetHandler;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.input.Keyboard;

import com.gtnewhorizon.gtnhlib.blockstate.properties.BooleanBlockProperty;
import com.gtnewhorizon.gtnhlib.blockstate.properties.DirectionBlockProperty;
import com.gtnewhorizon.gtnhlib.blockstate.registry.BlockPropertyRegistry;
import com.gtnewhorizon.gtnhlib.client.model.loading.ModelRegistry;

import java.util.Collections;
import java.util.function.Function;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.MissingModsException;
import cpw.mods.fml.common.ModContainer;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import cpw.mods.fml.common.versioning.ArtifactVersion;
import cpw.mods.fml.common.versioning.VersionParser;
import vazkii.psi.client.core.handler.ColorizerTextures;
import vazkii.psi.client.core.handler.HUDHandler;
import vazkii.psi.client.core.handler.KeybindHandler;
import vazkii.psi.client.fx.FXSparkle;
import vazkii.psi.client.gui.GuiProgrammer;
import vazkii.psi.client.gui.GuiCADAssembler;
import vazkii.psi.client.gui.GuiEncyclopaedia;
import vazkii.psi.client.programmer.ProgrammerClientSession;
import vazkii.psi.client.programmer.ProgrammerPieceCatalog;
import vazkii.psi.client.render.WorldRenderHandler;
import vazkii.psi.client.render.tile.ProgrammerRenderBounds;
import vazkii.psi.client.render.tile.RenderTileProgrammer;
import vazkii.psi.client.render.entity.RenderSpellProjectile;
import vazkii.psi.client.render.entity.RenderSpellCircle;
import vazkii.psi.common.CommonProxy;
import vazkii.psi.common.block.base.ModProgrammerBlock;
import vazkii.psi.common.block.base.ModCADAssemblerBlock;
import vazkii.psi.common.block.tile.TileProgrammer;
import vazkii.psi.common.block.tile.ContainerCADAssembler;
import vazkii.psi.common.block.tile.TileCADAssembler;
import vazkii.psi.common.entity.EntitySpellProjectile;
import vazkii.psi.common.entity.EntitySpellCircle;
import vazkii.psi.common.entity.EntitySpellGrenade;
import vazkii.psi.common.entity.EntitySpellCharge;
import vazkii.psi.common.entity.EntitySpellMine;
import vazkii.psi.common.item.ItemFlashRing;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.network.message.EnergyMessage;
import vazkii.psi.common.network.message.MessageAdditiveMotion;
import vazkii.psi.common.network.message.MessageBlink;
import vazkii.psi.common.network.message.MessageParticleTrail;
import vazkii.psi.common.network.message.MessageEidosSync;
import vazkii.psi.common.network.message.MessageLoopcastSync;
import vazkii.psi.common.network.message.MessageSpamlessChat;
import vazkii.psi.common.network.message.MessageSpellError;
import vazkii.psi.common.network.message.MessageVisualEffect;
import vazkii.psi.api.cad.CADComponentLookup;

/** The only boundary that links Minecraft's client singleton. */
public final class ClientProxy extends CommonProxy {

    private final ClientEnergyInbox inbox = new ClientEnergyInbox();
    private final ClientMotionInbox motionInbox = new ClientMotionInbox();
    private final ClientBlinkInbox blinkInbox = new ClientBlinkInbox();
    private final ClientParticleTrailInbox particleTrailInbox = new ClientParticleTrailInbox();
    private final ClientAuxiliaryInbox auxiliaryInbox = new ClientAuxiliaryInbox();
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
    public void openFlashRing(EntityPlayer player, ItemStack stack) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.getNetHandler() == null || player == null
            || mc.thePlayer != player
            || mc.theWorld != player.worldObj
            || !player.worldObj.isRemote
            || stack == null
            || !(stack.getItem() instanceof ItemFlashRing)
            || player.getHeldItem() != stack) return;
        mc.displayGuiScreen(
            new GuiProgrammer(
                ProgrammerClientSession.forFlashRing(mc.getNetHandler().getNetworkManager(), player, stack),
                ProgrammerPieceCatalog.create()));
    }

    @Override
    public void openEncyclopaedia() {
        Minecraft.getMinecraft().displayGuiScreen(new GuiEncyclopaedia());
    }

    @Override
    public Object createCADAssemblerGui(ContainerCADAssembler container, TileCADAssembler tile, EntityPlayer player) {
        return new GuiCADAssembler(container, player.inventory);
    }

    @Override
    public void conjuredParticles(vazkii.psi.common.block.tile.TileConjured tile) {
        vazkii.psi.client.fx.ConjuredParticles.emit(tile);
    }

    @Override
    public void spellProjectileParticle(World world, double x, double y, double z, float size, float r, float g,
        float b, int lifetime, double mx, double my, double mz) {
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new vazkii.psi.client.fx.FXSparkle(world, x, y, z, size, r, g, b, lifetime, mx, my, mz));
    }

    @Override
    public void spawnParticleTrail(World world, double x, double y, double z, double dx, double dy, double dz,
        double length, int time, ItemStack cad) {
        int color = CADComponentLookup.color(cad);
        float r = (color >> 16 & 255) / 255F, g = (color >> 8 & 255) / 255F, b = (color & 255) / 255F;
        double magnitude = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (magnitude == 0) return;
        double stepX = dx / magnitude / 4D, stepY = dy / magnitude / 4D, stepZ = dz / magnitude / 4D;
        int steps = (int) (length * 4D);
        for (int i = 0; i < steps; i++) {
            effectRenderer(world, x + stepX * i, y + stepY * i, z + stepZ * i, r, g, b, time);
        }
    }

    private void effectRenderer(World world, double x, double y, double z, float r, float g, float b, int time) {
        Minecraft.getMinecraft().effectRenderer
            .addEffect(new vazkii.psi.client.fx.FXSparkle(world, x, y, z, 1F, r, g, b, time, 0, 0, 0));
    }

    @Override
    public void spawnCastParticles(World world, EntityPlayer player, ItemStack cad, int particles) {
        EffectRenderer renderer = Minecraft.getMinecraft().effectRenderer;
        int color = CADComponentLookup.color(cad);
        float r = (color >> 16 & 255) / 255F, g = (color >> 8 & 255) / 255F, b = (color & 255) / 255F;
        Vec3 look = player.getLookVec();
        double x = player.posX + look.xCoord * 0.35D;
        double y = player.posY + player.getEyeHeight() - 0.1D + look.yCoord * 0.35D;
        double z = player.posZ + look.zCoord * 0.35D;
        for (int i = 0; i < particles; i++) {
            double mx = look.xCoord * 0.06D + (world.rand.nextDouble() - 0.5D) * 0.16D;
            double my = look.yCoord * 0.06D + world.rand.nextDouble() * 0.12D;
            double mz = look.zCoord * 0.06D + (world.rand.nextDouble() - 0.5D) * 0.16D;
            float size = 1.2F + world.rand.nextFloat() * 0.6F;
            // FXSparkle multiplies this value by three, giving the burst a 15–24 tick lifetime.
            int lifetime = 5 + world.rand.nextInt(4);
            renderer.addEffect(new FXSparkle(world, x, y, z, size, r, g, b, lifetime, mx, my, mz));
        }
    }

    @Override
    public void verifyDependencies() {
        verifyAngelica(id -> Loader.instance()
            .getIndexedModList()
            .get(id));
    }

    static void verifyAngelica(Function<String, ModContainer> modLookup) {
        ArtifactVersion required = VersionParser.parseVersionReference("angelica@[2.2.29,)");
        ModContainer angelica = modLookup.apply("angelica");
        if (angelica == null || angelica.getProcessedVersion() == null
            || !required.containsVersion(angelica.getProcessedVersion())) {
            throw new MissingModsException(Collections.singleton(required));
        }
    }

    @Override
    public synchronized void registerHandlers() {
        if (registered) return;
        MinecraftForge.EVENT_BUS.register(new ColorizerTextures());
        MinecraftForge.EVENT_BUS.register(new HUDHandler());
        MinecraftForge.EVENT_BUS.register(new WorldRenderHandler());
        KeyBinding masterKey = new KeyBinding("psimisc.keybind", Keyboard.KEY_C, "key.categories.psi");
        ClientRegistry.registerKeyBinding(masterKey);
        FMLCommonHandler.instance().bus().register(new KeybindHandler(masterKey));
        ModelRegistry.registerModid("psi");
        BlockPropertyRegistry.registerBlockItemProperty(
            ModProgrammerBlock.BLOCK,
            DirectionBlockProperty.facing(
                7,
                ForgeDirection::ordinal,
                meta -> meta >= 2 && meta <= 5 ? ForgeDirection.getOrientation(meta) : ForgeDirection.SOUTH),
            ForgeDirection.SOUTH);
        BlockPropertyRegistry.registerBlockItemProperty(
            ModCADAssemblerBlock.BLOCK,
            DirectionBlockProperty.facing(
                7,
                ForgeDirection::ordinal,
                meta -> meta >= 2 && meta <= 5 ? ForgeDirection.getOrientation(meta) : ForgeDirection.SOUTH),
            ForgeDirection.SOUTH);
        BlockPropertyRegistry
            .registerBlockItemProperty(ModProgrammerBlock.BLOCK, BooleanBlockProperty.flag("enabled", 8), false);
        ClientRegistry.bindTileEntitySpecialRenderer(TileProgrammer.class, new RenderTileProgrammer(this));
        RenderingRegistry.registerEntityRenderingHandler(EntitySpellProjectile.class, new RenderSpellProjectile());
        RenderingRegistry.registerEntityRenderingHandler(EntitySpellCircle.class, new RenderSpellCircle());
        RenderingRegistry.registerEntityRenderingHandler(EntitySpellGrenade.class, new RenderSpellProjectile());
        RenderingRegistry.registerEntityRenderingHandler(EntitySpellCharge.class, new RenderSpellProjectile());
        RenderingRegistry.registerEntityRenderingHandler(EntitySpellMine.class, new RenderSpellProjectile());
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

    @Override
    public void enqueue(INetHandler connection, MessageParticleTrail message) {
        particleTrailInbox.enqueue(connection, message);
    }

    @Override
    public void enqueue(INetHandler connection, MessageEidosSync message) {
        auxiliaryInbox.enqueue(connection, message);
    }

    @Override
    public void enqueue(INetHandler connection, MessageLoopcastSync message) {
        auxiliaryInbox.enqueue(connection, message);
    }

    @Override
    public void enqueue(INetHandler connection, MessageSpamlessChat message) {
        auxiliaryInbox.enqueue(connection, message);
    }

    @Override
    public void enqueue(INetHandler connection, MessageSpellError message) {
        auxiliaryInbox.enqueue(connection, message);
    }

    @Override
    public void enqueue(INetHandler connection, MessageVisualEffect message) {
        auxiliaryInbox.enqueue(connection, message);
    }

    @SubscribeEvent
    public void connected(FMLNetworkEvent.ClientConnectedToServerEvent event) {
        inbox.connected(event.handler);
        motionInbox.connected(event.handler);
        blinkInbox.connected(event.handler);
        particleTrailInbox.connected(event.handler);
        auxiliaryInbox.connected(event.handler);
    }

    @SubscribeEvent
    public void disconnected(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        inbox.disconnected(event.handler);
        motionInbox.disconnected(event.handler);
        blinkInbox.disconnected(event.handler);
        particleTrailInbox.disconnected(event.handler);
        auxiliaryInbox.disconnected(event.handler);
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (event.phase == TickEvent.Phase.START) {
            inbox.drain(minecraft.getNetHandler(), minecraft.thePlayer);
            motionInbox.drain(minecraft.getNetHandler(), minecraft.thePlayer);
            blinkInbox.drain(minecraft.getNetHandler(), minecraft.thePlayer);
            particleTrailInbox.drain(minecraft.getNetHandler(), minecraft.thePlayer);
            auxiliaryInbox.drain(minecraft.getNetHandler(), minecraft.thePlayer);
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
    public IIcon colorizerIcon(vazkii.psi.common.item.component.ItemCADColorizer item, int pass) {
        return ColorizerTextures.get(item.texture(pass));
    }

    @Override
    public IIcon cadIcon(ItemStack assembly, int pass) {
        return ColorizerTextures.cadIcon(assembly, pass);
    }

    @Override
    public IIcon flashRingIcon(boolean active) {
        return ColorizerTextures.get(active ? "psi:flash_ring_active" : "psi:flash_ring");
    }

    @Override
    public IIcon sensorIcon(int pass) {
        return ColorizerTextures.get(pass == 1 ? "psi:exosuit_sensor_overlay" : "psi:exosuit_sensor");
    }

    @Override
    public IIcon spellBulletActiveIcon(String baseTexture) {
        return ColorizerTextures.get(baseTexture + "_active");
    }

    @Override
    public IIcon exosuitHelmetIcon(boolean sensor) {
        return ColorizerTextures.get(sensor ? "psi:psimetal_exosuit_helmet_sensor" : "psi:psimetal_exosuit_helmet");
    }

    @Override
    public boolean isShiftKeyDown() {
        return GuiScreen.isShiftKeyDown();
    }

    public float programmerRenderTime() {
        return total;
    }
}
