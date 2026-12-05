package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class PsiCastSelectorsTest {

    @TempDir
    Path directory;

    @Test
    void explicitContextSelectsLiveCasterFocalPointAndSignedLoopIndex() throws Throwable {
        ForgeFixtureLauncher.run("cast-selectors-context", directory.toFile());
    }

    @Test
    void playerSelectorsReadLiveSneakingAndSignedEnergyWithoutMutation() throws Throwable {
        ForgeFixtureLauncher.run("cast-selectors-player-state", directory.toFile());
    }

    @Test
    void cadSelectorsReadLiveTimeCapacityAndForgeEventValuesWithoutMutation() throws Throwable {
        ForgeFixtureLauncher.run("cast-selectors-cad-values", directory.toFile());
    }

    @Test
    void cadSelectorsRejectMissingAmbiguousAndZeroStacksThenRecover() throws Throwable {
        ForgeFixtureLauncher.run("cast-selectors-cad-errors", directory.toFile());
    }

    @Test
    void selectorContractsPreserveTypesMetadataCompilationAndLegacyAliases() throws Throwable {
        ForgeFixtureLauncher.run("cast-selectors-contracts", directory.toFile());
    }
}
