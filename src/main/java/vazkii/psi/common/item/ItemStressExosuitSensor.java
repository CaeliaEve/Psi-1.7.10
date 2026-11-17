package vazkii.psi.common.item;

import net.minecraft.item.ItemStack;

import vazkii.psi.api.exosuit.PsiArmorEvent;

public final class ItemStressExosuitSensor extends ItemExosuitSensor {

    public ItemStressExosuitSensor() {
        super("sensor_stress");
    }

    @Override
    public String getEventType(ItemStack stack) {
        return PsiArmorEvent.LOW_HP;
    }

    @Override
    public int getColor(ItemStack stack) {
        return LOW_HEALTH_COLOR;
    }
}
