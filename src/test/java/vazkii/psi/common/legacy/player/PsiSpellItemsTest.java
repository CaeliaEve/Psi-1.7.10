package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PsiSpellItemsTest {

    @TempDir
    Path directory;

    @Test
    void spellItemsKeepIndependentSpellsThroughNativeNbt() throws Throwable {
        LegacyForgeFixtureLauncher.run("spell-items-storage", directory.toFile());
    }

    @Test
    void programmingOneBulletConservesTheStackWithEitherInventoryOutcome() throws Throwable {
        LegacyForgeFixtureLauncher.run("spell-items-programming", directory.toFile());
    }

    @Test
    void onlySneakingRightClickClearsTheStoredSpell() throws Throwable {
        LegacyForgeFixtureLauncher.run("spell-items-clear", directory.toFile());
    }
}
