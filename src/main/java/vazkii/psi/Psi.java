/*
 * This class is distributed as part of the Psi Mod.
 * Get the Source Code in GitHub:
 * https://github.com/Vazkii/Psi
 * Psi is Open Source and distributed under the
 * Psi License: https://psi.vazkii.net/license.php
 */
package vazkii.psi;

import java.io.File;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;
import vazkii.psi.common.CommonProxy;
import vazkii.psi.common.block.base.ModProgrammerBlock;
import vazkii.psi.common.core.handler.AdditiveMotionHandler;
import vazkii.psi.common.core.handler.PsiConfig;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.item.base.ModCADItem;
import vazkii.psi.common.item.base.ModSpellItems;
import vazkii.psi.common.item.component.DefaultStats;
import vazkii.psi.common.legacy.player.PsiPlayerGameplay;
import vazkii.psi.common.legacy.player.PsiPlayerLifecycle;
import vazkii.psi.common.legacy.programmer.ProgrammerEditQueue;
import vazkii.psi.common.network.PsiNetwork;
import vazkii.psi.common.spell.DelayedSpellHandler;

/** Forge identity for the independent 1.7.10 backport foundation. */
@Mod(
    modid = "psi",
    name = "Psi",
    version = "1.7.10-0.1.0-foundation",
    acceptedMinecraftVersions = "[1.7.10]",
    dependencies = "required-after:angelica@[2.2.29,);required-after:gtnhlib@[0.11.52,)")
public final class Psi {

    @SidedProxy(clientSide = "vazkii.psi.client.ClientProxy", serverSide = "vazkii.psi.common.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        File configFile = event.getSuggestedConfigurationFile();
        PsiConfig.load(configFile == null ? new File(event.getModConfigurationDirectory(), "psi.cfg") : configFile);
        ModCADComponents.register();
        ModCADItem.register();
        ModSpellItems.register();
        ModProgrammerBlock.register();
        vazkii.psi.common.block.base.ModConjuredBlock.register();
        DefaultStats.register();
        PsiPlayerLifecycle.register();
        PsiNetwork.initialize();
        ProgrammerEditQueue.register();
        PsiPlayerGameplay.register();
        DelayedSpellHandler.register();
        AdditiveMotionHandler.register();
        proxy.registerHandlers();
    }

    @Mod.EventHandler
    public void init(cpw.mods.fml.common.event.FMLInitializationEvent event) {
        vazkii.psi.common.core.handler.ContributorSpellCircleHandler.firstStart();
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        ProgrammerEditQueue.clear();
        DelayedSpellHandler.clear();
    }
}
