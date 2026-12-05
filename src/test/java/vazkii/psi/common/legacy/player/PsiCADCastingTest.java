package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class PsiCADCastingTest {

    @TempDir
    Path directory;

    @Test
    void rightClickExecutesTheSelectedSpellAfterServerPayment() throws Throwable {
        ForgeFixtureLauncher.run("cad-casting-success", directory.toFile());
    }

    @Test
    void deniedOrCanceledCastsHaveNoPaymentOrExecution() throws Throwable {
        ForgeFixtureLauncher.run("cad-casting-denied", directory.toFile());
    }

    @Test
    void runtimeErrorsKeepPaymentAndRespectSuppression() throws Throwable {
        ForgeFixtureLauncher.run("cad-casting-errors", directory.toFile());
    }
}
