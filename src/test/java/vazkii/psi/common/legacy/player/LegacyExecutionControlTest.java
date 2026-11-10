package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.launchwrapper.Launch;
import net.minecraft.launchwrapper.LaunchClassLoader;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraftforge.common.MinecraftForge;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.discovery.ASMDataTable;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import vazkii.psi.Psi;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.spell.PreSpellCastEvent;
import vazkii.psi.api.spell.SpellCastEvent;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.ItemSpellDrive;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.item.base.ModSpellItems;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;
import vazkii.psi.common.spell.DelayedSpellHandler;
import vazkii.psi.common.spell.SpellCompiler;
import vazkii.psi.common.spell.SpellContext;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class LegacyExecutionControlTest {

    @TempDir
    File directory;

    @Test
    void registeredEndTicksTerminateStoppedAndSuppressedPaidCasts() throws Throwable {
        // Fail on real missing behavior before entering the child Forge environment.
        for (String id : new String[] { "error_suppressor", "trick_die", "trick_evaluate", "operator_random" }) {
            assertNotNull(
                BasicSpellPieces.registry()
                    .resolve("psi:" + id),
                id);
        }
        run(directory);
    }

    private static void run(File directory) throws Throwable {
        ClassLoader context = Thread.currentThread()
            .getContextClassLoader();
        LaunchClassLoader original = Launch.classLoader;
        File originalHome = Launch.minecraftHome;
        Map<String, Object> blackboard = Launch.blackboard;
        Set<URL> urls = new LinkedHashSet<URL>();
        urls.add(
            new File(System.getProperty("psi.fixture.classes")).toURI()
                .toURL());
        urls.add(
            new File(System.getProperty("psi.fixture.main")).toURI()
                .toURL());
        for (ClassLoader loader = LegacyExecutionControlTest.class.getClassLoader(); loader
            != null; loader = loader.getParent()) {
            if (loader instanceof URLClassLoader) Collections.addAll(urls, ((URLClassLoader) loader).getURLs());
        }
        if (urls.size() == 2) {
            for (String path : System.getProperty("java.class.path")
                .split(java.util.regex.Pattern.quote(File.pathSeparator))) {
                urls.add(
                    new File(path).toURI()
                        .toURL());
            }
        }
        urls.add(
            LegacyExecutionControlTest.class.getProtectionDomain()
                .getCodeSource()
                .getLocation());
        for (Class<?> type : new Class<?>[] { PlayerPsiState.class, net.minecraft.entity.player.EntityPlayer.class,
            net.minecraftforge.common.IExtendedEntityProperties.class, LaunchClassLoader.class }) {
            URL source = type.getProtectionDomain()
                .getCodeSource()
                .getLocation();
            if (!urls.contains(source)) throw new IllegalStateException("Missing runtime code source: " + source);
        }
        try (LaunchClassLoader runtime = new LaunchClassLoader(urls.toArray(new URL[0]))) {
            runtime.addClassLoaderExclusion("org.junit.");
            runtime.addClassLoaderExclusion("org.opentest4j.");
            Launch.classLoader = runtime;
            Launch.blackboard = new java.util.HashMap<String, Object>();
            Thread.currentThread()
                .setContextClassLoader(runtime);
            runtime.registerTransformer("cpw.mods.fml.common.asm.transformers.EventSubscriptionTransformer");
            try {
                runtime.loadClass("vazkii.psi.common.legacy.player.LegacyExecutionControlTest$Runtime")
                    .getMethod("run", File.class)
                    .invoke(null, directory);
            } catch (InvocationTargetException exception) {
                throw exception.getCause();
            }
        } finally {
            Launch.classLoader = original;
            Launch.minecraftHome = originalHome;
            Launch.blackboard = blackboard;
            Thread.currentThread()
                .setContextClassLoader(context);
        }
    }

    public static final class Runtime {

        public static void run(File directory) throws Exception {
            LegacyForgeFixtureRuntime.run("environment", directory);
            new Psi().preInit(new FMLPreInitializationEvent(new ASMDataTable(), directory));
            try {
                stoppedPaidCast(directory);
                suppressedPaidCasts(directory);
            } finally {
                DelayedSpellHandler.clear();
            }
        }

        private static void stoppedPaidCast(File directory) throws Exception {
            EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
            EmbeddedChannel channel = null;
            Events events = null;
            try {
                PsiPlayerProperties data = PsiPlayerProperties.attach(player);
                ItemStack cad = cad(player);
                channel = LegacyEnergyNetworkScenarios.transport(player);
                events = new Events(player, cad);
                MinecraftForge.EVENT_BUS.register(events);
                SpellDocument graph = document();
                graph.put(0, 0, piece("trick_delay", "time", 4));
                graph.put(1, 0, number("1"));
                graph.put(0, 1, piece("trick_debug", "target", 4));
                graph.put(1, 1, number("7"));
                graph.put(0, 2, piece("trick_die", "target", 4));
                graph.put(1, 2, number(".5"));
                graph.put(0, 3, piece("trick_debug", "target", 4));
                graph.put(1, 3, number("9"));
                cast(player, data, cad, graph);
                assertEquals(
                    875,
                    data.state()
                        .availablePsi());
                assertEquals(1, events.pre);
                assertEquals(1, events.post);
                deduction(channel);
                noOutput(channel, "initial Delay permits payment only");
                assertTrue(waiting(events.context));
                tick(TickEvent.Phase.START);
                noOutput(channel, "START must not advance delay");
                tick(TickEvent.Phase.END);
                chat(channel, "7.0");
                noOutput(channel, "Die must discard debug9 after the resumed marker");
                assertFalse(waiting(events.context));
                tick(TickEvent.Phase.END);
                events.context.safeExecute();
                tick(TickEvent.Phase.END);
                noOutput(channel, "terminal stop must not restart or pay again");
                assertEquals(
                    875,
                    data.state()
                        .availablePsi());
                assertEquals(1, events.pre);
                assertEquals(1, events.post);
                System.out.println(
                    "CONTROL_DIE payment=1000->875 pre/post=1/1 initial=[] START=[] END=[7.0] laterEND/safeExecute=[]");
            } finally {
                cleanup(player, channel, events);
            }
        }

        private static void suppressedPaidCasts(File directory) throws Exception {
            EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
            EmbeddedChannel channel = null;
            Events events = null;
            try {
                PsiPlayerProperties data = PsiPlayerProperties.attach(player);
                ItemStack cad = cad(player);
                channel = LegacyEnergyNetworkScenarios.transport(player);
                events = new Events(player, cad);
                MinecraftForge.EVENT_BUS.register(events);
                SpellDocument graph = document();
                graph.put(0, 0, piece("trick_delay", "time", 4));
                graph.put(1, 0, number("1"));
                graph.put(0, 1, piece("trick_debug", "target", 4));
                graph.put(1, 1, piece("operator_divide", "number1", 4, "number2", 2));
                graph.put(2, 1, number("1"));
                graph.put(1, 2, number("0"));
                graph.put(0, 3, piece("trick_debug", "target", 4));
                graph.put(1, 3, number("9"));
                for (int i = 0; i < 2; i++) {
                    if (i == 1) graph.put(2, 0, piece("error_suppressor"));
                    cast(player, data, cad, graph);
                    assertEquals(
                        875,
                        data.state()
                            .availablePsi());
                    assertEquals(i + 1, events.pre);
                    assertEquals(i + 1, events.post);
                    assertEquals(i == 1, events.context.cspell.metadata().errorsSuppressed);
                    deduction(channel);
                    noOutput(channel, "failure must remain delayed after payment");
                    assertTrue(waiting(events.context));
                    tick(TickEvent.Phase.END);
                    if (i == 0) translated(channel, "psi.spellerror.dividebyzero");
                    noOutput(channel, "neither failure may continue to debug9");
                    assertFalse(waiting(events.context));
                    tick(TickEvent.Phase.END);
                    events.context.safeExecute();
                    tick(TickEvent.Phase.END);
                    noOutput(channel, "failure is terminal even when its chat is suppressed");
                    assertEquals(
                        875,
                        data.state()
                            .availablePsi());
                    assertEquals(i + 1, events.pre);
                    assertEquals(i + 1, events.post);
                    System.out.println(
                        "CONTROL_SUPPRESS suppressed=" + (i == 1)
                            + " payment=1000->875 pre/post="
                            + events.pre
                            + "/"
                            + events.post
                            + " END="
                            + (i == 0 ? "[psi.spellerror.dividebyzero]" : "[]")
                            + " laterEND/safeExecute=[]");
                }
            } finally {
                cleanup(player, channel, events);
            }
        }

        private static ItemStack cad(EntityPlayerMP player) {
            ItemStack cad = ItemCAD.makeCAD(
                new ItemStack(ModCADComponents.get("cad_assembly_iron")),
                new ItemStack(ModCADComponents.get("cad_core_basic")),
                new ItemStack(ModCADComponents.get("cad_socket_basic")));
            player.inventory.setInventorySlotContents(0, cad);
            return cad;
        }

        private static void cast(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad, SpellDocument graph) {
            ItemStack bullet = new ItemStack(ModSpellItems.SPELL_BULLET);
            ItemSpellDrive.setSpell(bullet, graph);
            ISocketable.socketable(cad)
                .setBulletInSocket(1, bullet);
            ISocketable.socketable(cad)
                .setSelectedSlot(1);
            ItemStack selected = ISocketable.socketable(cad)
                .getSelectedBullet();
            data.state()
                .availablePsi(1000);
            assertTrue(
                ItemCAD
                    .cast(
                        player.worldObj,
                        player,
                        data,
                        selected,
                        cad,
                        1,
                        0,
                        0F,
                        context -> context.setCompiledSpell(
                            new SpellCompiler(BasicSpellPieces.registry()).compile(
                                SpellDocumentCodec.read(SpellDocumentCodec.write(ItemSpellDrive.getSpell(selected))))))
                    .isPresent());
        }

        private static boolean waiting(SpellContext context) throws Exception {
            Method method = SpellContext.class.getDeclaredMethod("waiting");
            method.setAccessible(true);
            return (Boolean) method.invoke(context);
        }

        private static void tick(TickEvent.Phase phase) {
            FMLCommonHandler.instance()
                .bus()
                .post(new TickEvent.ServerTickEvent(phase));
        }

        private static void cleanup(EntityPlayerMP player, EmbeddedChannel channel, Events events) {
            try {
                DelayedSpellHandler.clear();
                player.worldObj.isRemote = false;
                if (events != null) MinecraftForge.EVENT_BUS.unregister(events);
                if (channel != null) {
                    drain(channel);
                    channel.finish();
                    drain(channel);
                }
            } finally {
                net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
                LegacyEnergyServerFixture.cleanup();
            }
        }

        private static void drain(EmbeddedChannel channel) {
            Object value;
            while ((value = channel.readOutbound()) != null) release(value);
            while ((value = channel.readInbound()) != null) release(value);
        }

        private static void release(Object value) {
            if (value instanceof FMLProxyPacket) ((FMLProxyPacket) value).payload()
                .release();
            else if (value instanceof ByteBuf) ((ByteBuf) value).release();
        }

        private static void deduction(EmbeddedChannel channel) {
            Object wire = channel.readOutbound();
            assertInstanceOf(FMLProxyPacket.class, wire, "payment precedes execution output");
            FMLProxyPacket packet = (FMLProxyPacket) wire;
            try {
                assertEquals(
                    1,
                    packet.payload()
                        .readUnsignedByte());
                assertEquals(
                    1000,
                    packet.payload()
                        .readInt());
                assertEquals(
                    875,
                    packet.payload()
                        .readInt());
                assertEquals(
                    40,
                    packet.payload()
                        .readInt());
                assertFalse(
                    packet.payload()
                        .readBoolean());
                assertEquals(
                    0,
                    packet.payload()
                        .readableBytes());
            } finally {
                packet.payload()
                    .release();
            }
        }

        private static void noOutput(EmbeddedChannel channel, String message) {
            Object wire = channel.readOutbound();
            try {
                assertNull(wire, message);
            } finally {
                release(wire);
            }
        }

        private static void chat(EmbeddedChannel channel, String text) {
            Object wire = channel.readOutbound();
            try {
                assertInstanceOf(S02PacketChat.class, wire);
                assertEquals(
                    text,
                    ((S02PacketChat) wire).func_148915_c()
                        .getUnformattedText());
            } finally {
                release(wire);
            }
        }

        private static void translated(EmbeddedChannel channel, String key) {
            Object wire = channel.readOutbound();
            try {
                assertInstanceOf(S02PacketChat.class, wire);
                assertInstanceOf(ChatComponentTranslation.class, ((S02PacketChat) wire).func_148915_c());
                assertEquals(key, ((ChatComponentTranslation) ((S02PacketChat) wire).func_148915_c()).getKey());
            } finally {
                release(wire);
            }
        }

        private static SpellDocument document() {
            return new SpellDocument("execution control", new UUID(0, 93));
        }

        private static PieceDocument number(String value) {
            assertTrue(value.length() <= 5);
            NBTTagCompound data = piece("constant_number").data();
            data.setString("constantValue", value);
            return new PieceDocument(data);
        }

        private static PieceDocument piece(String id, Object... parameters) {
            NBTTagCompound data = new NBTTagCompound();
            data.setString("key", "psi:" + id);
            NBTTagCompound params = new NBTTagCompound();
            for (int i = 0; i < parameters.length; i += 2) {
                params.setInteger("psi.spellparam." + parameters[i], (Integer) parameters[i + 1]);
            }
            data.setTag("params", params);
            return new PieceDocument(data);
        }
    }

    public static final class Events {

        final EntityPlayerMP player;
        final ItemStack cad;
        int pre, post;
        SpellContext context;

        Events(EntityPlayerMP player, ItemStack cad) {
            this.player = player;
            this.cad = cad;
        }

        @SubscribeEvent
        public void before(PreSpellCastEvent event) {
            assertSame(player, event.getPlayer());
            assertSame(cad, event.getCad());
            pre++;
            event.setCost(125);
            event.setCooldown(40);
            event.setSound(0);
        }

        @SubscribeEvent
        public void after(SpellCastEvent event) {
            assertSame(player, event.player);
            assertSame(cad, event.cad);
            post++;
            context = event.context;
        }
    }
}
