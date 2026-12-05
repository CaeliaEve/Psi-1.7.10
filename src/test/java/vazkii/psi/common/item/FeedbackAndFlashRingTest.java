package vazkii.psi.common.item;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class FeedbackAndFlashRingTest {

    @TempDir
    Path directory;

    @Test
    void sneakingPreservesTheSpellAndOpensTheClientEditorForQueuedUpdates() throws Throwable {
        ForgeFixtureLauncher.run("stage3b-ring-edit", directory.toFile());
    }

    @Test
    void flashRingRightClickCastsForTwiceTheBulletCost() throws Throwable {
        ForgeFixtureLauncher.run("stage3b-ring-cast", directory.toFile());
    }

    @Test
    void spamlessDebugSendsMagicIdsAndTheInboxDeliversChangedTextForTheSameId() throws Throwable {
        ForgeFixtureLauncher.run("stage3b-spamless-chat", directory.toFile());
    }

    @Test
    void runtimeErrorsCarryOneBasedCoordinatesUnlessSuppressed() throws Throwable {
        ForgeFixtureLauncher.run("stage3b-runtime-error", directory.toFile());
    }
}
