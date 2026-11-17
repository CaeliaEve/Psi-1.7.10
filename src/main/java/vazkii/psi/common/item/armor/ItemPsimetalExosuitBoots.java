package vazkii.psi.common.item.armor;

import net.minecraft.item.ItemStack;

import vazkii.psi.api.exosuit.PsiArmorEvent;

public final class ItemPsimetalExosuitBoots extends ItemPsimetalArmor {

    public ItemPsimetalExosuitBoots(ArmorMaterial material, int renderIndex) {
        super(material, renderIndex, 3, "psimetal_exosuit_boots");
    }

    @Override
    public String getEvent(ItemStack stack) {
        return PsiArmorEvent.JUMP;
    }
}
