package vazkii.psi.common.item;

import net.minecraft.item.ItemStack;

import vazkii.psi.api.exosuit.PsiArmorEvent;

public final class ItemLightExosuitSensor extends ItemExosuitSensor {

    public ItemLightExosuitSensor() {
        super("sensor_light");
    }

    @Override
    public String getEventType(ItemStack stack) {
        return PsiArmorEvent.LOW_LIGHT;
    }

    @Override
    public int getColor(ItemStack stack) {
        return LIGHT_COLOR;
    }
}
