package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.File;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.common.spell.base.BasicSpellPieces;
import vazkii.psi.fixture.launcher.RuntimeClassFixtureLauncher;

class LegacyErrorCatchTest {

    @TempDir
    File directory;

    @Test
    void registeredEndTicksUseOriginalCatchOwnerWithoutRepayment() throws Throwable {
        assertNotNull(
            BasicSpellPieces.registry()
                .resolve("psi:error_catch"));
        RuntimeClassFixtureLauncher.run("vazkii.psi.fixture.scenarios.ErrorCatchRuntime", directory);
    }
}
