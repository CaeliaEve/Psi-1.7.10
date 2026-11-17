package vazkii.psi.common.item.armor;

import net.minecraft.item.ItemStack;

import vazkii.psi.api.exosuit.IExosuitSensor;
import vazkii.psi.api.exosuit.PsiArmorEvent;

public final class ItemPsimetalExosuitHelmet extends ItemPsimetalArmor {

    public ItemPsimetalExosuitHelmet(ArmorMaterial material, int renderIndex) {
        super(material, renderIndex, 0, "psimetal_exosuit_helmet");
    }

    @Override
    public String getEvent(ItemStack stack) {
        ItemStack sensor = getSensor(stack);
        return sensor != null && sensor.getItem() instanceof IExosuitSensor
            ? ((IExosuitSensor) sensor.getItem()).getEventType(sensor)
            : PsiArmorEvent.NONE;
    }

    @Override
    public int getCastCooldown(ItemStack stack) {
        return 40;
    }
}
