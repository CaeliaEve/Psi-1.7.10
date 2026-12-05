package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class PsimetalEquipmentTest {

    @TempDir
    Path directory;

    @Test
    void toolsSocketAndProgramBulletsAndCastWithTheCorrectContext() throws Throwable {
        ForgeFixtureLauncher.run("psimetal-tools", directory.toFile());
    }

    @Test
    void armorRepairsAndTracksConsecutiveCastsForTheSelector() throws Throwable {
        ForgeFixtureLauncher.run("psimetal-armor", directory.toFile());
    }

    @Test
    void lightSensorRespondsToTransitionsAcrossCombinedLightSeven() throws Throwable {
        ForgeFixtureLauncher.run("psimetal-light", directory.toFile());
    }
}
