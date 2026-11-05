package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PsiCADCostTest {

    @TempDir
    Path directory;

    @Test
    void nativeCadLimitsUseCeilingAndEveryTargetStat() throws Throwable {
        LegacyForgeFixtureLauncher.run("cad-cost-limits", directory.toFile());
    }

    @Test
    void nativeEfficiencyPreservesCostBranchesAndProviderModifier() throws Throwable {
        LegacyForgeFixtureLauncher.run("cad-cost-efficiency", directory.toFile());
    }
}
