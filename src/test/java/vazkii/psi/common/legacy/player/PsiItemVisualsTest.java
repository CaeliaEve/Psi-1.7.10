package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PsiItemVisualsTest {

    @TempDir
    Path directory;

    @Test
    void sensorsUseTwoPassesWithDistinctTintedCores() throws Throwable {
        LegacyForgeFixtureLauncher.run("visual-sensors", directory.toFile());
    }

    @Test
    void everyBulletUsesItsOwnActiveSpriteOnlyWhileProgrammed() throws Throwable {
        LegacyForgeFixtureLauncher.run("visual-bullets", directory.toFile());
    }

    @Test
    void animatedBulletSpritesKeepValidFrameMetadata() throws Throwable {
        LegacyForgeFixtureLauncher.run("visual-bullet-animation", directory.toFile());
    }

    @Test
    void helmetTintTracksInstalledSensorAndClearsWhenItIsRemoved() throws Throwable {
        LegacyForgeFixtureLauncher.run("visual-helmet", directory.toFile());
    }

    @Test
    void cadKeepsUntintedAssemblyAndUsesCurrentColorOnlyForItsAccent() throws Throwable {
        LegacyForgeFixtureLauncher.run("visual-cad", directory.toFile());
    }

    @Test
    void blockRenderingKeepsThePedestalModeAndConjuredParticleSprite() throws Throwable {
        LegacyForgeFixtureLauncher.run("visual-blocks", directory.toFile());
    }

    @Test
    void angelicaTestSpriteUsesTheBlockAtlasPrefix() throws Throwable {
        LegacyForgeFixtureLauncher.run("visual-angelica-atlas", directory.toFile());
    }
}
