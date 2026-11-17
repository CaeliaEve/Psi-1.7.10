package vazkii.psi.api.exosuit;

import net.minecraft.item.ItemStack;

/** Sensor contract consumed by Psi exosuit armor adapters. */
public interface IExosuitSensor {

    String getEventType(ItemStack stack);

    int getColor(ItemStack stack);
}
