package vazkii.psi.common.legacy.player;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Only the implemented energy tick and synchronization lifecycle are installed. */
public final class PsiPlayerGameplay {

    private static final PsiPlayerGameplay INSTANCE = new PsiPlayerGameplay();
    private static boolean registered;

    private PsiPlayerGameplay() {}

    public static synchronized void register() {
        if (registered) return;
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
        registered = true;
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END)
            PsiEnergyRuntime.tick(PsiPlayerProperties.get(event.player), NetworkPlayerPsiSync.INSTANCE);
    }

    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent event) {
        full(event.player);
    }

    @SubscribeEvent
    public void respawn(PlayerEvent.PlayerRespawnEvent event) {
        full(event.player);
    }

    @SubscribeEvent
    public void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        full(event.player);
    }

    private static void full(EntityPlayer player) {
        if (player instanceof EntityPlayerMP) NetworkPlayerPsiSync.INSTANCE.sendFull((EntityPlayerMP) player);
    }
}
