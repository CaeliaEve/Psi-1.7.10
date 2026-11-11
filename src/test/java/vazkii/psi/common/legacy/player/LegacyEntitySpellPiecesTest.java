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

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.launchwrapper.Launch;
import net.minecraft.launchwrapper.LaunchClassLoader;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import cpw.mods.fml.common.discovery.ASMDataTable;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import vazkii.psi.Psi;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;
import vazkii.psi.common.spell.CompiledSpell;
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
