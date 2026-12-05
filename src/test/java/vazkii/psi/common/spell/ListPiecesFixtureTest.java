package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.File;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.common.spell.base.BasicSpellPieces;
import vazkii.psi.fixture.launcher.RuntimeClassFixtureLauncher;

class ListPiecesFixtureTest {

    @Test
    void nativeListsKeepReferencesAndCompileThroughRealSelectors(@TempDir File directory) throws Throwable {
        assertNotNull(
            BasicSpellPieces.registry()
                .resolve("psi:operator_list_add"));
        RuntimeClassFixtureLauncher.run("vazkii.psi.fixture.scenarios.ListPiecesRuntime", directory);
    }
}
