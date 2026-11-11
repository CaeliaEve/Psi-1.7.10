package vazkii.psi.common.item.component;

import java.awt.Color;

import net.minecraft.item.ItemStack;

import vazkii.psi.Psi;

public final class ItemCADColorizerRainbow extends ItemCADColorizer {

    public ItemCADColorizerRainbow() {
        super(0, "dye_cannister_special_rainbow", false);
    }

    @Override
    public int getColor(ItemStack stack) {
        return Color.HSBtoRGB(Psi.proxy.colorizerTime() * 0.005F, 1F, 1F);
    }
}
