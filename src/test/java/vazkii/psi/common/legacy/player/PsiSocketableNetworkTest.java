package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PsiSocketableNetworkTest {

    @TempDir
    Path directory;

    @Test
    void registeredServerboundMessagesOnlyApplyOnEndTick() throws Throwable {
        LegacyForgeFixtureLauncher.run("socketable-network-selected-slot", directory.toFile());
    }
}
