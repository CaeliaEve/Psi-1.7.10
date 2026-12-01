package vazkii.psi.common.core.handler;

import java.util.Map;
import java.util.WeakHashMap;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import vazkii.psi.api.exosuit.PsiArmorEvent;

/** Forge 1.7.10 event bridge for Psi exosuit armor and sensor triggers. */
public final class PsiArmorLifecycle {

    private static final PsiArmorLifecycle INSTANCE = new PsiArmorLifecycle();
    private final Map<EntityPlayer, SensorState> states = new WeakHashMap<>();
    private boolean registered;

    private PsiArmorLifecycle() {}

    public static synchronized void register() {
        if (INSTANCE.registered) return;
        MinecraftForge.EVENT_BUS.register(INSTANCE);
        FMLCommonHandler.instance().bus().register(INSTANCE);
        INSTANCE.registered = true;
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (player == null || player.worldObj.isRemote || event.phase != TickEvent.Phase.END) return;
        PsiArmorEvent.post(new PsiArmorEvent(player, PsiArmorEvent.TICK));
        SensorState state = states.get(player);
        if (state == null) {
            state = new SensorState();
            states.put(player, state);
        }
        boolean lowLight = player.worldObj.getBlockLightValue(
            MathHelper.floor_double(player.posX),
            MathHelper.clamp_int(MathHelper.floor_double(player.posY), 0, 255),
            MathHelper.floor_double(player.posZ)) <= 7;
        boolean underwater = player.isInsideOfMaterial(net.minecraft.block.material.Material.water);
        boolean lowHp = player.getHealth() <= 6F;
        if (state.initialized) {
            if (!state.lowLight && lowLight) PsiArmorEvent.post(new PsiArmorEvent(player, PsiArmorEvent.LOW_LIGHT));
            if (!state.underwater && underwater) PsiArmorEvent.post(new PsiArmorEvent(player, PsiArmorEvent.UNDERWATER));
            if (!state.lowHp && lowHp) PsiArmorEvent.post(new PsiArmorEvent(player, PsiArmorEvent.LOW_HP));
        }
        state.initialized = true;
        state.lowLight = lowLight;
        state.underwater = underwater;
        state.lowHp = lowHp;
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent event) {
        if (!(event.entityLiving instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.entityLiving;
        if (player.worldObj.isRemote) return;
        EntityLivingBase attacker = event.source == null ? null
            : event.source.getEntity() instanceof EntityLivingBase ? (EntityLivingBase) event.source.getEntity() : null;
        PsiArmorEvent.post(new PsiArmorEvent(player, PsiArmorEvent.DAMAGE, event.ammount, attacker));
        DamageSource source = event.source;
        if (source != null && source.isFireDamage()) PsiArmorEvent.post(new PsiArmorEvent(player, PsiArmorEvent.ON_FIRE));
    }

    private static final class SensorState {
        private boolean initialized;
        private boolean lowLight;
        private boolean underwater;
        private boolean lowHp;
    }
}
