package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ProgrammerClientSessionFixtureLauncher;

/** Two native controlled-logical-side scenarios; no real client game is launched. */
class ProgrammerClientSessionTest {

    @TempDir
    Path directory;

    @Test
    void validatedS35PublishesCoherentSourceAndLoadClearsIt() throws Throwable {
        ProgrammerClientSessionFixtureLauncher.run("snapshot", directory.toFile());
    }

    @Test
    void staleSourcesAndLifecycleChangesStopEditsWithoutDestroyingDraft() throws Throwable {
        ProgrammerClientSessionFixtureLauncher.run("session", directory.toFile());
    }
}
