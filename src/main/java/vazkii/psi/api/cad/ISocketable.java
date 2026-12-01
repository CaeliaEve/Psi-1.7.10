package vazkii.psi.api.cad;

import net.minecraft.item.ItemStack;

import vazkii.psi.common.item.armor.ItemPsimetalArmor;
import vazkii.psi.common.item.tool.IPsimetalTool;
import vazkii.psi.common.legacy.cad.LegacyArmorMagazine;
import vazkii.psi.common.legacy.cad.LegacyCADMagazine;

/** Legacy contract for equipment stacks that store selectable spell bullets. */
public interface ISocketable {

    int MAX_ASSEMBLER_SLOTS = 12;

    static boolean isSocketable(ItemStack stack) {
        return stack != null && stack.stackSize > 0
            && (stack.getItem() instanceof ICAD || stack.getItem() instanceof ItemPsimetalArmor
                || stack.getItem() instanceof IPsimetalTool);
    }

    static ISocketable socketable(ItemStack stack) {
        if (!isSocketable(stack)) throw new IllegalArgumentException("Item stack has no socketable magazine");
        return stack.getItem() instanceof ICAD ? new LegacyCADMagazine(stack) : new LegacyArmorMagazine(stack);
    }

    boolean isSocketSlotAvailable(int slot);

    ItemStack getBulletInSocket(int slot);

    void setBulletInSocket(int slot, ItemStack bullet);

    int getSelectedSlot();

    void setSelectedSlot(int slot);

    int getLastSlot();

    default ItemStack getSelectedBullet() {
        return getBulletInSocket(getSelectedSlot());
    }

    boolean isItemValid(int slot, ItemStack bullet);
}
