package vazkii.psi.common.legacy.cad;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.common.item.armor.ItemPsimetalArmor;
import vazkii.psi.common.item.tool.IPsimetalTool;

/** Stack-bound three-slot magazine used by Psimetal tools and exosuit pieces. */
public final class LegacyArmorMagazine implements ISocketable {

    private static final int SLOTS = 3;
    private static final String SELECTED_SLOT = "selectedSlot";
    private final ItemStack equipment;

    public LegacyArmorMagazine(ItemStack equipment) {
        if (equipment == null || !(equipment.getItem() instanceof ItemPsimetalArmor
            || equipment.getItem() instanceof IPsimetalTool)) {
            throw new IllegalArgumentException("Psimetal magazine requires a tool or exosuit stack");
        }
        this.equipment = equipment;
    }

    private NBTTagCompound dataForWrite() {
        if (!equipment.hasTagCompound()) equipment.setTagCompound(new NBTTagCompound());
        return equipment.getTagCompound();
    }

    private static String bulletKey(int slot) {
        return "bullet" + slot;
    }

    @Override
    public boolean isSocketSlotAvailable(int slot) {
        return slot >= 0 && slot < SLOTS;
    }

    @Override
    public ItemStack getBulletInSocket(int slot) {
        if (!isSocketSlotAvailable(slot) || !equipment.hasTagCompound()) return null;
        NBTTagCompound root = equipment.getTagCompound();
        if (!root.hasKey(bulletKey(slot), 10)) return null;
        ItemStack result = ItemStack.loadItemStackFromNBT(root.getCompoundTag(bulletKey(slot)));
        return result == null || result.stackSize <= 0 ? null : result;
    }

    @Override
    public void setBulletInSocket(int slot, ItemStack bullet) {
        if (!isSocketSlotAvailable(slot)) return;
        String key = bulletKey(slot);
        if (bullet == null || bullet.stackSize <= 0 || bullet.getItem() == null) {
            if (equipment.hasTagCompound()) equipment.getTagCompound().removeTag(key);
            return;
        }
        if (isItemValid(slot, bullet)) dataForWrite().setTag(key, bullet.copy().writeToNBT(new NBTTagCompound()));
    }

    @Override
    public int getSelectedSlot() {
        return equipment.hasTagCompound() ? equipment.getTagCompound().getInteger(SELECTED_SLOT) : 0;
    }

    @Override
    public void setSelectedSlot(int slot) {
        int selected = Math.max(0, Math.min(SLOTS - 1, slot));
        if (selected == getSelectedSlot()) return;
        dataForWrite().setInteger(SELECTED_SLOT, selected);
        if (equipment.getItem() instanceof ItemPsimetalArmor) ItemPsimetalArmor.resetCastCount(equipment);
    }

    @Override
    public int getLastSlot() {
        return SLOTS - 1;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack bullet) {
        return isSocketSlotAvailable(slot) && !ISocketable.isSocketable(bullet) && ISpellAcceptor.isContainer(bullet)
            && !ISpellAcceptor.acceptor(bullet).isCADOnlyContainer();
    }
}
