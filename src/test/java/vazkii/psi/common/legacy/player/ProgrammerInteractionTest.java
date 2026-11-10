package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProgrammerInteractionTest {

    @TempDir
    Path directory;

    @Test
    void blockProgramsRealBulletsAndSelectedCadWithFreshIdentity() throws Throwable {
        LegacyForgeFixtureLauncher.run("programmer-interaction-programming", directory.toFile());
    }

    @Test
    void drivesImportExportAndHonorTheProgrammerLock() throws Throwable {
        LegacyForgeFixtureLauncher.run("programmer-interaction-drives", directory.toFile());
    }
}
