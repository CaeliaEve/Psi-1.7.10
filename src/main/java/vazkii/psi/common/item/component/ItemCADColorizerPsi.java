package vazkii.psi.common.item.component;

import java.awt.Color;
import java.util.Locale;

import net.minecraft.item.ItemStack;

import vazkii.psi.Psi;
import vazkii.psi.common.core.handler.PsiColorHelper;
import vazkii.psi.common.core.handler.ContributorSpellCircleHandler;

public final class ItemCADColorizerPsi extends ItemCADColorizer {

    public ItemCADColorizerPsi() {
        super(0, "dye_cannister_special_psi", false);
    }

    @Override
    public int getColor(ItemStack stack) {
        String name = getContributorName(stack).toLowerCase(Locale.ROOT);
        if (!name.isEmpty() && ContributorSpellCircleHandler.isContributor(name)) {
            return PsiColorHelper.slide(ContributorSpellCircleHandler.getColors(name), 0.0125F);
        }
        float time = Psi.proxy.colorizerTime();
        float w = (float) (Math.sin(time * 0.4) * 0.5 + 0.5) * 0.1F;
        float r = (float) (Math.sin(time * 0.1) * 0.5 + 0.5) * 0.5F + 0.25F + w;
        float g = 0.5F + w;
        return new Color((int) (r * 255), (int) (g * 255), 255).getRGB();
    }
}
