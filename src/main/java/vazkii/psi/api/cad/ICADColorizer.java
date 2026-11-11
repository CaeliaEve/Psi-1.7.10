package vazkii.psi.api.cad;

import net.minecraft.item.ItemStack;

/** Item fallback for dynamic spell colors and contributor information. */
public interface ICADColorizer extends ICADComponent {

    int DEFAULT_SPELL_COLOR = 0xFF13C5FF;

    int getColor(ItemStack stack);

    @Override
    default EnumCADComponent getComponentType(ItemStack stack) {
        return EnumCADComponent.DYE;
    }

    String getContributorName(ItemStack stack);

    void setContributorName(ItemStack stack, String name);
}
