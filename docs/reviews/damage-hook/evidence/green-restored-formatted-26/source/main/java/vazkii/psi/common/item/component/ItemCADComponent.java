package vazkii.psi.common.item.component;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.ICADComponent;

/** A static CAD component; data is resolved through CADComponentLookup. */
public final class ItemCADComponent extends Item implements ICADComponent {

    private final EnumCADComponent type;

    public ItemCADComponent(EnumCADComponent type) {
        this.type = type;
        setMaxStackSize(1);
    }

    public EnumCADComponent getComponentType(ItemStack stack) {
        return type;
    }

    public int getCADStatValue(ItemStack stack, EnumCADStat stat) {
        return 0;
    }
}
