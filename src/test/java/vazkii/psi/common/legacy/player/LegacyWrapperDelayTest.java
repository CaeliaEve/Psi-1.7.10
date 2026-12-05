package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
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
import cpw.mods.fml.common.event.FMLServerStoppedEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import vazkii.psi.Psi;
import vazkii.psi.api.cad.CADStatEvent;
import vazkii.psi.api.cad.EnumCADStat;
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
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellCastContext;
import vazkii.psi.common.spell.SpellCompilationException;
import vazkii.psi.common.spell.SpellCompiler;
import vazkii.psi.common.spell.SpellContext;
import vazkii.psi.common.spell.SpellExecutionContext;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.base.BasicSpellPieces;
import vazkii.psi.fixture.runtime.EnergyServerFixture;
import vazkii.psi.fixture.runtime.FeedbackPackets;
import vazkii.psi.fixture.runtime.ForgeFixtureRuntime;

class LegacyWrapperDelayTest {

    @TempDir
    File directory;

    @Test
    void registeredEndTicksResumePaidCastExactlyOnce() throws Throwable {
        // Missing registration is the primary RED, before any Forge environment is entered.
        assertNotNull(
            BasicSpellPieces.registry()
                .resolve("psi:trick_delay"));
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
        for (ClassLoader loader = LegacyWrapperDelayTest.class.getClassLoader(); loader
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
            LegacyWrapperDelayTest.class.getProtectionDomain()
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
                runtime.loadClass("vazkii.psi.common.legacy.player.LegacyWrapperDelayTest$Runtime")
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
            ForgeFixtureRuntime.run("environment", directory);
            new Psi().preInit(new FMLPreInitializationEvent(new ASMDataTable(), directory));
            DelayedSpellHandler.register(); // An accidental second subscription would shorten every wait below.
            try {
                paidCast(directory);
                runtimeBound(directory);
                discardedWork(directory);
            } finally {
                DelayedSpellHandler.clear();
            }
        }

        private static void paidCast(File directory) throws Exception {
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
                ItemSpellDrive.setSpell(bullet, paidDocument());
                ISocketable.socketable(cad)
                    .setBulletInSocket(1, bullet);
                ISocketable.socketable(cad)
                    .setSelectedSlot(1);
                player.inventory.setInventorySlotContents(0, cad);
                ItemStack selected = ISocketable.socketable(cad)
                    .getSelectedBullet();
                CompiledSpell shared = compile(ItemSpellDrive.getSpell(selected));
                assertEquals(
                    2,
                    shared.metadata()
                        .potency());
                assertEquals(
                    5,
                    shared.metadata()
                        .bandwidth());
                channel = LegacyEnergyNetworkScenarios.transport(player);
                events = new Events(player, cad);
                MinecraftForge.EVENT_BUS.register(events);
                SpellContext previous = null;
                int[] starting = { 1000, 700 };
                int[] changed = { 800, 500 };
                for (int i = 0; i < starting.length; i++) {
                    data.state()
                        .availablePsi(starting[i]);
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
                                context -> context.setCompiledSpell(shared))
                            .isPresent());
                    assertSame(shared, events.context.cspell);
                    assertNotSame(previous, events.context, "each paid cast needs its own session");
                    previous = events.context;
                    assertEquals(i + 1, events.pre);
                    assertEquals(i + 1, events.post);
                    assertEquals(
                        starting[i] - 125,
                        data.state()
                            .availablePsi());
                    deduction(channel, starting[i], starting[i] - 125);
                    chat(channel, (starting[i] - 125) + ".0");
                    assertNull(channel.readOutbound());
                    data.state()
                        .availablePsi(changed[i]);
                    events.context.safeExecute();
                    events.context.safeExecute();
                    tick(TickEvent.Phase.START);
                    assertNull(channel.readOutbound(), "START and duplicate safeExecute must not advance delay");
                    tick(TickEvent.Phase.END);
                    assertNull(channel.readOutbound(), "Delay2 must retain its second tick");
                    tick(TickEvent.Phase.END);
                    chat(channel, (starting[i] - 125) + ".0");
                    chat(channel, changed[i] + ".0");
                    assertNull(channel.readOutbound(), "resume must not emit another payment packet");
                    assertEquals(
                        changed[i],
                        data.state()
                            .availablePsi());
                    assertEquals(i + 1, events.pre);
                    assertEquals(i + 1, events.post);
                    events.context.safeExecute();
                    tick(TickEvent.Phase.END);
                    assertNull(channel.readOutbound(), "terminal sessions must never restart");
                    System.out.println(
                        "DELAY_PAID cast=" + (i + 1)
                            + " payment="
                            + starting[i]
                            + "->"
                            + (starting[i] - 125)
                            + " START=[] END1=[] END2=[saved:"
                            + (starting[i] - 125)
                            + ",fresh:"
                            + changed[i]
                            + "] pre/post="
                            + events.pre
                            + "/"
                            + events.post);
                }
                events.weak = true;
                assertFalse(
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
                            context -> context.setCompiledSpell(shared))
                        .isPresent());
                translated(channel, "psimisc.weak_cad");
                assertEquals(2, events.pre);
                assertEquals(2, events.post);
                assertEquals(
                    500,
                    data.state()
                        .availablePsi());
                tick(TickEvent.Phase.END);
                assertNull(channel.readOutbound());
            } finally {
                cleanup(player, channel, events);
            }
        }

        private static void runtimeBound(File directory) throws Exception {
            EntityPlayerMP player = EnergyServerFixture.player(directory);
            EmbeddedChannel channel = null;
            try {
                PsiPlayerProperties.attach(player);
                channel = LegacyEnergyNetworkScenarios.transport(player);
                PieceBehavior delay = BasicSpellPieces.registry()
                    .resolve("psi:trick_delay");
                assertEquals(PieceBehavior.Kind.TRICK, delay.kind());
                assertEquals(Void.class, delay.evaluationType());
                assertEquals(
                    1,
                    delay.parameters()
                        .size());
                SpellParameter time = delay.parameters()
                    .get(0);
                assertEquals("psi.spellparam.time", time.name());
                assertEquals(Number.class, time.requiredType());
                assertTrue(time.requiresConstant());
                assertFalse(time.canDisable());
                SpellMetadata legacy = new SpellMetadata();
                delay.addToMetadata(piece("trick_delay", "time", 4), legacy);
                assertEquals(1, legacy.complexity());
                assertEquals(0, legacy.potency());
                for (String target : new String[] { "2.9", ".9" }) {
                    CompiledSpell compiled = compile(wrapperDelay(target));
                    assertEquals(
                        5,
                        compiled.metadata()
                            .potency());
                    assertEquals(
                        2,
                        compiled.metadata()
                            .complexity());
                    assertEquals(
                        0,
                        compiled.metadata()
                            .projection());
                    SpellContext context = new SpellContext().setPlayer(player)
                        .setCompiledSpell(compiled);
                    context.safeExecute();
                    if (target.equals("2.9")) {
                        assertTrue(waiting(context));
                        context.safeExecute();
                        assertNull(channel.readOutbound());
                        tick(TickEvent.Phase.END);
                        assertTrue(waiting(context));
                        assertNull(channel.readOutbound());
                        tick(TickEvent.Phase.END);
                    }
                    chat(channel, "9.0");
                    assertFalse(waiting(context));
                    tick(TickEvent.Phase.END);
                    assertNull(channel.readOutbound());
                }
                CompiledSpell shared = compile(wrapperDelay("2.9"));
                List<String> firstOutput = new ArrayList<String>();
                List<String> secondOutput = new ArrayList<String>();
                SpellExecutionContext first = shared.execute(firstOutput::add);
                SpellExecutionContext second = shared.execute(SpellCastContext.EMPTY, secondOutput::add);
                assertNotSame(first, second);
                assertEquals(2.9D, first.result(1, 1));
                assertEquals(2.9D, second.result(1, 1));
                assertTrue(firstOutput.isEmpty());
                assertTrue(secondOutput.isEmpty());
                assertFalse(first.stopped());
                assertFalse(second.stopped());
                for (PieceDocument constant : new PieceDocument[] { number("0"), number("-1"), number("1.5"),
                    piece("constant_pi"), number("NaN"), number("1e309"),
                    piece("operator_sum", "number1", 1, "number2", 4), null }) {
                    SpellDocument invalid = delayed("1", "9");
                    invalid.put(1, 1, constant);
                    invalidDelay(invalid);
                }
                SpellDocument off = delayed("1", "9");
                off.put(0, 1, piece("trick_delay"));
                invalidDelay(off);
                SpellDocument consecutive = delayed("1", "9");
                consecutive.put(0, 2, piece("trick_delay", "time", 4));
                consecutive.put(1, 2, number("1"));
                SpellContext twice = new SpellContext().setPlayer(player)
                    .setCompiledSpell(compile(consecutive));
                twice.safeExecute();
                assertTrue(waiting(twice));
                tick(TickEvent.Phase.END);
                assertTrue(waiting(twice), "the second Delay must start counting on the next tick");
                assertNull(channel.readOutbound());
                tick(TickEvent.Phase.END);
                chat(channel, "9.0");
                assertFalse(waiting(twice));
                SpellDocument tail = delayed("1", "9");
                tail.put(0, 3, null);
                tail.put(1, 3, null);
                SpellContext trailing = new SpellContext().setPlayer(player)
                    .setCompiledSpell(compile(tail));
                trailing.safeExecute();
                assertTrue(waiting(trailing), "a trailing Delay still owns its pending tick");
                tick(TickEvent.Phase.START);
                assertTrue(waiting(trailing));
                tick(TickEvent.Phase.END);
                assertFalse(waiting(trailing));
                trailing.safeExecute();
                assertNull(channel.readOutbound());
                System.out.println(
                    "DELAY_BOUND wrapper(2.9,5): potency5/complexity2 waits2; wrapper(.9,5): immediate; invalid-time rows9; two Delay1 require2END; tail waits1END");
            } finally {
                cleanup(player, channel, null);
            }
        }

        private static void discardedWork(File directory) throws Exception {
            EntityPlayerMP player = EnergyServerFixture.player(directory);
            EmbeddedChannel channel = null;
            try {
                PsiPlayerProperties.attach(player);
                channel = LegacyEnergyNetworkScenarios.transport(player);
                PieceRegistry registry = BasicSpellPieces.registry();
                registry.register("test:stop_delay", new StopDelay());
                SpellDocument stopped = delayed("1", "9");
                stopped.put(0, 1, piece("test:stop_delay"));
                stopped.put(1, 1, null);
                SpellContext stop = new SpellContext().setPlayer(player)
                    .setCompiledSpell(new SpellCompiler(registry).compile(stopped));
                stop.safeExecute();
                assertFalse(waiting(stop));
                stop.safeExecute();
                tick(TickEvent.Phase.END);
                assertNull(channel.readOutbound(), "stop must win over the same action's delay request");

                CompiledSpell errorGraph = compile(delayed("1", "NaN"));
                CompiledSpell replacement = compile(delayed("1", "9"));
                replacement.metadata().errorsSuppressed = true;
                SpellContext error = new SpellContext().setPlayer(player)
                    .setCompiledSpell(errorGraph);
                error.safeExecute();
                error.cspell = replacement;
                tick(TickEvent.Phase.END);
                FeedbackPackets.spellError(channel, "psi.spellerror.nan", 1, 4);
                error.safeExecute();
                tick(TickEvent.Phase.END);
                assertNull(channel.readOutbound(), "failed sessions terminate and retain their original error policy");

                CompiledSpell silentGraph = compile(delayed("1", "NaN"));
                silentGraph.metadata().errorsSuppressed = true;
                SpellContext silent = new SpellContext().setPlayer(player)
                    .setCompiledSpell(silentGraph);
                silent.safeExecute();
                silent.cspell = errorGraph;
                tick(TickEvent.Phase.END);
                silent.safeExecute();
                tick(TickEvent.Phase.END);
                assertNull(channel.readOutbound(), "original owner suppression survives public cspell reassignment");

                SpellContext setter = new SpellContext().setPlayer(player)
                    .setCompiledSpell(compile(delayed("1", "9")));
                setter.safeExecute();
                setter.setCompiledSpell(replacement);
                tick(TickEvent.Phase.END);
                assertNull(channel.readOutbound());
                setter.safeExecute();
                setter.setSpell(delayed("1", "7"));
                tick(TickEvent.Phase.END);
                assertNull(channel.readOutbound(), "both setters cancel the old pending continuation");
                setter.safeExecute();
                tick(TickEvent.Phase.END);
                chat(channel, "7.0");
                assertNull(channel.readOutbound());

                SpellContext client = new SpellContext().setPlayer(player)
                    .setCompiledSpell(replacement);
                player.worldObj.isRemote = true;
                client.safeExecute();
                tick(TickEvent.Phase.END);
                assertFalse(waiting(client));
                player.worldObj.isRemote = false;
                tick(TickEvent.Phase.END);
                assertNull(channel.readOutbound(), "logical clients neither execute nor queue continuations");

                SpellContext shutdown = new SpellContext().setPlayer(player)
                    .setCompiledSpell(replacement);
                shutdown.safeExecute();
                assertTrue(waiting(shutdown));
                new Psi().serverStopped(new FMLServerStoppedEvent());
                assertFalse(waiting(shutdown));
                tick(TickEvent.Phase.END);
                shutdown.safeExecute();
                assertNull(channel.readOutbound(), "stopped servers discard pending work permanently");
                System.out.println(
                    "DELAY_DISCARD stop>delay; resumed NaN translates once; owner suppression preserved; setters cancel; client skips; serverStopped cancels");
            } finally {
                cleanup(player, channel, null);
            }
        }

        private static void invalidDelay(SpellDocument invalid) {
            SpellCompilationException error = assertThrows(SpellCompilationException.class, () -> compile(invalid));
            assertEquals("psi.spellerror.nonpositiveinteger", error.getMessage());
            assertEquals(0, error.x());
            assertEquals(1, error.y());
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

        private static ItemStack component(String id) {
            return new ItemStack(ModCADComponents.get(id));
        }

        private static void deduction(EmbeddedChannel channel, int previous, int current) {
            Object wire = channel.readOutbound();
            assertInstanceOf(FMLProxyPacket.class, wire, "payment precedes first execution output");
            FMLProxyPacket packet = (FMLProxyPacket) wire;
            try {
                assertEquals(
                    1,
                    packet.payload()
                        .readUnsignedByte());
                assertEquals(
                    previous,
                    packet.payload()
                        .readInt());
                assertEquals(
                    current,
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

        private static void chat(EmbeddedChannel channel, String text) {
            Object wire = channel.readOutbound();
            assertInstanceOf(S02PacketChat.class, wire);
            assertEquals(
                text,
                ((S02PacketChat) wire).func_148915_c()
                    .getUnformattedText());
        }

        private static void translated(EmbeddedChannel channel, String key) {
            Object wire = channel.readOutbound();
            assertInstanceOf(S02PacketChat.class, wire);
            assertInstanceOf(ChatComponentTranslation.class, ((S02PacketChat) wire).func_148915_c());
            assertEquals(key, ((ChatComponentTranslation) ((S02PacketChat) wire).func_148915_c()).getKey());
        }

        private static SpellDocument paidDocument() {
            SpellDocument doc = document();
            doc.put(0, 1, piece("trick_debug", "target", 4));
            doc.put(1, 1, piece("selector_caster_energy"));
            doc.put(1, 2, piece("connector", "target", 1));
            doc.put(1, 3, piece("connector", "target", 1));
            doc.put(3, 3, piece("trick_delay", "time", 4));
            doc.put(4, 3, number("2"));
            doc.put(1, 4, piece("connector", "target", 1));
            doc.put(1, 5, piece("trick_debug", "target", 1));
            doc.put(3, 5, piece("trick_debug", "target", 4));
            doc.put(4, 5, piece("selector_caster_energy"));
            return doc;
        }

        private static SpellDocument delayed(String time, String output) {
            SpellDocument doc = document();
            doc.put(0, 1, piece("trick_delay", "time", 4));
            doc.put(1, 1, number(time));
            doc.put(0, 3, piece("trick_debug", "target", 4));
            doc.put(1, 3, number(output));
            return doc;
        }

        private static SpellDocument wrapperDelay(String target) {
            SpellDocument doc = delayed("5", "9");
            doc.put(1, 1, piece("constant_wrapper", "target", 1, "constant", 4));
            doc.put(1, 0, number(target));
            doc.put(2, 1, number("5"));
            return doc;
        }

        private static SpellDocument document() {
            return new SpellDocument("delay", new UUID(0, 91));
        }

        private static PieceDocument number(String value) {
            NBTTagCompound data = piece("constant_number").data();
            data.setString("constantValue", value);
            return new PieceDocument(data);
        }

        private static PieceDocument piece(String id, Object... parameters) {
            NBTTagCompound data = new NBTTagCompound();
            data.setString("key", id.contains(":") ? id : "psi:" + id);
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
        boolean weak;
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

        @SubscribeEvent
        public void stat(CADStatEvent event) {
            if (weak && event.getCad() == cad && event.getStat() == EnumCADStat.POTENCY) event.setStatValue(1);
        }
    }

    private static final class StopDelay implements PieceBehavior {

        public Kind kind() {
            return Kind.TRICK;
        }

        public Class<?> evaluationType() {
            return Void.class;
        }

        public List<SpellParameter> parameters() {
            return Collections.emptyList();
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {}

        public Object execute(PieceDocument piece, Execution execution) {
            execution.delay(1);
            execution.stop();
            return null;
        }
    }
}
