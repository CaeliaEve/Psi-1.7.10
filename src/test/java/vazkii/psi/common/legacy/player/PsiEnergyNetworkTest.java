package vazkii.psi.common.legacy.player;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.fixture.launcher.ForgeFixtureLauncher;

class PsiEnergyNetworkTest {

    @TempDir
    Path directory;

    @Test
    void registeredCodecPreservesDiscriminatorsWireValuesAndSnapshots() throws Throwable {
        run("codec");
    }

    @Test
    void decodedMessagesApplySourceViewAndAnimationRules() throws Throwable {
        run("application");
    }

    @Test
    void inboxAppliesOnlyOnDrainAndIsolatesConnections() throws Throwable {
        run("inbox");
    }

    @Test
    void preInitRegistersExactlyOneEndTickAndFullLifecycleSync() throws Throwable {
        run("gameplay");
    }

    @Test
    void nativeOwnerTransportCarriesAllThreePackets() throws Throwable {
        run("outbound");
    }

    @Test
    void registeredClientHandlersEnqueueActualDecodedMessages() throws Throwable {
        run("handlers");
    }

    @Test
    void fmlLifecycleSendsFullStateOnTheNativeOwnerChannel() throws Throwable {
        run("lifecycle");
    }

    private void run(String scenario) throws Throwable {
        ForgeFixtureLauncher.run("energy-network-" + scenario, directory.toFile());
    }
}
