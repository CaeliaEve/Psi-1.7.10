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
import vazkii.psi.common.player.PlayerPsiState;
import vazkii.psi.common.player.PsiPlayerProperties;
import vazkii.psi.common.spell.PieceDocument;
import vazkii.psi.common.spell.SpellDocument;
import vazkii.psi.common.spell.SpellDocumentCodec;
import vazkii.psi.common.spell.CompiledSpell;
import vazkii.psi.common.spell.DelayedSpellHandler;
import vazkii.psi.common.spell.SpellCompiler;
import vazkii.psi.common.spell.SpellContext;
import vazkii.psi.common.spell.base.BasicSpellPieces;
import vazkii.psi.fixture.runtime.EnergyServerFixture;
import vazkii.psi.fixture.runtime.ForgeFixtureRuntime;

class LegacyErrorCatchTest {

    @TempDir
    File directory;

    @Test
    void registeredEndTicksUseOriginalCatchOwnerWithoutRepayment() throws Throwable {
        assertNotNull(
            BasicSpellPieces.registry()
                .resolve("psi:error_catch"));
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
        for (ClassLoader loader = LegacyErrorCatchTest.class.getClassLoader(); loader
            != null; loader = loader.getParent()) {
            if (loader instanceof URLClassLoader) {
                Collections.addAll(urls, ((URLClassLoader) loader).getURLs());
            }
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
            LegacyErrorCatchTest.class.getProtectionDomain()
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
                runtime.loadClass("vazkii.psi.common.legacy.player.LegacyErrorCatchTest$Runtime")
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
            try {
                ForgeFixtureRuntime.run("environment", directory);
                new Psi().preInit(new FMLPreInitializationEvent(new ASMDataTable(), directory));
                paidCatch(directory);
            } finally {
                DelayedSpellHandler.clear();
            }
        }

        private static void paidCatch(File directory) throws Exception {
            EntityPlayerMP player = EnergyServerFixture.player(directory);
            EmbeddedChannel channel = null;
            Events events = null;
            try {
                PsiPlayerProperties data = PsiPlayerProperties.attach(player);
                ItemStack cad = ItemCAD.makeCAD(
                    component("cad_assembly_iron"),
                    component("cad_core_basic"),
                    component("cad_socket_basic"));
                ItemStack bullet = new ItemStack(ModSpellItems.SPELL_BULLET);
                SpellDocument doc = new SpellDocument("paid catch", new UUID(0, 93));
                doc.put(0, 1, piece("trick_debug", "target", 4));
                doc.put(1, 1, piece("selector_caster_energy"));
                doc.put(2, 1, piece("connector", "target", 3));
                doc.put(0, 2, piece("trick_delay", "time", 4));
                doc.put(1, 2, number("1"));
                doc.put(2, 2, piece("connector", "target", 1));
                doc.put(1, 3, number("1"));
                doc.put(2, 3, piece("connector", "target", 1));
                doc.put(0, 4, piece("trick_debug", "target", 4));
                doc.put(1, 4, piece("operator_divide", "number1", 1, "number2", 2));
                doc.put(2, 4, piece("error_catch", "target", 3, "fallback", 1));
                doc.put(3, 4, piece("trick_debug", "target", 4));
                doc.put(4, 4, piece("selector_caster_energy"));
                doc.put(1, 5, number("0"));
                ItemSpellDrive.setSpell(bullet, doc);
                ISocketable.socketable(cad)
                    .setBulletInSocket(1, bullet);
                ISocketable.socketable(cad)
                    .setSelectedSlot(1);
                player.inventory.setInventorySlotContents(0, cad);
                ItemStack selected = ISocketable.socketable(cad)
                    .getSelectedBullet();
                CompiledSpell owner = compile(ItemSpellDrive.getSpell(selected));
                assertEquals(
                    5,
                    owner.metadata()
                        .bandwidth());
                channel = LegacyEnergyNetworkScenarios.transport(player);
                events = new Events(player, cad);
                MinecraftForge.EVENT_BUS.register(events);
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
                            context -> context.setCompiledSpell(owner))
                        .isPresent());
                assertSame(owner, events.context.cspell);
                assertEquals(1, events.pre);
                assertEquals(1, events.post);
                assertEquals(
                    875,
                    data.state()
                        .availablePsi());
                deduction(channel);
                chat(channel, "875.0");
                empty(channel);
                assertTrue(waiting(events.context));
                data.state()
                    .availablePsi(800);
                SpellDocument replacement = new SpellDocument("other owner", new UUID(0, 94));
                replacement.put(0, 0, piece("trick_debug", "target", 4));
                replacement.put(1, 0, number("9"));
                events.context.cspell = compile(replacement);
                FMLCommonHandler.instance()
                    .bus()
                    .post(new TickEvent.ServerTickEvent(TickEvent.Phase.START));
                empty(channel);
                FMLCommonHandler.instance()
                    .bus()
                    .post(new TickEvent.ServerTickEvent(TickEvent.Phase.END));
                chat(channel, "875.0");
                chat(channel, "800.0");
                empty(channel);
                FMLCommonHandler.instance()
                    .bus()
                    .post(new TickEvent.ServerTickEvent(TickEvent.Phase.END));
                events.context.safeExecute();
                empty(channel);
                assertEquals(1, events.pre);
                assertEquals(1, events.post);
                assertEquals(
                    800,
                    data.state()
                        .availablePsi());
                assertFalse(waiting(events.context));
                System.out
                    .println("ERROR_CATCH_PAID payment=1000->875 START=[] END=[saved:875,fresh:800] pre/post=1/1");
            } finally {
                cleanup(player, channel, events);
            }
        }

        private static boolean waiting(SpellContext context) throws Exception {
            Method method = SpellContext.class.getDeclaredMethod("waiting");
            method.setAccessible(true);
            return (Boolean) method.invoke(context);
        }

        private static CompiledSpell compile(SpellDocument document) {
            return new SpellCompiler(BasicSpellPieces.registry())
                .compile(SpellDocumentCodec.read(SpellDocumentCodec.write(document)));
        }

        private static void cleanup(EntityPlayerMP player, EmbeddedChannel channel, Events events) {
            try {
                DelayedSpellHandler.clear();
                player.worldObj.isRemote = false;
                if (events != null) MinecraftForge.EVENT_BUS.unregister(events);
                if (channel != null) {
                    drain(channel);
                    try {
                        channel.finish();
                    } finally {
                        drain(channel);
                    }
                }
            } finally {
                net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
                EnergyServerFixture.cleanup();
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

        private static void empty(EmbeddedChannel channel) {
            Object wire = channel.readOutbound();
            try {
                assertNull(wire, "no second payment, execution output or translated error");
            } finally {
                release(wire);
            }
        }

        private static ItemStack component(String id) {
            return new ItemStack(ModCADComponents.get(id));
        }

        private static void deduction(EmbeddedChannel channel) {
            Object wire = channel.readOutbound();
            try {
                assertInstanceOf(FMLProxyPacket.class, wire, "payment precedes first execution output");
                ByteBuf payload = ((FMLProxyPacket) wire).payload();
                assertEquals(1, payload.readUnsignedByte());
                assertEquals(1000, payload.readInt());
                assertEquals(875, payload.readInt());
                assertEquals(40, payload.readInt());
                assertFalse(payload.readBoolean());
                assertEquals(0, payload.readableBytes());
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

        private static PieceDocument number(String text) {
            NBTTagCompound data = piece("constant_number").data();
            data.setString("constantValue", text);
            return new PieceDocument(data);
        }

        private static PieceDocument piece(String id, Object... parameters) {
            NBTTagCompound data = new NBTTagCompound();
            data.setString("key", id.contains(":") ? id : "psi:" + id);
            NBTTagCompound params = new NBTTagCompound();
            for (int i = 0; i < parameters.length; i += 2)
                params.setInteger("psi.spellparam." + parameters[i], (Integer) parameters[i + 1]);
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
            post++;
            context = event.context;
        }
    }
}
