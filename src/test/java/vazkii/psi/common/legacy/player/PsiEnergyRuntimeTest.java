package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class PsiEnergyRuntimeTest {

    @TempDir
    Path directory;

    @Test
    void cancellableRegenerationPreservesSourceAllocationAndCooldownOrdering() throws Throwable {
        run("regeneration-group");
    }

    @Test
    void realOverloadHurtRetainsOrderedLiveStateAndLoopcastingSemantics() throws Throwable {
        run("hurt-group");
    }

    @Test
    void damagePersistenceAndDeductionHonorOwnerSideAndCadBoundaries() throws Throwable {
        run("boundaries-group");
    }

    private void run(String scenario) throws Throwable {
        ForgeFixtureLauncher.run("energy-runtime-" + scenario, directory.toFile());
    }
}
