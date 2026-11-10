package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProgrammerTileTest {

    @TempDir
    Path directory;

    @Test
    void registeredTilePersistsSpellLockAndComparatorState() throws Throwable {
        LegacyForgeFixtureLauncher.run("programmer-tile-storage", directory.toFile());
    }

    @Test
    void tileOwnershipAndInteractionChecksProtectEdits() throws Throwable {
        LegacyForgeFixtureLauncher.run("programmer-tile-ownership", directory.toFile());
    }

    @Test
    void nativeTilePacketsCopyStateAndInvalidateOldInstances() throws Throwable {
        LegacyForgeFixtureLauncher.run("programmer-tile-packets", directory.toFile());
    }
}
