package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class PsiSpellItemsTest {

    @TempDir
    Path directory;

    @Test
    void spellItemsKeepIndependentSpellsThroughNativeNbt() throws Throwable {
        ForgeFixtureLauncher.run("spell-items-storage", directory.toFile());
    }

    @Test
    void programmingOneBulletConservesTheStackWithEitherInventoryOutcome() throws Throwable {
        ForgeFixtureLauncher.run("spell-items-programming", directory.toFile());
    }

    @Test
    void onlySneakingRightClickClearsTheStoredSpell() throws Throwable {
        ForgeFixtureLauncher.run("spell-items-clear", directory.toFile());
    }
}
