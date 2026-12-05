package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class PsiSocketableNetworkTest {

    @TempDir
    Path directory;

    @Test
    void registeredServerboundMessagesOnlyApplyOnEndTick() throws Throwable {
        ForgeFixtureLauncher.run("socketable-network-selected-slot", directory.toFile());
    }
}
