package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PsiCADCastingTest {

    @TempDir
    Path directory;

    @Test
    void rightClickExecutesTheSelectedSpellAfterServerPayment() throws Throwable {
        LegacyForgeFixtureLauncher.run("cad-casting-success", directory.toFile());
    }

    @Test
    void deniedOrCanceledCastsHaveNoPaymentOrExecution() throws Throwable {
        LegacyForgeFixtureLauncher.run("cad-casting-denied", directory.toFile());
    }

    @Test
    void runtimeErrorsKeepPaymentAndRespectSuppression() throws Throwable {
        LegacyForgeFixtureLauncher.run("cad-casting-errors", directory.toFile());
    }
}
