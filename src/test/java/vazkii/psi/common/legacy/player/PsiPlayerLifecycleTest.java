package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class PsiPlayerLifecycleTest {

    @TempDir
    Path directory;

    @Test
    void constructorRegistersRealAttributesWithoutFillingEnergy() throws Throwable {
        ForgeFixtureLauncher.run("lifecycle-attributes", directory.toFile());
    }

    @Test
    void deathCloneDeepCopiesState() throws Throwable {
        ForgeFixtureLauncher.run("lifecycle-death", directory.toFile());
    }

    @Test
    void keepInventoryDeathCloneDeepCopiesState() throws Throwable {
        ForgeFixtureLauncher.run("lifecycle-keep", directory.toFile());
    }

    @Test
    void dimensionCloneTransfersOwnershipWithoutLookupRebinding() throws Throwable {
        ForgeFixtureLauncher.run("lifecycle-transfer", directory.toFile());
    }

}
