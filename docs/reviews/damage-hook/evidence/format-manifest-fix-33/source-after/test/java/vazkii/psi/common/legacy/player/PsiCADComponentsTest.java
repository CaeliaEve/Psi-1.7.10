package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PsiCADComponentsTest {

    @TempDir
    Path directory;

    @Test
    void actualPreInitRegistersStaticComponents() throws Throwable {
        LegacyForgeFixtureLauncher.run("cad-components-registration", directory.toFile());
    }
}
