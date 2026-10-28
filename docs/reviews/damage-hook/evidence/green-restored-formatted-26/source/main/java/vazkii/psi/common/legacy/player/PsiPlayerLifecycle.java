package vazkii.psi.common.legacy.player;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityEvent.EntityConstructing;
import net.minecraftforge.event.entity.player.PlayerEvent.Clone;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Forge's construction and clone lifecycle for player-owned Psi data. */
public final class PsiPlayerLifecycle {

    public static final PsiPlayerLifecycle INSTANCE = new PsiPlayerLifecycle();

    @SubscribeEvent
    public void clonePlayer(Clone event) {
        PsiPlayerProperties original = PsiPlayerProperties.get(event.original);
        PsiPlayerProperties current = PsiPlayerProperties.get(event.entityPlayer);
        if (current != original) current.copyFrom(original);
        current.init(event.entityPlayer, event.entityPlayer.worldObj);
    }

    private PsiPlayerLifecycle() {}

    public static void register() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    @SubscribeEvent
    public void constructing(EntityConstructing event) {
        if (event.entity instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) event.entity;
            PsiPlayerProperties.attach(player);
            PsiPlayerAttributes.register(player);
        }
    }
}
