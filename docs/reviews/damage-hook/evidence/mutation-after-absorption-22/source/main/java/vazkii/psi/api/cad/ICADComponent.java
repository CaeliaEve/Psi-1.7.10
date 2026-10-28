package vazkii.psi.api.cad;

import net.minecraft.item.ItemStack;

public interface ICADComponent {

    EnumCADComponent getComponentType(ItemStack stack);

    int getCADStatValue(ItemStack stack, EnumCADStat stat);
}
