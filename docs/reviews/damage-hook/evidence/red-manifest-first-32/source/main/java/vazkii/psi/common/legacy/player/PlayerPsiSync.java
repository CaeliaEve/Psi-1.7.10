package vazkii.psi.common.legacy.player;

import net.minecraft.entity.player.EntityPlayerMP;

public interface PlayerPsiSync {

    void sendDeduction(EntityPlayerMP player, int previous, int current, int cooldown, boolean shatter);

    void sendOverflow(EntityPlayerMP player, boolean overflowed);
}
