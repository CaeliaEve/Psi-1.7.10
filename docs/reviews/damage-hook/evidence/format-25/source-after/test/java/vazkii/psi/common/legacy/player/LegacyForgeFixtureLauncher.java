package vazkii.psi.common.legacy.player;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.launchwrapper.Launch;
import net.minecraft.launchwrapper.LaunchClassLoader;

final class LegacyForgeFixtureLauncher {

    static void run(String scenario, File directory) throws Throwable {
        ClassLoader context = Thread.currentThread()
            .getContextClassLoader();
        LaunchClassLoader original = Launch.classLoader;
        Map<String, Object> blackboard = Launch.blackboard;
        Set<URL> urls = new LinkedHashSet<>();
        urls.add(
            new File(System.getProperty("psi.fixture.classes")).toURI()
                .toURL());
        urls.add(
            new File(System.getProperty("psi.fixture.main")).toURI()
                .toURL());
        for (ClassLoader loader = LegacyForgeFixtureLauncher.class.getClassLoader(); loader
            != null; loader = loader.getParent()) {
            if (loader instanceof URLClassLoader) {
                for (URL url : ((URLClassLoader) loader).getURLs()) {
                    urls.add(url);
                }
            }
        }
        // JDK 9+ application loaders expose their runtime paths through this property.
        if (urls.size() == 2) {
            for (String path : System.getProperty("java.class.path")
                .split(java.util.regex.Pattern.quote(File.pathSeparator))) {
                urls.add(
                    new File(path).toURI()
                        .toURL());
            }
        }
        urls.add(
            LegacyForgeFixtureLauncher.class.getProtectionDomain()
                .getCodeSource()
                .getLocation());
        for (Class<?> type : new Class<?>[] { PlayerPsiState.class, net.minecraft.entity.player.EntityPlayer.class,
            net.minecraftforge.common.IExtendedEntityProperties.class, LaunchClassLoader.class }) {
            URL source = type.getProtectionDomain()
                .getCodeSource()
                .getLocation();
            if (!urls.contains(source)) {
                throw new IllegalStateException("Missing runtime code source: " + source);
            }
        }
        try (LaunchClassLoader runtime = new LaunchClassLoader(urls.toArray(new URL[0]))) {
            runtime.addClassLoaderExclusion("org.junit.");
            runtime.addClassLoaderExclusion("org.opentest4j.");
            if (scenario.startsWith("damage-hook-")) {
                runtime.addClassLoaderExclusion("org.spongepowered.asm.");
                runtime.addClassLoaderExclusion("cpw.mods.fml.relauncher.");
                runtime.addClassLoaderExclusion("net.minecraftforge.classloading.");
            }
            // All child-loaded Psi production and fixtures are Java8. No Psi transformer exclusions.
            Launch.classLoader = runtime;
            Launch.blackboard = new java.util.HashMap<>();
            Thread.currentThread()
                .setContextClassLoader(runtime);
            runtime.registerTransformer("cpw.mods.fml.common.asm.transformers.EventSubscriptionTransformer");
            if (scenario.startsWith("damage-hook-")) {
                // Bootstrap and register the production early config before the runtime loads EntityPlayer.
                runtime.loadClass("vazkii.psi.common.legacy.player.LegacyDamageHookBootstrap")
                    .getMethod("install", LaunchClassLoader.class, File.class)
                    .invoke(null, runtime, directory);
            }
            try {
                runtime.loadClass("vazkii.psi.common.legacy.player.LegacyForgeFixtureRuntime")
                    .getMethod("run", String.class, File.class)
                    .invoke(null, scenario, directory);
            } catch (InvocationTargetException exception) {
                throw exception.getCause();
            }
        } finally {
            Launch.classLoader = original;
            Launch.blackboard = blackboard;
            Thread.currentThread()
                .setContextClassLoader(context);
        }
    }
}
