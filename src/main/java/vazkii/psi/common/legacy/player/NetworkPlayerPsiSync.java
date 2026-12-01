package vazkii.psi.common.legacy.player;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.EntityPlayer;

import cpw.mods.fml.common.network.NetworkRegistry;
import vazkii.psi.common.network.PsiNetwork;
import vazkii.psi.common.network.message.MessageDataSync;
import vazkii.psi.common.network.message.MessageDeductPsi;
import vazkii.psi.common.network.message.MessageEidosSync;
import vazkii.psi.common.network.message.MessagePsiOverflow;
import vazkii.psi.common.network.message.MessageLoopcastSync;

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

    public void sendEidos(EntityPlayer player, int ticks) {
        if (player instanceof EntityPlayerMP && !player.worldObj.isRemote)
            PsiNetwork.channel().sendTo(new MessageEidosSync(ticks), (EntityPlayerMP) player);
    }

    public void sendLoopcast(EntityPlayer player, boolean loopcasting, int hand) {
        if (!(player instanceof EntityPlayerMP) || player.worldObj.isRemote) return;
        EntityPlayerMP serverPlayer = (EntityPlayerMP) player;
        PsiNetwork.channel().sendToAllAround(
            new MessageLoopcastSync(player.getEntityId(), loopcasting, hand),
            new NetworkRegistry.TargetPoint(
                serverPlayer.worldObj.provider.dimensionId,
                serverPlayer.posX,
                serverPlayer.posY,
                serverPlayer.posZ,
                64D));
    }
}
