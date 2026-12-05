package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.*;

import net.minecraft.launchwrapper.Launch;
import net.minecraft.launchwrapper.LaunchClassLoader;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import cpw.mods.fml.common.discovery.ASMDataTable;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import vazkii.psi.Psi;
import vazkii.psi.common.player.PlayerPsiState;
import vazkii.psi.common.spell.base.BasicSpellPieces;
import vazkii.psi.fixture.runtime.EnergyServerFixture;
import vazkii.psi.fixture.runtime.ForgeFixtureRuntime;

class LegacyListPiecesTest {

    @Test
    void nativeListsKeepReferencesAndCompileThroughRealSelectors(@TempDir File directory) throws Throwable {
        assertNotNull(
            BasicSpellPieces.registry()
                .resolve("psi:operator_list_add"));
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
        for (ClassLoader loader = LegacyListPiecesTest.class.getClassLoader(); loader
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
            LegacyListPiecesTest.class.getProtectionDomain()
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
                runtime.loadClass("vazkii.psi.common.legacy.player.LegacyListPiecesTest$Runtime")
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
            try {
                LegacyListPieceScenarios.run(EnergyServerFixture.player(directory));
            } finally {
                try {
                    net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
                } finally {
                    EnergyServerFixture.cleanup();
                }
            }
        }
    }
}
