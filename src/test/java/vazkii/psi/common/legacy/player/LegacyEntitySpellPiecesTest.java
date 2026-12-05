package vazkii.psi.common.legacy.player;

import java.io.File;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.RuntimeClassFixtureLauncher;

class LegacyEntitySpellPiecesTest {

    @TempDir
    File directory;

    @Test
    void nativeReadersObserveLiveServerEntities() throws Throwable {
        RuntimeClassFixtureLauncher.run("vazkii.psi.fixture.scenarios.EntitySpellPiecesRuntime", directory);
    }
}
