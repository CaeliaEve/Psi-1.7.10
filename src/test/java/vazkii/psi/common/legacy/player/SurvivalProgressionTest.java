package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SurvivalProgressionTest {

    @TempDir
    Path directory;

    @Test
    void emptyCadBootstrapsPsidustAndInfusionSpellsHonorTierRangeAndDimension() throws Throwable {
        LegacyForgeFixtureLauncher.run("stage1b-infusion", directory.toFile());
    }

    @Test
    void craftingRegistersSurvivalRecipesAndReturnsSpellSourcesAndSensors() throws Throwable {
        LegacyForgeFixtureLauncher.run("stage1b-recipes", directory.toFile());
    }
}
