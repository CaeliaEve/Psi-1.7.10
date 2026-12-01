package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StageOneRegistrationTest {

    @TempDir
    Path directory;

    @Test
    void registersOwnedEntitiesAndListsEveryItemWithLocalizedNames() throws Throwable {
        LegacyForgeFixtureLauncher.run("stage1a-registration", directory.toFile());
    }
}
