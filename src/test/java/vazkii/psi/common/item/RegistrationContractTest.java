package vazkii.psi.common.item;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class RegistrationContractTest {

    @TempDir
    Path directory;

    @Test
    void registersOwnedEntitiesAndListsEveryItemWithLocalizedNames() throws Throwable {
        ForgeFixtureLauncher.run("stage1a-registration", directory.toFile());
    }
}
