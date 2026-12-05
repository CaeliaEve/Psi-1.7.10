package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.File;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.common.spell.base.BasicSpellPieces;
import vazkii.psi.fixture.launcher.RuntimeClassFixtureLauncher;

class LegacyExecutionControlTest {

    @TempDir
    File directory;

    @Test
    void registeredEndTicksTerminateStoppedAndSuppressedPaidCasts() throws Throwable {
        // Fail on real missing behavior before entering the child Forge environment.
        for (String id : new String[] { "error_suppressor", "trick_die", "trick_evaluate", "operator_random" }) {
            assertNotNull(
                BasicSpellPieces.registry()
                    .resolve("psi:" + id),
                id);
        }
        RuntimeClassFixtureLauncher.run("vazkii.psi.fixture.scenarios.ExecutionControlRuntime", directory);
    }
}
