package vazkii.psi.client;

import java.util.ArrayDeque;
import java.util.Queue;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.INetHandler;

import vazkii.psi.Psi;
import vazkii.psi.common.network.message.MessageParticleTrail;

/** Connection-scoped queue for client-only Particle Trail rendering. */
public final class ClientParticleTrailInbox {

    private final Queue<MessageParticleTrail> pending = new ArrayDeque<>();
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

    public synchronized void enqueue(INetHandler connection, MessageParticleTrail message) {
        if (connection != null && connection == active) pending.add(message.snapshot());
    }

    public synchronized void drain(INetHandler connection, EntityPlayer player) {
        if (connection == null || connection != active || player == null) return;
        while (!pending.isEmpty()) {
            MessageParticleTrail message = pending.remove();
            Psi.proxy.spawnParticleTrail(
                player.worldObj,
                message.x(),
                message.y(),
                message.z(),
                message.dx(),
                message.dy(),
                message.dz(),
                message.length(),
                message.time(),
                message.cad());
        }
    }
}
