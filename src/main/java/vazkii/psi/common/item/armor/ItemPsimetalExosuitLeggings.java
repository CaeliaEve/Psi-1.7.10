package vazkii.psi.common.item.armor;

import net.minecraft.item.ItemStack;

import vazkii.psi.api.exosuit.PsiArmorEvent;

public final class ItemPsimetalExosuitLeggings extends ItemPsimetalArmor {

    public ItemPsimetalExosuitLeggings(ArmorMaterial material, int renderIndex) {
        super(material, renderIndex, 2, "psimetal_exosuit_leggings");
    }

    @Override
    public String getEvent(ItemStack stack) {
        return PsiArmorEvent.TICK;
    }

    @Override
    public int getCastCooldown(ItemStack stack) {
        return 0;
    }

    @Override
    public float getCastVolume() {
        return 0F;
    }
}
