package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PsiCADSelectionTest {

    @TempDir
    Path directory;

    @Test
    void uniqueCadIncludesEveryInventorySlotWithoutMutatingStack() throws Throwable {
        LegacyForgeFixtureLauncher.run("energy-selection-unique", directory.toFile());
    }

    @Test
    void duplicateCadSlotsAreRejectedEvenWhenTheyShareIdentity() throws Throwable {
        LegacyForgeFixtureLauncher.run("energy-selection-duplicates", directory.toFile());
    }

    @Test
    void emptyInvalidAndOrdinaryStacksAreIgnored() throws Throwable {
        LegacyForgeFixtureLauncher.run("energy-selection-empty", directory.toFile());
    }
}
