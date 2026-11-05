package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PsiCADProgrammingTest {

    @TempDir
    Path directory;

    @Test
    void programmingTargetsTheSelectedBulletAndPreservesOtherCadData() throws Throwable {
        LegacyForgeFixtureLauncher.run("cad-programming-selected", directory.toFile());
    }

    @Test
    void onlyTenEndTicksReleaseTheProgrammingCastCooldown() throws Throwable {
        LegacyForgeFixtureLauncher.run("cad-programming-cooldown", directory.toFile());
    }
}
