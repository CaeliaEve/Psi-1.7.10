package vazkii.psi.common.legacy.player;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;

import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.api.cad.RegenPsiEvent;

/** Applies source-ordered energy changes to the bound player, unique CAD, Forge events and server snapshot. */
public final class PsiEnergyRuntime {

    private PsiEnergyRuntime() {}

    public static void tick(PsiPlayerProperties properties, PlayerPsiSync sync) {
        EntityPlayer player = properties.boundPlayer();
        if (player == null) return;
        properties.energyView()
            .beginTick(
                properties.state()
                    .availablePsi());
        try {
            tickEnergy(properties, player, sync);
        } finally {
            properties.energyView()
                .endTick();
        }
    }

    private static void tickEnergy(PsiPlayerProperties properties, EntityPlayer player, PlayerPsiSync sync) {
        PlayerPsiState state = properties.state();
        int max = properties.getTotalPsi();
        state.availablePsi(Math.min(max, state.availablePsi()));
        ItemStack stack = PsiAPI.getPlayerCAD(player);
        ICAD cad = stack == null ? null : (ICAD) stack.getItem();
        if (cad != null && cad.getStatValue(stack, EnumCADStat.OVERFLOW) == -1) {
            state.availablePsi(max);
            return;
        }
        RegenPsiEvent event = new RegenPsiEvent(player, properties, stack);
        if (MinecraftForge.EVENT_BUS.post(event)) return;
        if (cad != null) cad.regenPsi(stack, event.getCadRegen());
        boolean anyChange = state.availablePsi() != max && event.getPlayerRegen() > 0;
        int previous = state.availablePsi();
        state.availablePsi(Math.min(max, state.availablePsi() + event.getPlayerRegen()));
        if (state.overflowed() && event.willHealOverflow()) {
            anyChange = true;
            state.overflowed(false);
        }
        if (state.regenCooldown() != event.getRegenCooldown()) anyChange = true;
        state.regenCooldown(event.getRegenCooldown());
        if (anyChange) {
            if (!player.worldObj.isRemote && player instanceof EntityPlayerMP) sync
                .sendDeduction((EntityPlayerMP) player, previous, state.availablePsi(), state.regenCooldown(), false);
            properties.save();
        }
    }

    public static void deduct(PsiPlayerProperties properties, int amount, int cooldown, boolean syncRequested,
        boolean shatter, boolean loopcasting, PlayerPsiSync sync) {
        PlayerPsiState state = properties.state();
        int previous = state.availablePsi();
        EntityPlayer player = properties.boundPlayer();
        if (player == null) return;
        ItemStack stack = PsiAPI.getPlayerCAD(player);
        ICAD cad = stack == null ? null : (ICAD) stack.getItem();
        int stored = cad == null ? 0 : cad.getStoredPsi(stack);
        if (cad != null && stored == -1) return;
        PsiEnergyDeduction.Result payment = PsiEnergyDeduction.prepare(
            state,
            amount,
            cooldown,
            stored,
            cad == null ? null : requested -> cad.consumePsi(stack, requested),
            loopcasting,
            shatter);
        if (payment.becameOverflowed()) {
            if (!player.worldObj.isRemote) player.attackEntityFrom(
                new net.minecraft.util.DamageSource("psi_overload").setDamageBypassesArmor()
                    .setDamageIsAbsolute(),
                payment.overflowDamage());
            state.overflowed(true);
            if (syncRequested && !player.worldObj.isRemote && player instanceof EntityPlayerMP)
                sync.sendOverflow((EntityPlayerMP) player, true);
        }
        if (syncRequested && !player.worldObj.isRemote && player instanceof EntityPlayerMP)
            sync.sendDeduction((EntityPlayerMP) player, previous, state.availablePsi(), state.regenCooldown(), shatter);
        properties.save();
    }

    public static void damage(PsiPlayerProperties properties, float amount, PlayerPsiSync sync) {
        int deduction = PsiEnergyDeduction.damageDeduction(
            properties.getTotalPsi(),
            properties.state()
                .availablePsi(),
            amount);
        if (deduction > 0) deduct(properties, deduction, 20, false, true, false, sync);
    }
}

