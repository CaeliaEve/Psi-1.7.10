package vazkii.psi.common.legacy.player;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.common.IExtendedEntityProperties;

/** Bridges native player mitigation to the established energy runtime without changing ownership. */
public final class PsiDamageHook {

    private PsiDamageHook() {}

    public static void onPlayerDamage(EntityPlayer player, float amount) {
        IExtendedEntityProperties registered = player.getExtendedProperties(PsiPlayerProperties.KEY);
        if (!(registered instanceof PsiPlayerProperties)) return;
        PsiPlayerProperties properties = (PsiPlayerProperties) registered;
        if (properties.boundPlayer() != player) return;
        PsiEnergyRuntime.damage(properties, amount, NetworkPlayerPsiSync.INSTANCE);
    }
}
