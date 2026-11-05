package vazkii.psi.api.cad;

import net.minecraft.item.ItemStack;

import vazkii.psi.api.internal.Vector3;

/**
 * Legacy CAD component, stat, battery, time and vector-memory contract. Bullet magazines are exposed separately through
 * {@link ISocketable}; a CAD's spell acceptor programs its selected bullet rather than storing a root spell.
 */
public interface ICAD {

    void setCADComponent(ItemStack cad, ItemStack component);

    ItemStack getComponentInSlot(ItemStack cad, EnumCADComponent slot);

    int getStatValue(ItemStack cad, EnumCADStat stat);

    int getStoredPsi(ItemStack cad);

    void regenPsi(ItemStack cad, int psi);

    int consumePsi(ItemStack cad, int psi);

    int getTime(ItemStack stack);

    void incrementTime(ItemStack stack);

    int getMemorySize(ItemStack stack);

    void setStoredVector(ItemStack stack, int memorySlot, Vector3 value);

    Vector3 getStoredVector(ItemStack stack, int memorySlot);
}
