package vazkii.psi.common.item;

import net.minecraft.item.ItemStack;

import vazkii.psi.api.exosuit.PsiArmorEvent;

public final class ItemTriggerExosuitSensor extends ItemExosuitSensor {

    public ItemTriggerExosuitSensor() {
        super("sensor_trigger");
    }

    @Override
    public String getEventType(ItemStack stack) {
        return PsiArmorEvent.DETONATE;
    }

    @Override
    public int getColor(ItemStack stack) {
        return 0xFFBC650F;
    }
}
