package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class PsiCADCostTest {

    @TempDir
    Path directory;

    @Test
    void nativeCadLimitsUseCeilingAndEveryTargetStat() throws Throwable {
        ForgeFixtureLauncher.run("cad-cost-limits", directory.toFile());
    }

    @Test
    void nativeEfficiencyPreservesCostBranchesAndProviderModifier() throws Throwable {
        ForgeFixtureLauncher.run("cad-cost-efficiency", directory.toFile());
    }
}
