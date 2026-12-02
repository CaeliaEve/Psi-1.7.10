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
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.spell.SpellContext;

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
        if (!event.player.worldObj.isRemote) {
            data.tickCADProgrammingCooldown();
            data.tickEidos();
        } else {
            data.tickEidosDisplay();
        }
        ItemStack cad = PsiAPI.getPlayerCAD(event.player);
        if (cad != null && PsiAPI.canCADBeUpdated(event.player)) {
            ((ICAD) cad.getItem()).incrementTime(cad);
        }
        PsiEnergyRuntime.tick(data, NetworkPlayerPsiSync.INSTANCE);
        tickLoopcast(event.player, data);
    }

    /** Runs one held-loopcast state machine tick on both sides; the server remains authoritative. */
    private void tickLoopcast(EntityPlayer player, PsiPlayerProperties data) {
        if (data.loopcasting()) {
            if (data.state().overflowed()) {
                stopLoopcast(player, data);
                return;
            }

            int hand = data.loopcastHand();
            ItemStack held = player.inventory.currentItem == hand ? player.inventory.getCurrentItem() : null;
            if (held == null || held.stackSize <= 0 || !ISocketable.isSocketable(held)) {
                stopLoopcast(player, data);
                return;
            }

            ISocketable socketable = ISocketable.socketable(held);
            ItemStack previous = data.loopcastSnapshot();
            if (previous != null) {
                if (previous.getItem() != held.getItem()) {
                    stopLoopcast(player, data);
                    return;
                }
                ISocketable previousSocket = ISocketable.socketable(previous);
                if (previousSocket.getSelectedSlot() != socketable.getSelectedSlot()) {
                    stopLoopcast(player, data);
                    return;
                }
                ItemStack oldBullet = previousSocket.getSelectedBullet();
                ItemStack newBullet = socketable.getSelectedBullet();
                if (!ItemStack.areItemStacksEqual(oldBullet, newBullet)) {
                    stopLoopcast(player, data);
                    return;
                }
            }
            data.setLoopcastSnapshot(held);

            if (data.loopcastTime() > 0 && data.loopcastTime() % 5 == 0) {
                ItemStack bullet = socketable.getSelectedBullet();
                if (!ISpellAcceptor.hasSpell(bullet)) {
                    stopLoopcast(player, data);
                    return;
                }
                ISpellAcceptor acceptor = ISpellAcceptor.acceptor(bullet);
                SpellDocument spell = acceptor.getSpell();
                if (spell == null) {
                    stopLoopcast(player, data);
                    return;
                }
                SpellContext context = new SpellContext().setPlayer(player).setSpell(spell);
                context.loopcastIndex = data.loopcastAmount() + 1;
                if (!context.isValid() || !context.cspell.metadata().evaluateAgainst(held)) {
                    stopLoopcast(player, data);
                    return;
                }

                int cost = ItemCAD.getRealCost(held, bullet, context.cspell.metadata().cost());
                if (cost > 0) {
                    PsiEnergyRuntime.deduct(
                        data,
                        cost,
                        0,
                        true,
                        false,
                        true,
                        NetworkPlayerPsiSync.INSTANCE);
                    if (data.state().overflowed()) {
                        stopLoopcast(player, data);
                        return;
                    }
                }

                boolean continueLoop = player.worldObj.isRemote
                    ? acceptor.predictLoopcastSpell(context)
                    : acceptor.loopcastSpell(context);
                if (!continueLoop) {
                    stopLoopcast(player, data);
                    return;
                }
                if (!player.worldObj.isRemote) player.worldObj.playSoundAtEntity(player, "psi:loopcast", 0.5F, 1F);
                data.incrementLoopcastAmount();
            }
            data.advanceLoopcastTime();
        } else {
            data.tickLoopcastFade();
        }
    }

    private void stopLoopcast(EntityPlayer player, PsiPlayerProperties data) {
        if (!data.loopcasting()) return;
        data.setLoopcastState(false, 0);
        if (!player.worldObj.isRemote && player instanceof EntityPlayerMP) {
            NetworkPlayerPsiSync.INSTANCE.sendLoopcast(player, false, 0);
        }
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
        PsiPlayerProperties data = PsiPlayerProperties.get(event.player);
        data.clearMotionHistory();
        data.clearEidosHistory();
        data.state().eidosAnchorTime(0);
        if (data.loopcasting()) {
            data.setLoopcastState(false, 0);
            if (!event.player.worldObj.isRemote && event.player instanceof EntityPlayerMP)
                NetworkPlayerPsiSync.INSTANCE.sendLoopcast(event.player, false, 0);
        }
        full(event.player);
    }

    private static void full(EntityPlayer player) {
        if (player instanceof EntityPlayerMP) NetworkPlayerPsiSync.INSTANCE.sendFull((EntityPlayerMP) player);
    }
}
