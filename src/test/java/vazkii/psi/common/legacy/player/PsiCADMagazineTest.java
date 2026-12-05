package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class PsiCADMagazineTest {

    @TempDir
    Path directory;

    @Test
    void loadedCadExecutesTheStoredBulletWithoutSharingItsMutableState() throws Throwable {
        ForgeFixtureLauncher.run("cad-magazine-round-trip", directory.toFile());
    }

    @Test
    void liveSocketCapacityPreservesBulletsHiddenBySmallerComponents() throws Throwable {
        ForgeFixtureLauncher.run("cad-magazine-capacity", directory.toFile());
    }

    @Test
    void selectedSlotsAndAdmissionFollowTheLegacyContainerContract() throws Throwable {
        ForgeFixtureLauncher.run("cad-magazine-selection", directory.toFile());
    }
}
