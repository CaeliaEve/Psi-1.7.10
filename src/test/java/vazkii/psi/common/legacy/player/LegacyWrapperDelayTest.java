package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.File;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.common.spell.base.BasicSpellPieces;
import vazkii.psi.fixture.launcher.RuntimeClassFixtureLauncher;

class LegacyWrapperDelayTest {

    @TempDir
    File directory;

    @Test
    void registeredEndTicksResumePaidCastExactlyOnce() throws Throwable {
        // Missing registration is the primary RED, before any Forge environment is entered.
        assertNotNull(
            BasicSpellPieces.registry()
                .resolve("psi:trick_delay"));
        RuntimeClassFixtureLauncher.run("vazkii.psi.fixture.scenarios.WrapperDelayRuntime", directory);
    }
}
