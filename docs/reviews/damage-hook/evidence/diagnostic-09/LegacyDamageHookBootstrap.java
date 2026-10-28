package vazkii.psi.common.legacy.player;

import net.minecraft.launchwrapper.LaunchClassLoader;

import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.mixin.Mixins;

import vazkii.psi.common.legacy.loading.PsiEarlyMixinLoader;

/** Installs the same early config in a fresh official LaunchClassLoader before EntityPlayer loads. */
public final class LegacyDamageHookBootstrap {

    public static void install(LaunchClassLoader loader) {
        System.setProperty("mixin.debug.export", "true");
        System.setProperty("mixin.debug.export.filter", "net.minecraft.entity.player.EntityPlayer");
        System.setProperty("mixin.debug.verbose", "true");
        MixinBootstrap.init();
        new io.github.legacymoddingmc.unimixins.mixinextras.MixinExtrasCore();
        PsiEarlyMixinLoader early = new PsiEarlyMixinLoader();
        System.out.println("PSI_EARLY_MIXINS " + early.getMixins(java.util.Collections.<String>emptySet()));
        Mixins.addConfiguration(early.getMixinConfig());
        System.out.println("PSI_MIXIN_CONFIGS " + Mixins.getConfigs());
        MixinBootstrap.getPlatform().inject();
        loader.registerTransformer("org.spongepowered.asm.mixin.transformer.Proxy");
    }
}
