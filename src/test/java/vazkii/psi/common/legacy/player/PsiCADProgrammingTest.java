package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class PsiCADProgrammingTest {

    @TempDir
    Path directory;

    @Test
    void programmingTargetsTheSelectedBulletAndPreservesOtherCadData() throws Throwable {
        ForgeFixtureLauncher.run("cad-programming-selected", directory.toFile());
    }

    @Test
    void onlyTenEndTicksReleaseTheProgrammingCastCooldown() throws Throwable {
        ForgeFixtureLauncher.run("cad-programming-cooldown", directory.toFile());
    }
}
