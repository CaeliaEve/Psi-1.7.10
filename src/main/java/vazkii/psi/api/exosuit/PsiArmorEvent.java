package vazkii.psi.api.exosuit;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import vazkii.psi.common.item.armor.ItemPsimetalArmor;

/** Stable event identifiers shared by legacy sensor items and armor adapters. */
public final class PsiArmorEvent {

    public static final String NONE = "none";
    public static final String LOW_LIGHT = "low_light";
    public static final String UNDERWATER = "underwater";
    public static final String ON_FIRE = "on_fire";
    public static final String LOW_HP = "low_hp";
    public static final String DETONATE = "detonate";
    public static final String DAMAGE = "damage";
    public static final String TICK = "tick";
    public static final String JUMP = "jump";

    public final EntityPlayer player;
    public final String type;
    public final double damage;
    public final EntityLivingBase attacker;

    private static boolean posting;

    public PsiArmorEvent(EntityPlayer player, String type) {
        this(player, type, 0D, null);
    }

    public PsiArmorEvent(EntityPlayer player, String type, double damage, EntityLivingBase attacker) {
        this.player = player;
        this.type = type;
        this.damage = damage;
        this.attacker = attacker;
    }

    /** Dispatches one authoritative armor event to the player's equipped Psi armor. */
    public static void post(PsiArmorEvent event) {
        if (event == null || event.player == null || posting) return;
        try {
            posting = true;
            for (ItemStack stack : event.player.inventory.armorInventory) {
                if (stack != null && stack.getItem() instanceof ItemPsimetalArmor) {
                    ((ItemPsimetalArmor) stack.getItem()).onPsiEvent(stack, event.player, event);
                }
            }
        } finally {
            posting = false;
        }
    }

    /** Minimal legacy event bridge used by serverbound trigger packets. */
    public static void postJump(EntityPlayer player) {
        post(new PsiArmorEvent(player, JUMP));
    }
}
