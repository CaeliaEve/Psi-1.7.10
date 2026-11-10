package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProgrammerNetworkTest {

    @TempDir
    Path directory;

    @Test
    void registeredEditPacketAppliesOnlyOnServerEndTick() throws Throwable {
        LegacyForgeFixtureLauncher.run("programmer-network-application", directory.toFile());
    }

    @Test
    void staleOrInvalidEditsCannotMutateProgrammerState() throws Throwable {
        LegacyForgeFixtureLauncher.run("programmer-network-rejection", directory.toFile());
    }
}
