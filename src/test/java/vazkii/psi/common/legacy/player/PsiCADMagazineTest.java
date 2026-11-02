package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PsiCADMagazineTest {

    @TempDir
    Path directory;

    @Test
    void loadedCadExecutesTheStoredBulletWithoutSharingItsMutableState() throws Throwable {
        LegacyForgeFixtureLauncher.run("cad-magazine-round-trip", directory.toFile());
    }

    @Test
    void liveSocketCapacityPreservesBulletsHiddenBySmallerComponents() throws Throwable {
        LegacyForgeFixtureLauncher.run("cad-magazine-capacity", directory.toFile());
    }

    @Test
    void selectedSlotsAndAdmissionFollowTheLegacyContainerContract() throws Throwable {
        LegacyForgeFixtureLauncher.run("cad-magazine-selection", directory.toFile());
    }
}
