package vazkii.psi.common.spell;

import java.io.File;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.RuntimeClassFixtureLauncher;

class EntitySpellPiecesFixtureTest {

    @TempDir
    File directory;

    @Test
    void nativeReadersObserveLiveServerEntities() throws Throwable {
        RuntimeClassFixtureLauncher.run("vazkii.psi.fixture.scenarios.EntitySpellPiecesRuntime", directory);
    }
}
