package vazkii.psi.common.legacy.player;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.ICAD;

/** Source-ordered CAD clock, energy tick and synchronization lifecycle. */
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
        if (event.player == null) return;
        PsiPlayerProperties data = PsiPlayerProperties.get(event.player);
        if (event.phase == TickEvent.Phase.START) {
            data.sampleMotionPosition();
            return;
        }
        if (event.phase != TickEvent.Phase.END) return;
        if (!event.player.worldObj.isRemote) data.tickCADProgrammingCooldown();
        ItemStack cad = PsiAPI.getPlayerCAD(event.player);
        if (cad != null && PsiAPI.canCADBeUpdated(event.player)) {
            ((ICAD) cad.getItem()).incrementTime(cad);
        }
        PsiEnergyRuntime.tick(data, NetworkPlayerPsiSync.INSTANCE);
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
        PsiPlayerProperties.get(event.player)
            .clearMotionHistory();
        full(event.player);
    }

    private static void full(EntityPlayer player) {
        if (player instanceof EntityPlayerMP) NetworkPlayerPsiSync.INSTANCE.sendFull((EntityPlayerMP) player);
    }
}
