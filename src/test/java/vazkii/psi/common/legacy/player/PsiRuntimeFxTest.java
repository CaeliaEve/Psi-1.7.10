package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class PsiRuntimeFxTest {

    @TempDir
    Path directory;

    @Test
    void cadResolvesInstalledStaticAnimatedAndContributorColors() throws Throwable {
        ForgeFixtureLauncher.run("runtime-fx-colors", directory.toFile());
    }

    @Test
    void grenadePlaysTheTntFuseSoundOnceOnLanding() throws Throwable {
        ForgeFixtureLauncher.run("runtime-fx-grenade", directory.toFile());
    }

    @Test
    void loopcastPlaysSoundOnlyOnContinuingServerCasts() throws Throwable {
        ForgeFixtureLauncher.run("runtime-fx-loopcast", directory.toFile());
    }

    @Test
    void flashRingPredictsMovementAndUsesEventParticleCountOnClient() throws Throwable {
        ForgeFixtureLauncher.run("runtime-fx-ring", directory.toFile());
    }
}
