package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PsiCADMemoryTest {

    @TempDir
    Path directory;

    @Test
    void cadDataPersistsTimeBatteryAndIsolatedVectorMemory() throws Throwable {
        LegacyForgeFixtureLauncher.run("cad-memory-nbt", directory.toFile());
    }

    @Test
    void nativePlayerTicksGateAndOrderTheCadClockBeforeEnergy() throws Throwable {
        LegacyForgeFixtureLauncher.run("cad-memory-tick", directory.toFile());
    }
}
