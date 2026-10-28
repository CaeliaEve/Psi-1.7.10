package vazkii.psi.common.network;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import vazkii.psi.Psi;
import vazkii.psi.common.network.message.MessageDataSync;
import vazkii.psi.common.network.message.MessageDeductPsi;
import vazkii.psi.common.network.message.MessagePsiOverflow;

public final class PsiNetwork {

    private static SimpleNetworkWrapper network;

    private PsiNetwork() {}

    public static synchronized void initialize() {
        if (network != null) return;
        network = NetworkRegistry.INSTANCE.newSimpleChannel("psi");
        network.registerMessage(FullHandler.class, MessageDataSync.class, 0, Side.CLIENT);
        network.registerMessage(DeductionHandler.class, MessageDeductPsi.class, 1, Side.CLIENT);
        network.registerMessage(OverflowHandler.class, MessagePsiOverflow.class, 2, Side.CLIENT);
    }

    public static SimpleNetworkWrapper channel() {
        return network;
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
}
