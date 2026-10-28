package vazkii.psi.client;

import java.util.ArrayDeque;
import java.util.Queue;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.INetHandler;

import vazkii.psi.common.legacy.player.PsiPlayerProperties;
import vazkii.psi.common.network.message.EnergyMessage;

/** Connection-scoped FIFO: the network thread only copies, the game thread applies. */
public final class ClientEnergyInbox {

    private final Queue<EnergyMessage> pending = new ArrayDeque<>();
    private INetHandler active;

    public synchronized void connected(INetHandler connection) {
        if (active == connection) return;
        pending.clear();
        active = connection;
    }

    public synchronized void disconnected(INetHandler connection) {
        if (active != connection) return;
        pending.clear();
        active = null;
    }

    public synchronized void enqueue(INetHandler connection, EnergyMessage message) {
        if (connection != null && connection == active) pending.add(message.snapshot());
    }

    public synchronized void drain(INetHandler connection, EntityPlayer player) {
        // Minecraft has no play handler until its player/world is ready. Keep the first login full state.
        if (connection == null) return;
        // The connection event can precede Minecraft replacing its old play handler.
        // Every queued message already belongs to active; a stale drain must leave that FIFO intact.
        if (connection != active) return;
        if (player == null) return;
        PsiPlayerProperties properties = PsiPlayerProperties.get(player);
        while (!pending.isEmpty()) pending.remove()
            .apply(properties);
    }
}
