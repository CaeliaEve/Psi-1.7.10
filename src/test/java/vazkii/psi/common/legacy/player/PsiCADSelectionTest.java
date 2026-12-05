package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class PsiCADSelectionTest {

    @TempDir
    Path directory;

    @Test
    void uniqueCadIncludesEveryInventorySlotWithoutMutatingStack() throws Throwable {
        ForgeFixtureLauncher.run("energy-selection-unique", directory.toFile());
    }

    @Test
    void duplicateCadSlotsAreRejectedEvenWhenTheyShareIdentity() throws Throwable {
        ForgeFixtureLauncher.run("energy-selection-duplicates", directory.toFile());
    }

    @Test
    void emptyInvalidAndOrdinaryStacksAreIgnored() throws Throwable {
        ForgeFixtureLauncher.run("energy-selection-empty", directory.toFile());
    }
}
