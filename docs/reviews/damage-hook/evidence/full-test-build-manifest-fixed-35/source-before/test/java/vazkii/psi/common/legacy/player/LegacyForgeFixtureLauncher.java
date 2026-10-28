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
        File originalHome = Launch.minecraftHome;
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
                Launch.minecraftHome = directory;
                // Bootstrap and register the production early config before the runtime loads EntityPlayer.
                runtime.loadClass("vazkii.psi.common.legacy.player.LegacyDamageHookBootstrap")
                    .getMethod("install", LaunchClassLoader.class, File.class, boolean.class)
                    .invoke(null, runtime, directory, scenario.equals("damage-hook-manifest-first"));
            }
            try {
                runtime.loadClass("vazkii.psi.common.legacy.player.LegacyForgeFixtureRuntime")
                    .getMethod("run", String.class, File.class)
                    .invoke(null, scenario, directory);
                if (scenario.startsWith("damage-hook-")) {
                    System.out.println("PSI_NATIVE_CLASSPATH " + runtime.getSources());
                    recordLoadedNativeLibraries(runtime);
                    preserveNativeEnvironment(directory);
                }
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

    @SuppressWarnings("unchecked")
    private static void recordLoadedNativeLibraries(LaunchClassLoader loader) throws Exception {
        java.lang.reflect.Field field = LaunchClassLoader.class.getDeclaredField("cachedClasses");
        field.setAccessible(true);
        Map<String, Class<?>> loaded = (Map<String, Class<?>>) field.get(loader);
        Map<String, String> origins = new java.util.TreeMap<>();
        for (Class<?> type : loaded.values()) {
            java.security.CodeSource source = type.getProtectionDomain()
                .getCodeSource();
            if (source != null && source.getLocation()
                .toString()
                .contains("/falsepattern/")) {
                origins.putIfAbsent(
                    source.getLocation()
                        .toString(),
                    type.getName());
            }
        }
        System.out.println("PSI_ALREADY_LOADED_NATIVE_LIBRARIES " + origins);
    }

    private static void preserveNativeEnvironment(File directory) throws Exception {
        String evidence = System.getenv("PSI_DAMAGE_EVIDENCE");
        if (evidence == null) return;
        java.nio.file.Path destination = new File(evidence, "native-runtime").toPath()
            .resolve(directory.getName());
        for (String name : new String[] { "config", "falsepattern" }) {
            java.nio.file.Path source = new File(directory, name).toPath();
            if (!java.nio.file.Files.exists(source)) continue;
            try (java.util.stream.Stream<java.nio.file.Path> files = java.nio.file.Files.walk(source)) {
                for (java.nio.file.Path path : files.filter(java.nio.file.Files::isRegularFile)
                    .toList()) {
                    java.nio.file.Path copy = destination.resolve(name)
                        .resolve(source.relativize(path));
                    java.nio.file.Files.createDirectories(copy.getParent());
                    java.nio.file.Files.copy(path, copy);
                }
            }
        }
    }
}
