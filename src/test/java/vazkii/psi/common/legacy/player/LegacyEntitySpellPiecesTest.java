package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.launchwrapper.Launch;
import net.minecraft.launchwrapper.LaunchClassLoader;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.discovery.ASMDataTable;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.eventhandler.EventBus;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import vazkii.psi.Psi;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.wrapper.EntityListWrapper;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;
import vazkii.psi.common.spell.CompiledSpell;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.SpellCastContext;
import vazkii.psi.common.spell.SpellCompiler;
import vazkii.psi.common.spell.SpellRuntimeException;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class LegacyEntitySpellPiecesTest {

    @TempDir
    File directory;

    @Test
    void nativeReadersObserveLiveServerEntities() throws Throwable {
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
        for (ClassLoader loader = LegacyEntitySpellPiecesTest.class.getClassLoader(); loader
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
            LegacyEntitySpellPiecesTest.class.getProtectionDomain()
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
                runtime.loadClass("vazkii.psi.common.legacy.player.LegacyEntitySpellPiecesTest$Runtime")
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
            nativeEntityReaders(directory);
        }

        private static void nativeEntityReaders(File directory) {
            EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
            double maxBase = player.getEntityAttribute(SharedMonsterAttributes.maxHealth)
                .getBaseValue();
            float initialHealth = player.getHealth();
            try {
                EntityItem item = new EntityItem(player.worldObj, 4D, 5D, 6D, new ItemStack(Items.stick));
                CompiledSpell position = compile(graph("operator_entity_position"));
                CompiledSpell height = compile(graph("operator_entity_height"));
                CompiledSpell health = compile(graph("operator_entity_health"));
                SpellCastContext mp = new SpellCastContext(player, player, 0);
                SpellCastContext dropped = new SpellCastContext(player, item, 0);
                assertEquals(0F, player.yOffset);
                assertEquals(1.62F, player.getEyeHeight());
                player.setPosition(1D, 64D, -2D);
                Vector3 first = (Vector3) result(position, mp);
                assertVector(first, 1D, 64D + (double) player.getEyeHeight(), -2D);
                first.x = 99D;
                first.y = 99D;
                assertEquals(1D, player.posX);
                assertEquals(64D, player.posY);
                player.setPosition(2D, 65D, -3D);
                Vector3 second = (Vector3) result(position, mp);
                assertNotSame(first, second);
                assertVector(second, 2D, 65D + (double) player.getEyeHeight(), -3D);
                Vector3 itemFirst = (Vector3) result(position, dropped);
                assertVector(itemFirst, item.posX, item.posY, item.posZ);
                itemFirst.z = 99D;
                assertEquals(6D, item.posZ);
                item.setPosition(-4D, 8D, 9D);
                Vector3 itemSecond = (Vector3) result(position, dropped);
                assertNotSame(itemFirst, itemSecond);
                assertVector(itemSecond, -4D, 8D, 9D);

                Object playerHeight = result(height, mp);
                assertEquals(Float.class, playerHeight.getClass());
                assertEquals(Float.valueOf(player.height), playerHeight);
                Object itemHeight = result(height, dropped);
                assertEquals(Float.class, itemHeight.getClass());
                assertEquals(Float.valueOf(item.height), itemHeight);
                player.getEntityAttribute(SharedMonsterAttributes.maxHealth)
                    .setBaseValue(20D);
                player.setHealth(7F);
                Object ratio = result(health, mp);
                assertEquals(Float.class, ratio.getClass());
                assertEquals(Float.valueOf(7F / 20F), ratio);
                player.setHealth(11F);
                assertEquals(Float.valueOf(11F / 20F), result(health, mp));
                SpellCastContext absent = new SpellCastContext(player, null, 0);
                for (CompiledSpell reader : new CompiledSpell[] { position, height, health }) assertEquals(
                    "psi.spellerror.nulltarget",
                    assertThrows(SpellRuntimeException.class, () -> result(reader, absent)).getMessage());
                assertEquals(
                    "psi.spellerror.nulltarget",
                    assertThrows(SpellRuntimeException.class, () -> result(health, dropped)).getMessage());

                Vector3 itemVelocity = new Vector3(item.motionX, item.motionY, item.motionZ);
                int originalDimension = player.worldObj.provider.dimensionId;
                try {
                    CompiledSpell motion = compile(graph("operator_entity_motion"));
                    item.motionX = 0.3;
                    item.motionY = -0.6;
                    item.motionZ = 0.9;
                    Vector3 itemMotion = (Vector3) result(motion, dropped);
                    assertVector(itemMotion, 1, -2, 3);
                    itemMotion.x = 99;
                    Vector3 itemAgain = (Vector3) result(motion, dropped);
                    assertNotSame(itemMotion, itemAgain);
                    assertVector(itemAgain, 1, -2, 3);
                    assertVector(new Vector3(item.motionX, item.motionY, item.motionZ), 0.3, -0.6, 0.9);
                    EntityPlayer target = LegacyPlayerFixture.player(player.worldObj, "motion-target");
                    target.motionX = 0.3;
                    target.motionY = -0.6;
                    target.motionZ = 0.9;
                    SpellCastContext aimed = new SpellCastContext(player, target, 0);
                    EventBus bus = FMLCommonHandler.instance()
                        .bus();
                    Consumer<EntityPlayer> start = subject -> bus
                        .post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, subject));
                    assertVector((Vector3) result(motion, aimed), 1, -2, 3);
                    target.setPosition(0, 64, 0);
                    start.accept(target);
                    target.setPosition(1, 64, 0);
                    bus.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, target));
                    PsiPlayerProperties targetData = PsiPlayerProperties.get(target);
                    assertEquals(
                        25,
                        targetData.state()
                            .availablePsi());
                    assertVector((Vector3) result(motion, aimed), 1, -2, 3);
                    NBTTagCompound beforeHistory = new NBTTagCompound();
                    targetData.saveNBTData(beforeHistory);
                    start.accept(target);
                    target.setPosition(1.5, 64, 0);
                    PsiPlayerProperties.attach(target);
                    Vector3 estimated = (Vector3) result(motion, aimed);
                    assertVector(estimated, 5, 0, 0);
                    estimated.x = 99;
                    Vector3 estimatedAgain = (Vector3) result(motion, aimed);
                    assertNotSame(estimated, estimatedAgain);
                    assertVector(estimatedAgain, 5, 0, 0);
                    assertEquals(1.5, target.posX);
                    assertEquals(0.3, target.motionX);
                    start.accept(target);
                    target.setPosition(2.5, 64, 0);
                    assertVector((Vector3) result(motion, aimed), 5, 0, 0);
                    for (double x : new double[] { 4, 7, Double.NaN }) {
                        target.setPosition(x, 64, 0);
                        assertVector((Vector3) result(motion, aimed), 1, -2, 3);
                    }
                    target.setPosition(0, 64, 0);
                    target.setHealth(0);
                    start.accept(target);
                    assertVector((Vector3) result(motion, aimed), 1, -2, 3);
                    target.setHealth(20);
                    target.setPosition(1, 64, 0);
                    start.accept(target);
                    target.setPosition(1.5, 64, 0);
                    assertVector((Vector3) result(motion, aimed), 5, 0, 0);
                    bus.post(
                        new PlayerEvent.PlayerChangedDimensionEvent(target, originalDimension, originalDimension + 1));
                    assertVector((Vector3) result(motion, aimed), 1, -2, 3);
                    start.accept(target);
                    target.setPosition(3, 64, 0);
                    assertVector((Vector3) result(motion, aimed), 1, -2, 3);
                    start.accept(target);
                    assertVector((Vector3) result(motion, aimed), 5, 0, 0);
                    player.worldObj.provider.dimensionId = originalDimension + 1;
                    start.accept(target);
                    target.setPosition(4.5, 64, 0);
                    assertVector((Vector3) result(motion, aimed), 1, -2, 3);
                    start.accept(target);
                    assertVector((Vector3) result(motion, aimed), 5, 0, 0);
                    NBTTagCompound saved = new NBTTagCompound();
                    targetData.saveNBTData(saved);
                    assertEquals(beforeHistory, saved);
                    EntityPlayer clone = LegacyPlayerFixture.player(player.worldObj, "motion-clone");
                    PsiPlayerProperties.get(clone)
                        .loadNBTData(saved);
                    clone.setPosition(4.5, 64, 0);
                    SpellCastContext cloned = new SpellCastContext(player, clone, 0);
                    assertVector((Vector3) result(motion, cloned), 0, 0, 0);
                    clone.setPosition(0, 64, 0);
                    start.accept(clone);
                    clone.setPosition(1, 64, 0);
                    start.accept(clone);
                    clone.setPosition(1.5, 64, 0);
                    assertVector((Vector3) result(motion, cloned), 5, 0, 0);
                    assertVector((Vector3) result(motion, aimed), 5, 0, 0);
                    clone.clonePlayer(target, false);
                    assertVector((Vector3) result(motion, cloned), 0, 0, 0);
                    clone.setPosition(4.5, 64, 0);
                    clone.clonePlayer(target, true);
                    assertVector((Vector3) result(motion, cloned), 0, 0, 0);
                    assertEquals(
                        "psi.spellerror.nulltarget",
                        assertThrows(SpellRuntimeException.class, () -> result(motion, absent)).getMessage());
                } finally {
                    item.motionX = itemVelocity.x;
                    item.motionY = itemVelocity.y;
                    item.motionZ = itemVelocity.z;
                    player.worldObj.provider.dimensionId = originalDimension;
                }

                Vector3 closestPlayerPosition = Vector3.fromEntity(player);
                Vector3 closestItemPosition = Vector3.fromEntity(item);
                try {
                    SpellDocument closestGraph = new SpellDocument("closest to point", new UUID(0, 97));
                    closestGraph.put(0, 1, piece("trick_debug", "target", 4));
                    closestGraph.put(1, 1, piece("operator_closest_to_point", "position", 2, "target", 4));
                    closestGraph.put(1, 2, piece("operator_vector_construct"));
                    closestGraph.put(2, 1, piece("operator_list_add", "target", 4, "list", 2));
                    closestGraph.put(3, 1, piece("selector_focal_point"));
                    closestGraph.put(2, 2, piece("operator_list_add", "target", 4));
                    closestGraph.put(3, 2, piece("selector_caster"));
                    CompiledSpell closestSpell = compile(closestGraph);
                    player.setPosition(0, 1, 0);
                    item.setPosition(0, 2, 0);
                    assertSame(player, result(closestSpell, dropped));
                    item.setPosition(0, .5, 0);
                    assertSame(item, result(closestSpell, dropped));
                    item.setPosition(0, -1, 0);
                    EntityListWrapper closestList = EntityListWrapper.make(Arrays.asList(item, null, player, item));
                    assertSame(closestList.get(0), result(closestSpell, dropped));
                    Object[] closestOrder = { closestList.get(0), closestList.get(1), closestList.get(2) };
                    Vector3 closestPosition = new Vector3();
                    Object[] closestInputs = { closestList, closestPosition };
                    SpellCastContext[] closestCast = { dropped };
                    java.util.List<String> closestReads = new java.util.ArrayList<>();
                    IllegalStateException closestWorldFailure = new IllegalStateException("world access");
                    PieceBehavior closest = BasicSpellPieces.registry()
                        .resolve("psi:operator_closest_to_point");
                    PieceBehavior.Execution closestExecution = new PieceBehavior.Execution() {

                        public SpellCastContext castContext() {
                            closestReads.add("world");
                            if (closestCast[0] == null) throw closestWorldFailure;
                            return closestCast[0];
                        }

                        public Object parameter(String name) {
                            closestReads.add(name);
                            return closestInputs[name.equals("psi.spellparam.target") ? 0 : 1];
                        }

                        public void debug(String message) {}

                        public void stop() {}
                    };
                    closestPosition.y = 1;
                    assertSame(player, closest.execute(null, closestExecution));
                    assertEquals(
                        Arrays.asList("psi.spellparam.target", "psi.spellparam.position", "world", "world", "world"),
                        closestReads);
                    assertVector(closestPosition, 0, 1, 0);
                    closestPosition.y = -1;
                    assertSame(item, closest.execute(null, closestExecution));
                    assertVector(closestPosition, 0, -1, 0);
                    closestPosition.y = 0;
                    for (int i = 0; i < closestOrder.length; i++) assertSame(closestOrder[i], closestList.get(i));
                    assertVector(Vector3.fromEntity(player), 0, 1, 0);
                    assertVector(Vector3.fromEntity(item), 0, -1, 0);
                    EntityListWrapper single = EntityListWrapper.make(Collections.singletonList(item));
                    for (double x : new double[] { Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY,
                        Double.MAX_VALUE }) {
                        item.posX = x;
                        item.posY = 0;
                        closestInputs[0] = closestList;
                        assertSame(player, closest.execute(null, closestExecution));
                        player.posX = x;
                        item.posX = 0;
                        assertSame(item, closest.execute(null, closestExecution));
                        player.posX = 0;
                        item.posX = x;
                        closestInputs[0] = single;
                        assertEquals(
                            "psi.spellerror.nulltarget",
                            assertThrows(SpellRuntimeException.class, () -> closest.execute(null, closestExecution))
                                .getMessage());
                    }
                    item.posX = 0;
                    for (double x : new double[] { Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY }) {
                        closestPosition.x = x;
                        assertEquals(
                            "psi.spellerror.nulltarget",
                            assertThrows(SpellRuntimeException.class, () -> closest.execute(null, closestExecution))
                                .getMessage());
                        assertEquals(x, closestPosition.x);
                    }
                    closestPosition.x = 0;
                    item.posX = 0x1.fffffffffffffp511;
                    item.posY = 0x1.6a09e667f3bcdp485;
                    assertEquals(Double.MAX_VALUE, item.posX * item.posX + item.posY * item.posY);
                    assertEquals(
                        "psi.spellerror.nulltarget",
                        assertThrows(SpellRuntimeException.class, () -> closest.execute(null, closestExecution))
                            .getMessage());
                    item.posY = 0;
                    assertSame(item, closest.execute(null, closestExecution));
                    closestInputs[1] = null;
                    assertThrows(NullPointerException.class, () -> closest.execute(null, closestExecution));
                    closestCast[0] = null;
                    assertSame(
                        closestWorldFailure,
                        assertThrows(IllegalStateException.class, () -> closest.execute(null, closestExecution)));
                    closestInputs[1] = closestPosition;
                    closestCast[0] = new SpellCastContext(player, null, 0);
                    assertThrows(NullPointerException.class, () -> closest.execute(null, closestExecution));
                    closestInputs[0] = EntityListWrapper.EMPTY;
                    closestInputs[1] = null;
                    closestReads.clear();
                    assertEquals(
                        "psi.spellerror.nulltarget",
                        assertThrows(SpellRuntimeException.class, () -> closest.execute(null, closestExecution))
                            .getMessage());
                    assertEquals(Arrays.asList("psi.spellparam.target", "psi.spellparam.position"), closestReads);
                } finally {
                    player.setPosition(closestPlayerPosition.x, closestPlayerPosition.y, closestPlayerPosition.z);
                    item.setPosition(closestItemPosition.x, closestItemPosition.y, closestItemPosition.z);
                }

                SpellDocument finite = new SpellDocument("finite consumer", new UUID(0, 96));
                finite.put(0, 1, piece("trick_debug", "target", 4));
                finite.put(1, 1, piece("operator_absolute", "target", 4));
                finite.put(2, 1, piece("operator_entity_health", "target", 4));
                finite.put(3, 1, piece("selector_focal_point"));
                CompiledSpell consumer = compile(finite);
                player.getEntityAttribute(SharedMonsterAttributes.maxHealth)
                    .setBaseValue(0D);
                player.setHealth(0F);
                assertEquals(
                    "psi.spellerror.nan",
                    assertThrows(SpellRuntimeException.class, () -> consumer.execute(mp, ignored -> {})).getMessage());
            } finally {
                try {
                    player.getEntityAttribute(SharedMonsterAttributes.maxHealth)
                        .setBaseValue(maxBase);
                    player.setHealth(initialHealth);
                } finally {
                    try {
                        net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
                    } finally {
                        LegacyEnergyServerFixture.cleanup();
                    }
                }
            }
        }

        private static Object result(CompiledSpell compiled, SpellCastContext cast) {
            return compiled.execute(cast, ignored -> {})
                .result(1, 1);
        }

        private static void assertVector(Vector3 vector, double x, double y, double z) {
            assertEquals(x, vector.x);
            assertEquals(y, vector.y);
            assertEquals(z, vector.z);
        }

        private static PieceDocument piece(String suffix, Object... parameters) {
            NBTTagCompound data = new NBTTagCompound();
            data.setString("key", "psi:" + suffix);
            NBTTagCompound params = new NBTTagCompound();
            for (int i = 0; i < parameters.length; i += 2)
                params.setInteger("psi.spellparam." + parameters[i], (Integer) parameters[i + 1]);
            data.setTag("params", params);
            return new PieceDocument(data);
        }

        private static SpellDocument graph(String reader) {
            SpellDocument doc = new SpellDocument("entity readers", new UUID(0, 95));
            doc.put(0, 1, piece("trick_debug", "target", 4));
            doc.put(1, 1, piece(reader, "target", 4));
            doc.put(2, 1, piece("selector_focal_point"));
            return doc;
        }

        private static CompiledSpell compile(SpellDocument doc) {
            return new SpellCompiler(BasicSpellPieces.registry())
                .compile(SpellDocumentCodec.read(SpellDocumentCodec.write(doc)));
        }
    }
}
