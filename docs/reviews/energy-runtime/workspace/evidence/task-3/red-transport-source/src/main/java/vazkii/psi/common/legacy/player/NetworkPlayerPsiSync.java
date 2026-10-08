package vazkii.psi.common.legacy.player;

import net.minecraft.entity.player.EntityPlayerMP;

public final class NetworkPlayerPsiSync implements PlayerPsiSync {
    public static final NetworkPlayerPsiSync INSTANCE = new NetworkPlayerPsiSync();
    private NetworkPlayerPsiSync() {}
    public void sendFull(EntityPlayerMP player) {}
    public void sendDeduction(EntityPlayerMP player, int previous, int current, int cooldown, boolean shatter) {}
    public void sendOverflow(EntityPlayerMP player, boolean overflowed) {}
}
