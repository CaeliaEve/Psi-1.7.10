package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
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
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.PreSpellCastEvent;
import vazkii.psi.api.spell.SpellCastEvent;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.ItemSpellDrive;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.item.base.ModSpellItems;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;
import vazkii.psi.common.spell.CompiledSpell;
import vazkii.psi.common.spell.DelayedSpellHandler;
import vazkii.psi.common.spell.SpellCastContext;
import vazkii.psi.common.spell.SpellCompiler;
import vazkii.psi.common.spell.SpellContext;
import vazkii.psi.common.spell.SpellExecutionContext;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class LegacyMemorySpellPiecesTest {

    @TempDir
    File directory;

    @Test
    void nativeCadMemorySurvivesDelayAndNewCasts() throws Throwable {
        assertNotNull(
            BasicSpellPieces.registry()
                .resolve("psi:selector_saved_vector"));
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
        for (ClassLoader loader = LegacyMemorySpellPiecesTest.class.getClassLoader(); loader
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
            LegacyMemorySpellPiecesTest.class.getProtectionDomain()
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
                runtime.loadClass("vazkii.psi.common.legacy.player.LegacyMemorySpellPiecesTest$Runtime")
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
                nativeMemory(directory);
            } finally {
                DelayedSpellHandler.clear();
            }
        }

        private static void nativeMemory(File directory) throws Exception {
            EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
            EmbeddedChannel channel = null;
            Events events = null;
            try {
                PsiPlayerProperties data = PsiPlayerProperties.attach(player);
                channel = LegacyEnergyNetworkScenarios.transport(player);
                ItemStack cad = ItemCAD.makeCAD(
                    component("cad_assembly_iron"),
                    component("cad_core_basic"),
                    component("cad_socket_basic"));
                ICAD item = (ICAD) cad.getItem();
                ItemStack bullet = new ItemStack(ModSpellItems.SPELL_BULLET);
                SpellDocument doc = document();
                doc.put(1, 0, piece("trick_save_vector", "number", 4, "target", 3));
                doc.put(2, 0, number("1"));
                doc.put(0, 0, piece("operator_vector_construct", "x", 2, "y", 0, "z", 0));
                doc.put(0, 1, number("1"));
                doc.put(1, 1, piece("trick_delay", "time", 4));
                doc.put(2, 1, number("1"));
                doc.put(1, 2, piece("trick_save_vector", "number", 4, "target", 3));
                doc.put(2, 2, number("1"));
                doc.put(0, 2, piece("operator_vector_construct", "x", 2, "y", 0, "z", 0));
                doc.put(0, 3, number("9"));
                doc.put(2, 3, piece("trick_debug", "target", 4));
                doc.put(3, 3, piece("selector_saved_vector", "number", 2));
                doc.put(3, 4, number("1"));
                CompiledSpell paid = compile(doc);
                assertEquals(
                    5,
                    paid.metadata()
                        .bandwidth());
                assertEquals(
                    6,
                    paid.metadata()
                        .complexity());
                assertEquals(
                    23,
                    paid.metadata()
                        .potency());
                assertEquals(
                    0,
                    paid.metadata()
                        .cost());
                assertEquals(
                    0,
                    paid.metadata()
                        .projection());
                ItemSpellDrive.setSpell(bullet, doc);
                ISocketable.socketable(cad)
                    .setBulletInSocket(1, bullet);
                ISocketable.socketable(cad)
                    .setSelectedSlot(1);
                player.inventory.setInventorySlotContents(0, cad);
                ItemStack selected = ISocketable.socketable(cad)
                    .getSelectedBullet();
                NBTTagCompound originalSpell = SpellDocumentCodec.write(ItemSpellDrive.getSpell(selected));
                assertEquals(SpellDocumentCodec.write(doc), originalSpell);
                events = new Events(player, cad);
                MinecraftForge.EVENT_BUS.register(events);
                data.state()
                    .availablePsi(1000);
                assertTrue(
                    ItemCAD.cast(player.worldObj, player, data, selected, cad, 40, 0, 0F, null)
                        .isPresent());
                assertNotNull(events.context);
                assertEquals(
                    875,
                    data.state()
                        .availablePsi());
                assertEquals(1, events.pre);
                assertEquals(1, events.post);
                deduction(channel);
                assertNull(channel.readOutbound());
                NBTTagCompound a = new NBTTagCompound();
                a.setDouble("x", 1);
                a.setDouble("y", 0);
                a.setDouble("z", 0);
                assertEquals(
                    a,
                    cad.getTagCompound()
                        .getCompoundTag("storedVector0"));
                assertFalse(
                    selected.getTagCompound()
                        .hasKey("storedVector0"));
                assertEquals(originalSpell, SpellDocumentCodec.write(ItemSpellDrive.getSpell(selected)));
                assertTrue(execution(events.context).isMemorySlotLocked(0));
                player.inventory.setInventorySlotContents(0, null);
                assertNull(PsiAPI.getPlayerCAD(player));
                FMLCommonHandler.instance()
                    .bus()
                    .post(new TickEvent.ServerTickEvent(TickEvent.Phase.START));
                assertNull(channel.readOutbound());
                assertEquals(
                    a,
                    cad.getTagCompound()
                        .getCompoundTag("storedVector0"));
                FMLCommonHandler.instance()
                    .bus()
                    .post(new TickEvent.ServerTickEvent(TickEvent.Phase.END));
                translated(channel, "psi.spellerror.lockedmemory");
                assertNull(channel.readOutbound());
                assertEquals(
                    a,
                    cad.getTagCompound()
                        .getCompoundTag("storedVector0"));
                assertEquals(1, events.pre);
                assertEquals(1, events.post);
                assertEquals(
                    875,
                    data.state()
                        .availablePsi());
                FMLCommonHandler.instance()
                    .bus()
                    .post(new TickEvent.ServerTickEvent(TickEvent.Phase.END));
                assertNull(channel.readOutbound());
                System.out.println(
                    "MEMORY_PAID cells13 bandwidth5 complexity6 potency23 cost0 projection0; payment1/1000/875/40/false/remaining0; storedVector0=(1,0,0); bullet unchanged; START silent; END lockedmemory once without CAD; events1/1 energy875");

                player.inventory.setInventorySlotContents(0, cad);
                SpellDocument sum = document();
                sum.put(2, 2, piece("trick_save_vector", "number", 2, "target", 1));
                sum.put(2, 3, number("1"));
                sum.put(2, 1, piece("operator_vector_sum", "vector1", 3, "vector2", 4, "vector3", 0));
                sum.put(1, 1, piece("selector_saved_vector", "number", 1));
                sum.put(1, 0, number("1"));
                sum.put(3, 1, piece("operator_vector_construct", "x", 1, "y", 0, "z", 0));
                sum.put(3, 0, number("1"));
                CompiledSpell shared = compile(sum);
                SpellCastContext input = new SpellCastContext(player);
                SpellExecutionContext first = shared.execute(input, message -> fail(message));
                vector(item.getStoredVector(cad, 0), 2, 0, 0);
                assertTrue(first.isMemorySlotLocked(0));
                Vector3 read = assertInstanceOf(Vector3.class, first.result(1, 1));
                Vector3 written = assertInstanceOf(Vector3.class, first.result(2, 1));
                read.x = 99;
                written.x = 88;
                vector(item.getStoredVector(cad, 0), 2, 0, 0);
                SpellExecutionContext second = shared.execute(input, message -> fail(message));
                assertNotSame(first, second);
                vector(item.getStoredVector(cad, 0), 3, 0, 0);
                assertTrue(second.isMemorySlotLocked(0));
                NBTTagCompound serialized = new NBTTagCompound();
                cad.writeToNBT(serialized);
                ItemStack restored = ItemStack.loadItemStackFromNBT(serialized);
                assertNotNull(restored);
                vector(((ICAD) restored.getItem()).getStoredVector(restored, 0), 3, 0, 0);
                System.out.println(
                    "MEMORY_CASTS same compiled/input/player: first storedVector0=(2,0,0), reader.x99/writer-target.x88 leave CAD2; second distinct session storedVector0=(3,0,0), locked0; native NBT reload3");

                SpellDocument reader = document();
                reader.put(0, 1, piece("trick_debug", "target", 4));
                reader.put(1, 1, piece("selector_saved_vector", "number", 1));
                reader.put(1, 0, number("7"));
                vector(
                    compile(reader).execute(input, message -> {})
                        .result(1, 1),
                    0,
                    0,
                    0);
                reader.put(1, 0, number("8"));
                CompiledSpell eighth = compile(reader);
                try {
                    player.inventory.setInventorySlotContents(0, null);
                    assertEquals(
                        "psi.spellerror.nocad",
                        assertThrows(
                            vazkii.psi.common.spell.SpellRuntimeException.class,
                            () -> eighth.execute(input, message -> {})).getMessage());
                    player.inventory.setInventorySlotContents(0, cad);
                    player.inventory.setInventorySlotContents(1, cad.copy());
                    assertEquals(
                        "psi.spellerror.nocad",
                        assertThrows(
                            vazkii.psi.common.spell.SpellRuntimeException.class,
                            () -> eighth.execute(input, message -> {})).getMessage());
                    player.inventory.setInventorySlotContents(1, null);
                    assertEquals(
                        "psi.spellerror.memoryoutofbounds",
                        assertThrows(
                            vazkii.psi.common.spell.SpellRuntimeException.class,
                            () -> eighth.execute(input, message -> {})).getMessage());
                } finally {
                    player.inventory.setInventorySlotContents(0, cad);
                    player.inventory.setInventorySlotContents(1, null);
                }
                SpellDocument writer = document();
                writer.put(1, 1, piece("trick_save_vector", "number", 1, "target", 3));
                writer.put(1, 0, number("8"));
                writer.put(0, 1, piece("operator_vector_construct", "x", 0, "y", 0, "z", 0));
                SpellContext bounds = new SpellContext().setPlayer(player)
                    .setCompiledSpell(compile(writer));
                bounds.safeExecute();
                translated(channel, "psi.spellerror.memoryoutofbounds");
                assertNull(channel.readOutbound());
                assertFalse(execution(bounds).isMemorySlotLocked(7));
                assertFalse(
                    cad.getTagCompound()
                        .hasKey("storedVector7"));
                System.out.println(
                    "MEMORY_BOUNDS slot7 zero; number8 noCAD/multipleCAD/uniqueCAD => nocad/nocad/memoryoutofbounds; failed write translates bounds, slot7 unlocked and no storedVector7");
            } finally {
                cleanup(player, channel, events);
            }
        }

        private static SpellExecutionContext execution(SpellContext context) throws Exception {
            java.lang.reflect.Field field = SpellContext.class.getDeclaredField("execution");
            field.setAccessible(true);
            return (SpellExecutionContext) field.get(context);
        }

        private static void vector(Object value, double x, double y, double z) {
            Vector3 vector = assertInstanceOf(Vector3.class, value);
            assertEquals(x, vector.x);
            assertEquals(y, vector.y);
            assertEquals(z, vector.z);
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

        private static ItemStack component(String id) {
            return new ItemStack(ModCADComponents.get(id));
        }

        private static void deduction(EmbeddedChannel channel) {
            Object wire = channel.readOutbound();
            assertInstanceOf(FMLProxyPacket.class, wire, "payment precedes first execution output");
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

        private static void translated(EmbeddedChannel channel, String key) {
            Object wire = channel.readOutbound();
            assertInstanceOf(S02PacketChat.class, wire);
            assertInstanceOf(ChatComponentTranslation.class, ((S02PacketChat) wire).func_148915_c());
            assertEquals(key, ((ChatComponentTranslation) ((S02PacketChat) wire).func_148915_c()).getKey());
        }

        private static SpellDocument document() {
            return new SpellDocument("memory", new UUID(0, 94));
        }

        private static PieceDocument number(String value) {
            NBTTagCompound data = piece("constant_number").data();
            data.setString("constantValue", value);
            return new PieceDocument(data);
        }

        private static PieceDocument piece(String id, Object... parameters) {
            NBTTagCompound data = new NBTTagCompound();
            data.setString("key", "psi:" + id);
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
            if (event.getPlayer() != player || event.getCad() != cad) return;
            pre++;
            event.setCost(125);
            event.setCooldown(40);
            event.setSound(0);
        }

        @SubscribeEvent
        public void after(SpellCastEvent event) {
            if (event.player != player || event.cad != cad) return;
            post++;
            context = event.context;
        }
    }
}
