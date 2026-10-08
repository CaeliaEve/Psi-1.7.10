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
        for (ClassLoader loader = LegacyForgeFixtureLauncher.class.getClassLoader(); loader
            != null; loader = loader.getParent()) {
            if (loader instanceof URLClassLoader) {
                for (URL url : ((URLClassLoader) loader).getURLs()) {
                    urls.add(url);
                }
            }
        }
        // JDK 9+ application loaders expose their runtime paths through this property.
        if (urls.isEmpty()) {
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
            // Native JDK25 fixtures need exclusions from Forge's old ASM reader.
            // Do not exclude api.cad as a package: CADStatEvent must be transformed.
            for (String prefix : new String[] { "vazkii.psi.Psi", "vazkii.psi.common.legacy.player.",
                "vazkii.psi.common.legacy.cad.", "vazkii.psi.common.legacy.spell.", "vazkii.psi.common.spell.",
                "vazkii.psi.common.item.", "vazkii.psi.api.cad.EnumCAD", "vazkii.psi.api.cad.ICADComponent",
                "vazkii.psi.api.cad.CADComponent" }) {
                runtime.addTransformerExclusion(prefix);
            }
            Launch.classLoader = runtime;
            Launch.blackboard = new java.util.HashMap<>();
            Thread.currentThread()
                .setContextClassLoader(runtime);
            runtime.registerTransformer("cpw.mods.fml.common.asm.transformers.EventSubscriptionTransformer");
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
