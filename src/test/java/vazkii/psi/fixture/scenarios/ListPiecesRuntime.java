package vazkii.psi.fixture.scenarios;

import java.io.File;

import cpw.mods.fml.common.discovery.ASMDataTable;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

import vazkii.psi.Psi;
import vazkii.psi.fixture.runtime.EnergyServerFixture;
import vazkii.psi.fixture.runtime.ForgeFixtureRuntime;

public final class ListPiecesRuntime {

    public static void run(File directory) throws Exception {
        ForgeFixtureRuntime.run("environment", directory);
        new Psi().preInit(new FMLPreInitializationEvent(new ASMDataTable(), directory));
        try {
            ListPieceScenarios.run(EnergyServerFixture.player(directory));
        } finally {
            try {
                net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
            } finally {
                EnergyServerFixture.cleanup();
            }
        }
    }
}
