package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class AssemblerAndSpellMechanicsTest {

    @TempDir
    Path directory;

    @Test
    void assemblerCraftsAndDropsOnlyItsRealInputs() throws Throwable {
        ForgeFixtureLauncher.run("mechanics-assembler", directory.toFile());
    }

    @Test
    void loopcastStopsOnSlotChangeAndSecondClickWithoutCastingSmiteAgain() throws Throwable {
        ForgeFixtureLauncher.run("mechanics-loopcast", directory.toFile());
    }

    @Test
    void projectilesStayAtImpactAndCirclesFaceTheStruckSide() throws Throwable {
        ForgeFixtureLauncher.run("mechanics-projectiles", directory.toFile());
    }
}
