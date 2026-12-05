package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class PsiItemVisualsTest {

    @TempDir
    Path directory;

    @Test
    void sensorsUseTwoPassesWithDistinctTintedCores() throws Throwable {
        ForgeFixtureLauncher.run("visual-sensors", directory.toFile());
    }

    @Test
    void everyBulletUsesItsOwnActiveSpriteOnlyWhileProgrammed() throws Throwable {
        ForgeFixtureLauncher.run("visual-bullets", directory.toFile());
    }

    @Test
    void animatedBulletSpritesKeepValidFrameMetadata() throws Throwable {
        ForgeFixtureLauncher.run("visual-bullet-animation", directory.toFile());
    }

    @Test
    void helmetTintTracksInstalledSensorAndClearsWhenItIsRemoved() throws Throwable {
        ForgeFixtureLauncher.run("visual-helmet", directory.toFile());
    }

    @Test
    void cadKeepsUntintedAssemblyAndUsesCurrentColorOnlyForItsAccent() throws Throwable {
        ForgeFixtureLauncher.run("visual-cad", directory.toFile());
    }

    @Test
    void blockRenderingKeepsThePedestalModeAndConjuredParticleSprite() throws Throwable {
        ForgeFixtureLauncher.run("visual-blocks", directory.toFile());
    }

    @Test
    void angelicaTestSpriteUsesTheBlockAtlasPrefix() throws Throwable {
        ForgeFixtureLauncher.run("visual-angelica-atlas", directory.toFile());
    }
}
