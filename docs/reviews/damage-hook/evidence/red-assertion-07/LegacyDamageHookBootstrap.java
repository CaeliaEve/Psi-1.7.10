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
        MixinBootstrap.init();
        new io.github.legacymoddingmc.unimixins.mixinextras.MixinExtrasCore();
        PsiEarlyMixinLoader early = new PsiEarlyMixinLoader();
        Mixins.addConfiguration(early.getMixinConfig());
        loader.registerTransformer("org.spongepowered.asm.mixin.transformer.Proxy");
    }
}
