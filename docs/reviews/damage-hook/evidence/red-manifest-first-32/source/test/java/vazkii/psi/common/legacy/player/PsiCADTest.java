package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PsiCADTest {

    @TempDir
    Path directory;

    @Test
    void slotsStoreOnlyIdentityAndReadsDoNotMutate() throws Throwable {
        LegacyForgeFixtureLauncher.run("cad-slots", directory.toFile());
    }

    @Test
    void batteryUsesSourceSignedArithmeticAndIndependentNbt() throws Throwable {
        LegacyForgeFixtureLauncher.run("cad-battery", directory.toFile());
    }

    @Test
    void forgeEventsAreTransformedAndCreativeStatsRemainEditable() throws Throwable {
        LegacyForgeFixtureLauncher.run("cad-events", directory.toFile());
    }
}
