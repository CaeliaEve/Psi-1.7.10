package vazkii.psi.client;

import java.util.ArrayDeque;
import java.util.Queue;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.INetHandler;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;

import vazkii.psi.client.fx.FXSparkle;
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
                int ticks = ((MessageEidosSync) next).reversionTime();
                PsiPlayerProperties data = PsiPlayerProperties.get(player);
                if (ticks == 0) data.endEidosReversal();
                else data.beginEidosReversal(ticks);
            } else if (next instanceof MessageLoopcastSync) {
                MessageLoopcastSync message = (MessageLoopcastSync) next;
                Entity entity = player.worldObj.getEntityByID(message.entityId());
                if (entity instanceof EntityPlayer) {
                    PsiPlayerProperties data = PsiPlayerProperties.attach((EntityPlayer) entity);
                    data.setLoopcastState(message.loopcasting(), message.hand());
                }
            } else if (next instanceof MessageSpamlessChat) {
                showSpamlessChat(player, (MessageSpamlessChat) next);
            } else if (next instanceof MessageSpellError) {
                MessageSpellError message = (MessageSpellError) next;
                ChatComponentTranslation text = new ChatComponentTranslation(message.message());
                text.getChatStyle().setColor(EnumChatFormatting.RED);
                if (message.x() > 0 && message.y() > 0) {
                    text.appendText(" [" + message.x() + ", " + message.y() + "]");
                }
                player.addChatMessage(text);
            } else if (next instanceof MessageVisualEffect) {
                MessageVisualEffect message = (MessageVisualEffect) next;
                if (message.effectType() == MessageVisualEffect.TYPE_CRAFT) {
                    spawnCraftEffect(player, message);
                }
            }
        }
    }

    private static void showSpamlessChat(EntityPlayer player, MessageSpamlessChat message) {
        ChatComponentText text = new ChatComponentText(message.message());
        Minecraft mc = getMinecraftIfAvailable();
        if (mc != null && mc.ingameGUI != null) {
            mc.ingameGUI.getChatGUI()
                .printChatMessageWithOptionalDeletion(text, message.magic());
        } else {
            player.addChatMessage(text);
        }
    }

    private static Minecraft getMinecraftIfAvailable() {
        try {
            return Minecraft.getMinecraft();
        } catch (LinkageError e) {
            // The headless runtime can process packets without the LWJGL classes Minecraft needs.
            return null;
        }
    }

    private static void spawnCraftEffect(EntityPlayer player, MessageVisualEffect message) {
        Minecraft mc = getMinecraftIfAvailable();
        if (mc == null || mc.effectRenderer == null) return;

        float red = (message.color() >> 16 & 255) / 255F;
        float green = (message.color() >> 8 & 255) / 255F;
        float blue = (message.color() & 255) / 255F;
        for (int i = 0; i < 5; i++) {
            double px = message.x() + (Math.random() - 0.5D) * 2.1D * message.width();
            double py = message.y() - message.offset();
            double pz = message.z() + (Math.random() - 0.5D) * 2.1D * message.width();
            mc.effectRenderer.addEffect(
                new FXSparkle(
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
