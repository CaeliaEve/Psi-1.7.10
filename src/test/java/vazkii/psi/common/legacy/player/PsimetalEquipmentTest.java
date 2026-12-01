package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PsimetalEquipmentTest {

    @TempDir
    Path directory;

    @Test
    void toolsSocketAndProgramBulletsAndCastWithTheCorrectContext() throws Throwable {
        LegacyForgeFixtureLauncher.run("psimetal-tools", directory.toFile());
    }

    @Test
    void armorRepairsAndTracksConsecutiveCastsForTheSelector() throws Throwable {
        LegacyForgeFixtureLauncher.run("psimetal-armor", directory.toFile());
    }

    @Test
    void lightSensorRespondsToTransitionsAcrossCombinedLightSeven() throws Throwable {
        LegacyForgeFixtureLauncher.run("psimetal-light", directory.toFile());
    }
}
