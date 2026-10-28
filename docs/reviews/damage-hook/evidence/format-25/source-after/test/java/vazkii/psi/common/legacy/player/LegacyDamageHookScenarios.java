package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;

/** Assertions run in the LaunchClassLoader after native Forge bootstrap. */
public final class LegacyDamageHookScenarios {

    public static void run(String scenario, File directory) throws Exception {
        new vazkii.psi.Psi().preInit(
            new cpw.mods.fml.common.event.FMLPreInitializationEvent(
                new cpw.mods.fml.common.discovery.ASMDataTable(),
                directory));
        try {
            LegacyDamageHookMatrix.run(directory);
        } finally {
            net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
            LegacyEnergyServerFixture.cleanup();
        }
    }
}
