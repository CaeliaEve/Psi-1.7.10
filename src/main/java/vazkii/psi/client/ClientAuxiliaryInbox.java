package vazkii.psi.client;

import java.util.ArrayDeque;
import java.util.Queue;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.INetHandler;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;

import vazkii.psi.common.legacy.player.PsiPlayerProperties;
import vazkii.psi.common.network.message.MessageEidosSync;
import vazkii.psi.common.network.message.MessageLoopcastSync;
import vazkii.psi.common.network.message.MessageSpamlessChat;
import vazkii.psi.common.network.message.MessageSpellError;
import vazkii.psi.common.network.message.MessageVisualEffect;

/** Connection-scoped queue for the small clientbound state/UI packet family. */
public final class ClientAuxiliaryInbox {

    private final Queue<Object> pending = new ArrayDeque<>();
    private INetHandler active;
    private int lastChatMagic = Integer.MIN_VALUE;

    public synchronized void connected(INetHandler connection) {
        if (active == connection) return;
        pending.clear();
        lastChatMagic = Integer.MIN_VALUE;
        active = connection;
    }

    public synchronized void disconnected(INetHandler connection) {
        if (active != connection) return;
        pending.clear();
        active = null;
    }

    public synchronized void enqueue(INetHandler connection, MessageEidosSync message) {
        if (connection == active) pending.add(message.snapshot());
    }

    public synchronized void enqueue(INetHandler connection, MessageLoopcastSync message) {
        if (connection == active) pending.add(message.snapshot());
    }

    public synchronized void enqueue(INetHandler connection, MessageSpamlessChat message) {
        if (connection == active) pending.add(message.snapshot());
    }

    public synchronized void enqueue(INetHandler connection, MessageSpellError message) {
        if (connection == active) pending.add(message.snapshot());
    }

    public synchronized void enqueue(INetHandler connection, MessageVisualEffect message) {
        if (connection == active) pending.add(message.snapshot());
    }

    public synchronized void drain(INetHandler connection, EntityPlayer player) {
        if (connection == null || connection != active || player == null) return;
        while (!pending.isEmpty()) {
            Object next = pending.remove();
            if (next instanceof MessageEidosSync) {
                PsiPlayerProperties.get(player).beginEidosReversal(((MessageEidosSync) next).reversionTime());
            } else if (next instanceof MessageLoopcastSync) {
                MessageLoopcastSync message = (MessageLoopcastSync) next;
                Entity entity = player.worldObj.getEntityByID(message.entityId());
                if (entity instanceof EntityPlayer) {
                    PsiPlayerProperties data = PsiPlayerProperties.attach((EntityPlayer) entity);
                    data.setLoopcastState(message.loopcasting(), message.hand());
                }
            } else if (next instanceof MessageSpamlessChat) {
                MessageSpamlessChat message = (MessageSpamlessChat) next;
                if (message.magic() != lastChatMagic) {
                    lastChatMagic = message.magic();
                    player.addChatMessage(new ChatComponentText(message.message()));
                }
            } else if (next instanceof MessageSpellError) {
                MessageSpellError message = (MessageSpellError) next;
                player.addChatMessage(
                    new ChatComponentTranslation(
                        message.message(),
                        Integer.valueOf(message.x()),
                        Integer.valueOf(message.y())));
            } else if (next instanceof MessageVisualEffect) {
                MessageVisualEffect message = (MessageVisualEffect) next;
                if (message.effectType() == MessageVisualEffect.TYPE_CRAFT) {
                    spawnCraftEffect(player, message);
                }
            }
        }
    }

    private static void spawnCraftEffect(EntityPlayer player, MessageVisualEffect message) {
        float red = (message.color() >> 16 & 255) / 255F;
        float green = (message.color() >> 8 & 255) / 255F;
        float blue = (message.color() & 255) / 255F;
        for (int i = 0; i < 5; i++) {
            double px = message.x() + (Math.random() - 0.5D) * 2.1D * message.width();
            double py = message.y() - message.offset();
            double pz = message.z() + (Math.random() - 0.5D) * 2.1D * message.width();
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new vazkii.psi.client.fx.FXSparkle(
                    player.worldObj,
                    px,
                    py,
                    pz,
                    3.5F,
                    red,
                    green,
                    blue,
                    15,
                    0,
                    0.05D,
                    0));
        }
    }
}
