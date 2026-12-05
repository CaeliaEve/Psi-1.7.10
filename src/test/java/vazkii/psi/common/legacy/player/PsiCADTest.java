package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class PsiCADTest {

    @TempDir
    Path directory;

    @Test
    void slotsStoreOnlyIdentityAndReadsDoNotMutate() throws Throwable {
        ForgeFixtureLauncher.run("cad-slots", directory.toFile());
    }

    @Test
    void batteryUsesSourceSignedArithmeticAndIndependentNbt() throws Throwable {
        ForgeFixtureLauncher.run("cad-battery", directory.toFile());
    }

    @Test
    void forgeEventsAreTransformedAndCreativeStatsRemainEditable() throws Throwable {
        ForgeFixtureLauncher.run("cad-events", directory.toFile());
    }
}
