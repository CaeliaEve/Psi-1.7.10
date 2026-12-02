package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SpellPieceRegressionTest {

    @TempDir
    Path directory;

    @Test
    void focusedEntityFindsVisibleTargetsAndRespectsStoneOcclusion() throws Throwable {
        run("focused-entity");
    }

    @Test
    void breakLoopStopsOnTheInitialCastAndSyncsTheInactiveState() throws Throwable {
        run("break-loop-initial");
    }

    @Test
    void breakLoopStopsWhenTheLoopcastIndexReachesTwo() throws Throwable {
        run("break-loop-tick");
    }

    @Test
    void dieStopsEachExecutionButLeavesLoopcastingActive() throws Throwable {
        run("die");
    }

    @Test
    void collapseBlockFallsAndLandsOnStone() throws Throwable {
        run("collapse-block");
    }

    @Test
    void collapseBlockSequenceLandsAllThreeBlocks() throws Throwable {
        run("collapse-sequence");
    }

    @Test
    void collapseBlockDropsAnItemWhenATorchPreventsLanding() throws Throwable {
        run("collapse-drop");
    }

    private void run(String scenario) throws Throwable {
        LegacyForgeFixtureLauncher.run("spell-piece-regression-" + scenario, directory.toFile());
    }
}
