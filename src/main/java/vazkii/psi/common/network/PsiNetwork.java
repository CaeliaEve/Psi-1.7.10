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
import vazkii.psi.common.network.message.MessageDataSync;
import vazkii.psi.common.network.message.MessageDeductPsi;
import vazkii.psi.common.network.message.MessagePsiOverflow;
import vazkii.psi.common.network.message.MessageSpellModified;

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

    public static final class MotionHandler implements IMessageHandler<MessageAdditiveMotion, IMessage> {

        public IMessage onMessage(MessageAdditiveMotion message, MessageContext context) {
            Psi.proxy.enqueue(context.netHandler, message);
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
