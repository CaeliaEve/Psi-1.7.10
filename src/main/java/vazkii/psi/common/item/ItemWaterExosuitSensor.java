package vazkii.psi.common.item;

import net.minecraft.item.ItemStack;

import vazkii.psi.api.exosuit.PsiArmorEvent;

public final class ItemWaterExosuitSensor extends ItemExosuitSensor {

    public ItemWaterExosuitSensor() {
        super("sensor_water");
    }

    @Override
    public String getEventType(ItemStack stack) {
        return PsiArmorEvent.UNDERWATER;
    }

    @Override
    public int getColor(ItemStack stack) {
        return UNDERWATER_COLOR;
    }
}
