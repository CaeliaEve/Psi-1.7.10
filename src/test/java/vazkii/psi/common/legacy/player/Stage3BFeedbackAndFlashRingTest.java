package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class Stage3BFeedbackAndFlashRingTest {

    @TempDir
    Path directory;

    @Test
    void sneakingPreservesTheSpellAndOpensTheClientEditorForQueuedUpdates() throws Throwable {
        LegacyForgeFixtureLauncher.run("stage3b-ring-edit", directory.toFile());
    }

    @Test
    void flashRingRightClickCastsForTwiceTheBulletCost() throws Throwable {
        LegacyForgeFixtureLauncher.run("stage3b-ring-cast", directory.toFile());
    }

    @Test
    void spamlessDebugSendsMagicIdsAndTheInboxDeliversChangedTextForTheSameId() throws Throwable {
        LegacyForgeFixtureLauncher.run("stage3b-spamless-chat", directory.toFile());
    }

    @Test
    void runtimeErrorsCarryOneBasedCoordinatesUnlessSuppressed() throws Throwable {
        LegacyForgeFixtureLauncher.run("stage3b-runtime-error", directory.toFile());
    }
}
