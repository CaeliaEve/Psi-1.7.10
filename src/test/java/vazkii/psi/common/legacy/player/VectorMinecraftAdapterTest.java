package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class VectorMinecraftAdapterTest {

    @TempDir
    Path directory;

    @Test
    void nativeConversionsPreserveCoordinatesFloorAndIndependence() throws Throwable {
        ForgeFixtureLauncher.run("vector-adapters", directory.toFile());
    }
}
