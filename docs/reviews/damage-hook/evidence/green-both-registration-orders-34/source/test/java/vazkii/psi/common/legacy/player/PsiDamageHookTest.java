package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Native player attack through the production Mixin startup path. */
class PsiDamageHookTest {

    @TempDir
    Path directory;

    @Test
    void nativePlayerDamageDeductsAfterMitigationAndPersistsOwnerState() throws Throwable {
        // Catches a missing Mixin, an injection in the wrong method, or missing server persistence.
        LegacyForgeFixtureLauncher.run("damage-hook-basic", directory.toFile());
    }
}
