package vazkii.psi.common.network;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import vazkii.psi.Psi;
import vazkii.psi.common.legacy.programmer.ProgrammerEditQueue;
import vazkii.psi.common.network.message.MessageAdditiveMotion;
import vazkii.psi.common.network.message.MessageBlink;
import vazkii.psi.common.network.message.MessageChangeSocketableSlot;
import vazkii.psi.common.network.message.MessageDataSync;
import vazkii.psi.common.network.message.MessageDeductPsi;
import vazkii.psi.common.network.message.MessagePsiOverflow;
import vazkii.psi.common.network.message.MessageParticleTrail;
import vazkii.psi.common.network.message.MessageSpellModified;
import vazkii.psi.common.network.message.MessageChangeControllerSlot;
import vazkii.psi.common.network.message.MessageEidosSync;
import vazkii.psi.common.network.message.MessageFlashRingSync;
import vazkii.psi.common.network.message.MessageLoopcastSync;
import vazkii.psi.common.network.message.MessageSpamlessChat;
import vazkii.psi.common.network.message.MessageSpellError;
import vazkii.psi.common.network.message.MessageTriggerJumpSpell;
import vazkii.psi.common.network.message.MessageVisualEffect;

public final class PsiNetwork {

    private static SimpleNetworkWrapper network;

    private PsiNetwork() {}

    public static synchronized void initialize() {
        if (network != null) return;
        network = NetworkRegistry.INSTANCE.newSimpleChannel("psi");
        network.registerMessage(FullHandler.class, MessageDataSync.class, 0, Side.CLIENT);
        network.registerMessage(DeductionHandler.class, MessageDeductPsi.class, 1, Side.CLIENT);
        network.registerMessage(OverflowHandler.class, MessagePsiOverflow.class, 2, Side.CLIENT);
        network.registerMessage(SpellModifiedHandler.class, MessageSpellModified.class, 3, Side.SERVER);
        network.registerMessage(MotionHandler.class, MessageAdditiveMotion.class, 4, Side.CLIENT);
        network.registerMessage(BlinkHandler.class, MessageBlink.class, 5, Side.CLIENT);
        network.registerMessage(SocketableSlotHandler.class, MessageChangeSocketableSlot.class, 6, Side.SERVER);
        network.registerMessage(ParticleTrailHandler.class, MessageParticleTrail.class, 7, Side.CLIENT);
        network.registerMessage(EidosHandler.class, MessageEidosSync.class, 8, Side.CLIENT);
        network.registerMessage(LoopcastHandler.class, MessageLoopcastSync.class, 9, Side.CLIENT);
        network.registerMessage(SpamlessChatHandler.class, MessageSpamlessChat.class, 10, Side.CLIENT);
        network.registerMessage(SpellErrorHandler.class, MessageSpellError.class, 11, Side.CLIENT);
        network.registerMessage(VisualEffectHandler.class, MessageVisualEffect.class, 12, Side.CLIENT);
        network.registerMessage(ControllerSlotHandler.class, MessageChangeControllerSlot.class, 13, Side.SERVER);
        network.registerMessage(FlashRingHandler.class, MessageFlashRingSync.class, 14, Side.SERVER);
        network.registerMessage(TriggerJumpHandler.class, MessageTriggerJumpSpell.class, 15, Side.SERVER);
        ServerPacketQueue.register();
    }

    public static SimpleNetworkWrapper channel() {
        return network;
    }

    public static final class BlinkHandler implements IMessageHandler<MessageBlink, IMessage> {

        public IMessage onMessage(MessageBlink message, MessageContext context) {
            Psi.proxy.enqueue(context.netHandler, message);
            return null;
        }
    }

    public static final class SocketableSlotHandler
        implements IMessageHandler<MessageChangeSocketableSlot, IMessage> {

        public IMessage onMessage(MessageChangeSocketableSlot message, MessageContext context) {
            ServerPacketQueue.enqueue(
                context.getServerHandler(),
                new MessageChangeSocketableSlot(message.slot())::apply);
            return null;
        }
    }

    public static final class MotionHandler implements IMessageHandler<MessageAdditiveMotion, IMessage> {

        public IMessage onMessage(MessageAdditiveMotion message, MessageContext context) {
            Psi.proxy.enqueue(context.netHandler, message);
            return null;
        }
    }

    public static final class ParticleTrailHandler implements IMessageHandler<MessageParticleTrail, IMessage> {

        public IMessage onMessage(MessageParticleTrail message, MessageContext context) {
            Psi.proxy.enqueue(context.netHandler, message);
            return null;
        }
    }

    public static final class EidosHandler implements IMessageHandler<MessageEidosSync, IMessage> {
        public IMessage onMessage(MessageEidosSync message, MessageContext context) {
            Psi.proxy.enqueue(context.netHandler, message);
            return null;
        }
    }

    public static final class LoopcastHandler implements IMessageHandler<MessageLoopcastSync, IMessage> {
        public IMessage onMessage(MessageLoopcastSync message, MessageContext context) {
            Psi.proxy.enqueue(context.netHandler, message);
            return null;
        }
    }

    public static final class SpamlessChatHandler implements IMessageHandler<MessageSpamlessChat, IMessage> {
        public IMessage onMessage(MessageSpamlessChat message, MessageContext context) {
            Psi.proxy.enqueue(context.netHandler, message);
            return null;
        }
    }

    public static final class SpellErrorHandler implements IMessageHandler<MessageSpellError, IMessage> {
        public IMessage onMessage(MessageSpellError message, MessageContext context) {
            Psi.proxy.enqueue(context.netHandler, message);
            return null;
        }
    }

    public static final class VisualEffectHandler implements IMessageHandler<MessageVisualEffect, IMessage> {
        public IMessage onMessage(MessageVisualEffect message, MessageContext context) {
            Psi.proxy.enqueue(context.netHandler, message);
            return null;
        }
    }

    public static final class ControllerSlotHandler
        implements IMessageHandler<MessageChangeControllerSlot, IMessage> {
        public IMessage onMessage(MessageChangeControllerSlot message, MessageContext context) {
            ServerPacketQueue.enqueue(
                context.getServerHandler(),
                new MessageChangeControllerSlot(message.controlSlot(), message.slot())::apply);
            return null;
        }
    }

    public static final class FlashRingHandler implements IMessageHandler<MessageFlashRingSync, IMessage> {
        public IMessage onMessage(MessageFlashRingSync message, MessageContext context) {
            ServerPacketQueue.enqueue(context.getServerHandler(), message.snapshot()::apply);
            return null;
        }
    }

    public static final class TriggerJumpHandler
        implements IMessageHandler<MessageTriggerJumpSpell, IMessage> {
        public IMessage onMessage(MessageTriggerJumpSpell message, MessageContext context) {
            ServerPacketQueue.enqueue(context.getServerHandler(), message::apply);
            return null;
        }
    }

    public static final class FullHandler implements IMessageHandler<MessageDataSync, IMessage> {

        public IMessage onMessage(MessageDataSync message, MessageContext context) {
            Psi.proxy.enqueue(context.netHandler, message);
            return null;
        }
    }

    public static final class DeductionHandler implements IMessageHandler<MessageDeductPsi, IMessage> {

        public IMessage onMessage(MessageDeductPsi message, MessageContext context) {
            Psi.proxy.enqueue(context.netHandler, message);
            return null;
        }
    }

    public static final class OverflowHandler implements IMessageHandler<MessagePsiOverflow, IMessage> {

        public IMessage onMessage(MessagePsiOverflow message, MessageContext context) {
            Psi.proxy.enqueue(context.netHandler, message);
            return null;
        }
    }

    public static final class SpellModifiedHandler implements IMessageHandler<MessageSpellModified, IMessage> {

        public IMessage onMessage(MessageSpellModified message, MessageContext context) {
            ProgrammerEditQueue.enqueue(context.getServerHandler(), message);
            return null;
        }
    }
}
