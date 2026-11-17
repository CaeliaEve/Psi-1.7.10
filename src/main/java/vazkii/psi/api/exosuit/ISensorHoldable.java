package vazkii.psi.api.exosuit;

import net.minecraft.item.ItemStack;

/** Optional armor contract for holding a socketed sensor. */
public interface ISensorHoldable {

    ItemStack getSensor(ItemStack armor);

    void setSensor(ItemStack armor, ItemStack sensor);
}
