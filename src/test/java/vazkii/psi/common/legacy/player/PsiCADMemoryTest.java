package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class PsiCADMemoryTest {

    @TempDir
    Path directory;

    @Test
    void cadDataPersistsTimeBatteryAndIsolatedVectorMemory() throws Throwable {
        ForgeFixtureLauncher.run("cad-memory-nbt", directory.toFile());
    }

    @Test
    void nativePlayerTicksGateAndOrderTheCadClockBeforeEnergy() throws Throwable {
        ForgeFixtureLauncher.run("cad-memory-tick", directory.toFile());
    }
}
