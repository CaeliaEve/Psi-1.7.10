package vazkii.psi.common.legacy.cad;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.spell.ISpellAcceptor;

/** Stack-bound adapter for the legacy bulletN and selectedSlot CAD tags. */
public final class LegacyCADMagazine implements ISocketable {

    private static final String BULLET = "bullet";
    private static final String SELECTED_SLOT = "selectedSlot";
    private final ItemStack cad;

    public LegacyCADMagazine(ItemStack cad) {
        if (!ISocketable.isSocketable(cad)) throw new IllegalArgumentException("CAD magazine requires a non-empty CAD");
        this.cad = cad;
    }

    private int capacity() {
        int capacity = ((ICAD) cad.getItem()).getStatValue(cad, EnumCADStat.SOCKETS);
        return capacity == -1 || capacity > MAX_ASSEMBLER_SLOTS ? MAX_ASSEMBLER_SLOTS : capacity;
    }

    private NBTTagCompound dataForWrite() {
        if (!cad.hasTagCompound()) cad.setTagCompound(new NBTTagCompound());
        return cad.getTagCompound();
    }

    private static String bulletKey(int slot) {
        return BULLET + slot;
    }

    @Override
    public boolean isSocketSlotAvailable(int slot) {
        return slot >= 0 && slot < capacity();
    }

    @Override
    public ItemStack getBulletInSocket(int slot) {
        if (!isSocketSlotAvailable(slot) || !cad.hasTagCompound()) return null;
        NBTTagCompound root = cad.getTagCompound();
        String key = bulletKey(slot);
        if (!root.hasKey(key, 10)) return null;
        NBTTagCompound stored = (NBTTagCompound) root.getCompoundTag(key)
            .copy();
        ItemStack bullet = ItemStack.loadItemStackFromNBT(stored);
        return bullet == null || bullet.stackSize <= 0 ? null : bullet;
    }

    @Override
    public void setBulletInSocket(int slot, ItemStack bullet) {
        if (!isSocketSlotAvailable(slot)) return;
        String key = bulletKey(slot);
        if (bullet == null || bullet.stackSize <= 0 || bullet.getItem() == null) {
            if (cad.hasTagCompound()) cad.getTagCompound()
                .removeTag(key);
            return;
        }
        NBTTagCompound stored = bullet.copy()
            .writeToNBT(new NBTTagCompound());
        dataForWrite().setTag(key, stored);
    }

    @Override
    public int getSelectedSlot() {
        return cad.hasTagCompound() ? cad.getTagCompound()
            .getInteger(SELECTED_SLOT) : 0;
    }

    @Override
    public void setSelectedSlot(int slot) {
        dataForWrite().setInteger(SELECTED_SLOT, slot);
    }

    @Override
    public int getLastSlot() {
        return capacity() - 1;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack bullet) {
        return isSocketSlotAvailable(slot) && ISpellAcceptor.isContainer(bullet);
    }
}
