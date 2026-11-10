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

/** Independent narrow launcher. Existing launcher/runtime/fixtures remain unchanged. */
final class ProgrammerClientSessionFixtureLauncher {

    static void run(String scenario, File directory) throws Throwable {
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
        for (ClassLoader loader = ProgrammerClientSessionFixtureLauncher.class.getClassLoader(); loader
            != null; loader = loader.getParent()) {
            if (loader instanceof URLClassLoader) {
                for (URL url : ((URLClassLoader) loader).getURLs()) urls.add(url);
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
            ProgrammerClientSessionFixtureLauncher.class.getProtectionDomain()
                .getCodeSource()
                .getLocation());
        try (LaunchClassLoader runtime = new LaunchClassLoader(urls.toArray(new URL[0]))) {
            runtime.addClassLoaderExclusion("org.junit.");
            runtime.addClassLoaderExclusion("org.opentest4j.");
            Launch.classLoader = runtime;
            Launch.minecraftHome = directory;
            Launch.blackboard = new java.util.HashMap<String, Object>();
            Thread.currentThread()
                .setContextClassLoader(runtime);
            runtime.registerTransformer("cpw.mods.fml.common.asm.transformers.EventSubscriptionTransformer");
            try {
                // Reuse only the existing official bootstrap, without adding a shared scenario branch.
                runtime.loadClass("vazkii.psi.common.legacy.player.LegacyForgeFixtureRuntime")
                    .getMethod("run", String.class, File.class)
                    .invoke(null, "environment", directory);
                runtime.loadClass("vazkii.psi.common.legacy.player.LegacyProgrammerClientSessionScenarios")
                    .getMethod("run", String.class, File.class)
                    .invoke(null, scenario, directory);
            } catch (InvocationTargetException failure) {
                throw failure.getCause();
            }
        } finally {
            Launch.classLoader = original;
            Launch.minecraftHome = originalHome;
            Launch.blackboard = blackboard;
            Thread.currentThread()
                .setContextClassLoader(context);
        }
    }
}
