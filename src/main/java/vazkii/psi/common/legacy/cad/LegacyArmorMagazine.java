package vazkii.psi.common.legacy.cad;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.common.item.armor.ItemPsimetalArmor;

/** Stack-bound three-slot magazine used by the legacy Psi exosuit pieces. */
public final class LegacyArmorMagazine implements ISocketable {

    private static final int SLOTS = 3;
    private static final String SELECTED_SLOT = "selectedSlot";
    private final ItemStack armor;

    public LegacyArmorMagazine(ItemStack armor) {
        if (armor == null || !(armor.getItem() instanceof ItemPsimetalArmor)) {
            throw new IllegalArgumentException("Armor magazine requires a Psi exosuit stack");
        }
        this.armor = armor;
    }

    private NBTTagCompound dataForWrite() {
        if (!armor.hasTagCompound()) armor.setTagCompound(new NBTTagCompound());
        return armor.getTagCompound();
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
        if (!isSocketSlotAvailable(slot) || !armor.hasTagCompound()) return null;
        NBTTagCompound root = armor.getTagCompound();
        if (!root.hasKey(bulletKey(slot), 10)) return null;
        ItemStack result = ItemStack.loadItemStackFromNBT(root.getCompoundTag(bulletKey(slot)));
        return result == null || result.stackSize <= 0 ? null : result;
    }

    @Override
    public void setBulletInSocket(int slot, ItemStack bullet) {
        if (!isSocketSlotAvailable(slot)) return;
        String key = bulletKey(slot);
        if (bullet == null || bullet.stackSize <= 0 || bullet.getItem() == null) {
            if (armor.hasTagCompound()) armor.getTagCompound().removeTag(key);
            return;
        }
        dataForWrite().setTag(key, bullet.copy().writeToNBT(new NBTTagCompound()));
    }

    @Override
    public int getSelectedSlot() {
        return armor.hasTagCompound() ? armor.getTagCompound().getInteger(SELECTED_SLOT) : 0;
    }

    @Override
    public void setSelectedSlot(int slot) {
        dataForWrite().setInteger(SELECTED_SLOT, Math.max(0, Math.min(SLOTS - 1, slot)));
    }

    @Override
    public int getLastSlot() {
        return SLOTS - 1;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack bullet) {
        return isSocketSlotAvailable(slot) && ISpellAcceptor.isContainer(bullet);
    }
}
