package vazkii.psi.common.legacy.player;

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.launchwrapper.Launch;
import net.minecraft.launchwrapper.LaunchClassLoader;

import org.spongepowered.asm.launch.MixinTweaker;
import org.spongepowered.asm.mixin.Mixins;

import com.gtnewhorizon.gtnhmixins.core.GTNHMixinsCore;

import cpw.mods.fml.relauncher.FMLRelaunchLog;
import cpw.mods.fml.relauncher.IFMLLoadingPlugin;
import cpw.mods.fml.relauncher.Side;
import vazkii.psi.common.legacy.loading.PsiEarlyMixinLoader;

/** Installs the same early config in a fresh official LaunchClassLoader before EntityPlayer loads. */
public final class LegacyDamageHookBootstrap {

    public static void install(LaunchClassLoader loader, File directory, boolean manifestFirst) throws Exception {
        setFml("side", Side.SERVER);
        setFml("minecraftHome", directory);
        java.lang.reflect.Method build = cpw.mods.fml.relauncher.FMLInjectionData.class
            .getDeclaredMethod("build", File.class, LaunchClassLoader.class);
        build.setAccessible(true);
        build.invoke(null, directory, loader);
        Field side = cpw.mods.fml.relauncher.FMLLaunchHandler.class.getDeclaredField("side");
        side.setAccessible(true);
        side.set(null, Side.SERVER);
        System.setProperty("mixin.env.remapRefMap", "true");
        System.setProperty("mixin.env.refMapRemappingFile", System.getProperty("psi.fixture.srgToMcp"));
        Launch.blackboard.put("Tweaks", new ArrayList<Object>());
        Launch.blackboard.put("TweakClasses", new ArrayList<String>());
        System.setProperty("mixin.debug.export", "true");
        System.setProperty("mixin.debug.export.filter", "net.minecraft.entity.player.EntityPlayer");
        System.setProperty("mixin.debug.verbose", "true");
        PsiEarlyMixinLoader early = new PsiEarlyMixinLoader();
        // GTNHMixinsCore consumes IEarlyMixinLoader from Forge's wrapped coremod list.
        Class<?> wrapper = loader.loadClass("cpw.mods.fml.relauncher.CoreModManager$FMLPluginWrapper");
        Constructor<?> constructor = wrapper
            .getDeclaredConstructor(String.class, IFMLLoadingPlugin.class, File.class, int.class, String[].class);
        constructor.setAccessible(true);
        Object wrapped = constructor.newInstance("Psi", early, directory, 0, new String[0]);
        Map<String, Object> data = new HashMap<String, Object>();
        data.put("runtimeDeobfuscationEnabled", Boolean.FALSE);
        data.put("coremodList", Collections.singletonList(wrapped));
        // Native handleLaunch creates this list before Mixin scans dependency coremod manifests.
        Field plugins = cpw.mods.fml.relauncher.CoreModManager.class.getDeclaredField("loadPlugins");
        plugins.setAccessible(true);
        plugins.set(null, new ArrayList<Object>());
        MixinTweaker tweaker = new MixinTweaker();
        new io.github.legacymoddingmc.unimixins.mixinextras.MixinExtrasCore();
        if (manifestFirst) tweaker
            .acceptOptions(java.util.Arrays.asList("--mixin", "mixins.psi.json"), directory, directory, "psi-fixture");
        new GTNHMixinsCore().injectData(data);
        if (!manifestFirst) tweaker.acceptOptions(Collections.<String>emptyList(), directory, directory, "psi-fixture");
        tweaker.injectIntoClassLoader(loader);
        // Advance Mixin through the platform's EnvironmentStateTweaker so DEFAULT configs (and FMLLegacyDevRemapper) activate cleanly.
        org.spongepowered.asm.mixin.EnvironmentStateTweaker stateTweaker = new org.spongepowered.asm.mixin.EnvironmentStateTweaker();
        stateTweaker.acceptOptions(Collections.<String>emptyList(), directory, directory, "psi-fixture");
        stateTweaker.injectIntoClassLoader(loader);
        stateTweaker.getLaunchArguments();
        System.out.println("PSI_EARLY_MIXINS " + early.getMixins(Collections.<String>emptySet()));
        System.out.println("PSI_MIXIN_CONFIGS " + Mixins.getConfigs());
        System.out.println("PSI_TRANSFORMERS " + loader.getTransformers());
    }

    private static void setFml(String name, Object value) throws Exception {
        Field field = FMLRelaunchLog.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(null, value);
    }
}
