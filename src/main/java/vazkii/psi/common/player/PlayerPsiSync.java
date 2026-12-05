package vazkii.psi.common.player;

import net.minecraft.entity.player.EntityPlayerMP;

public interface PlayerPsiSync {

    void sendDeduction(EntityPlayerMP player, int previous, int current, int cooldown, boolean shatter);

    void sendOverflow(EntityPlayerMP player, boolean overflowed);
}
