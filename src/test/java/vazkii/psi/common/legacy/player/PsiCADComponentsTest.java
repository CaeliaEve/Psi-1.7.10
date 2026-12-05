package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class PsiCADComponentsTest {

    @TempDir
    Path directory;

    @Test
    void actualPreInitRegistersStaticComponents() throws Throwable {
        ForgeFixtureLauncher.run("cad-components-registration", directory.toFile());
    }
}
