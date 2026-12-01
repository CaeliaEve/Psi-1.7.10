package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AssemblerAndSpellMechanicsTest {

    @TempDir
    Path directory;

    @Test
    void assemblerCraftsAndDropsOnlyItsRealInputs() throws Throwable {
        LegacyForgeFixtureLauncher.run("mechanics-assembler", directory.toFile());
    }

    @Test
    void loopcastStopsOnSlotChangeAndSecondClickWithoutCastingSmiteAgain() throws Throwable {
        LegacyForgeFixtureLauncher.run("mechanics-loopcast", directory.toFile());
    }

    @Test
    void projectilesStayAtImpactAndCirclesFaceTheStruckSide() throws Throwable {
        LegacyForgeFixtureLauncher.run("mechanics-projectiles", directory.toFile());
    }
}
