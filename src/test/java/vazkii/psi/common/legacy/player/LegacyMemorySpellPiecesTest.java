package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.File;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.common.spell.base.BasicSpellPieces;
import vazkii.psi.fixture.launcher.RuntimeClassFixtureLauncher;

class LegacyMemorySpellPiecesTest {

    @TempDir
    File directory;

    @Test
    void nativeCadMemorySurvivesDelayAndNewCasts() throws Throwable {
        assertNotNull(
            BasicSpellPieces.registry()
                .resolve("psi:selector_saved_vector"));
        RuntimeClassFixtureLauncher.run("vazkii.psi.fixture.scenarios.MemorySpellPiecesRuntime", directory);
    }
}
