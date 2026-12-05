package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class ProgrammerTileTest {

    @TempDir
    Path directory;

    @Test
    void registeredTilePersistsSpellLockAndComparatorState() throws Throwable {
        ForgeFixtureLauncher.run("programmer-tile-storage", directory.toFile());
    }

    @Test
    void tileOwnershipAndInteractionChecksProtectEdits() throws Throwable {
        ForgeFixtureLauncher.run("programmer-tile-ownership", directory.toFile());
    }

    @Test
    void nativeTilePacketsCopyStateAndInvalidateOldInstances() throws Throwable {
        ForgeFixtureLauncher.run("programmer-tile-packets", directory.toFile());
    }
}
