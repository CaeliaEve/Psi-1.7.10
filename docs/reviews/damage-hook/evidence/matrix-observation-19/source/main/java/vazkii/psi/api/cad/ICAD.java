package vazkii.psi.api.cad;

import net.minecraft.item.ItemStack;

/** Legacy CAD component/stat/battery contract. Spell, memory and magazine capabilities are not yet ported. */
public interface ICAD {

    void setCADComponent(ItemStack cad, ItemStack component);

    ItemStack getComponentInSlot(ItemStack cad, EnumCADComponent slot);

    int getStatValue(ItemStack cad, EnumCADStat stat);

    int getStoredPsi(ItemStack cad);

    void regenPsi(ItemStack cad, int psi);

    int consumePsi(ItemStack cad, int psi);
}
