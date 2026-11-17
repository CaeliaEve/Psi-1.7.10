package vazkii.psi.common.item.armor;

import net.minecraft.item.ItemStack;

import vazkii.psi.api.exosuit.PsiArmorEvent;

public final class ItemPsimetalExosuitChestplate extends ItemPsimetalArmor {

    public ItemPsimetalExosuitChestplate(ArmorMaterial material, int renderIndex) {
        super(material, renderIndex, 1, "psimetal_exosuit_chestplate");
    }

    @Override
    public String getEvent(ItemStack stack) {
        return PsiArmorEvent.DAMAGE;
    }
}
