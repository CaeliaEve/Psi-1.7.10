package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.File;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.common.spell.base.BasicSpellPieces;
import vazkii.psi.fixture.launcher.RuntimeClassFixtureLauncher;

class LegacyListPiecesTest {

    @Test
    void nativeListsKeepReferencesAndCompileThroughRealSelectors(@TempDir File directory) throws Throwable {
        assertNotNull(
            BasicSpellPieces.registry()
                .resolve("psi:operator_list_add"));
        RuntimeClassFixtureLauncher.run("vazkii.psi.fixture.scenarios.ListPiecesRuntime", directory);
    }
}
