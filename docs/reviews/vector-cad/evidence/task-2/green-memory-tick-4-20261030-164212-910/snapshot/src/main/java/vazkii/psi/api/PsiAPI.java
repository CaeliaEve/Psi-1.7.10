package vazkii.psi.api;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import vazkii.psi.api.cad.ICAD;

/** Player CAD queries preserve the unique inventory stack's identity. */
public final class PsiAPI {

    private PsiAPI() {}

    public static ItemStack getPlayerCAD(EntityPlayer player) {
        int slot = getPlayerCADSlot(player);
        return slot == -1 ? null : player.inventory.getStackInSlot(slot);
    }

    public static int getPlayerCADSlot(EntityPlayer player) {
        if (player == null) return -1;
        int slot = -1;
        for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
            ItemStack stack = player.inventory.getStackInSlot(i);
            if (stack != null && stack.stackSize > 0 && stack.getItem() instanceof ICAD) {
                if (slot != -1) return -1;
                slot = i;
            }
        }
        return slot;
    }

    public static boolean canCADBeUpdated(EntityPlayer player) {
        if (player == null) return false;
        if (player.openContainer == null) return true;
        return getPlayerCADSlot(player) < 9;
    }
}
