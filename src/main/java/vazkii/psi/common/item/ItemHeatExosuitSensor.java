package vazkii.psi.common.item;

import net.minecraft.item.ItemStack;

import vazkii.psi.api.exosuit.PsiArmorEvent;

public final class ItemHeatExosuitSensor extends ItemExosuitSensor {

    public ItemHeatExosuitSensor() {
        super("sensor_heat");
    }

    @Override
    public String getEventType(ItemStack stack) {
        return PsiArmorEvent.ON_FIRE;
    }

    @Override
    public int getColor(ItemStack stack) {
        return FIRE_COLOR;
    }
}
