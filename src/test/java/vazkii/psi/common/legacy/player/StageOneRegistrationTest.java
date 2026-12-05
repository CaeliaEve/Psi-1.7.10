package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class StageOneRegistrationTest {

    @TempDir
    Path directory;

    @Test
    void registersOwnedEntitiesAndListsEveryItemWithLocalizedNames() throws Throwable {
        ForgeFixtureLauncher.run("stage1a-registration", directory.toFile());
    }
}
