package vazkii.psi.client;

import java.util.ArrayDeque;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.INetHandler;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.network.message.MessageBlink;

/** Connection-scoped packet FIFO with Source's per-player-tick prediction ledger. */
public final class ClientBlinkInbox {

    private final ArrayDeque<MessageBlink> pending = new ArrayDeque<>();
    private final ArrayDeque<Prediction> predictions = new ArrayDeque<>();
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

    public synchronized void enqueue(INetHandler connection, MessageBlink message) {
        if (connection != null && connection == active) pending.add(message.snapshot());
    }

    public synchronized void record(int tick, double x, double y, double z) {
        Vector3 value = new Vector3(x, y, z);
        Prediction previous = predictions.peekLast();
        if (previous != null && previous.tick == tick) value = predictions.removeLast().value.add(value);
        predictions.addLast(new Prediction(tick, value));
    }

    public synchronized void drain(INetHandler connection, EntityPlayer player) {
        if (connection == null || connection != active || player == null) return;
        while (!pending.isEmpty()) {
            MessageBlink message = pending.removeFirst();
            Vector3 offset = new Vector3(message.x(), message.y(), message.z());
            if (message.predictionEligible()) {
                int oldest = player.ticksExisted - 100;
                while (!predictions.isEmpty() && predictions.peekFirst().tick < oldest) predictions.removeFirst();
                Prediction prediction = predictions.pollFirst();
                if (prediction != null) offset.subtract(prediction.value);
            }
            player.setPosition(player.posX + offset.x, player.posY + offset.y, player.posZ + offset.z);
        }
    }

    private static final class Prediction {

        final int tick;
        final Vector3 value;

        Prediction(int tick, Vector3 value) {
            this.tick = tick;
            this.value = value;
        }
    }
}
