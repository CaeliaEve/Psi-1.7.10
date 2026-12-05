package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

/** Separate process: the manifest may register the config before the early coremod does. */
class ManifestPsiDamageHookTest {

    @TempDir
    Path directory;

    @Test
    void manifestFirstRegistrationStillInstallsExactlyOneNativeDamageHook() throws Throwable {
        // Catches an empty manifest config winning name deduplication over the populated early config.
        ForgeFixtureLauncher.run("damage-hook-manifest-first", directory.toFile());
    }
}
