package vazkii.psi.common.legacy.player;

import net.minecraft.entity.player.EntityPlayerMP;

import vazkii.psi.common.network.PsiNetwork;
import vazkii.psi.common.network.message.MessageDataSync;
import vazkii.psi.common.network.message.MessageDeductPsi;
import vazkii.psi.common.network.message.MessagePsiOverflow;

/** The runtime's server-only transport, always addressed to the owning player. */
public final class NetworkPlayerPsiSync implements PlayerPsiSync {

    public static final NetworkPlayerPsiSync INSTANCE = new NetworkPlayerPsiSync();

    private NetworkPlayerPsiSync() {}

    public void sendFull(EntityPlayerMP player) {
        if (!player.worldObj.isRemote) PsiNetwork.channel()
            .sendTo(
                new MessageDataSync(
                    PsiPlayerProperties.get(player)
                        .state()
                        .write()),
                player);
    }

    public void sendDeduction(EntityPlayerMP player, int previous, int current, int cooldown, boolean shatter) {
        if (!player.worldObj.isRemote) PsiNetwork.channel()
            .sendTo(new MessageDeductPsi(previous, current, cooldown, shatter), player);
    }

    public void sendOverflow(EntityPlayerMP player, boolean overflowed) {
        if (!player.worldObj.isRemote) PsiNetwork.channel()
            .sendTo(new MessagePsiOverflow(overflowed), player);
    }
}
