package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class ProgrammerNetworkTest {

    @TempDir
    Path directory;

    @Test
    void registeredEditPacketAppliesOnlyOnServerEndTick() throws Throwable {
        ForgeFixtureLauncher.run("programmer-network-application", directory.toFile());
    }

    @Test
    void staleOrInvalidEditsCannotMutateProgrammerState() throws Throwable {
        ForgeFixtureLauncher.run("programmer-network-rejection", directory.toFile());
    }
}
