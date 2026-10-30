package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VectorMinecraftAdapterTest {

    @TempDir
    Path directory;

    @Test
    void nativeConversionsPreserveCoordinatesFloorAndIndependence() throws Throwable {
        LegacyForgeFixtureLauncher.run("vector-adapters", directory.toFile());
    }
}
