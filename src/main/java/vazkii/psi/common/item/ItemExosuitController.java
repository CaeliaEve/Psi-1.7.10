package vazkii.psi.common.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/** Controller item that records the selected exosuit control slot. */
public final class ItemExosuitController extends Item {

    public static final int CONTROL_SLOT_COUNT = 4;

    public ItemExosuitController() {
        setMaxStackSize(1);
        setUnlocalizedName("psi.exosuit_controller");
        setTextureName("psi:exosuit_controller");
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (player.isSneaking()) {
            if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
            stack.getTagCompound().setInteger("selectedControlSlot", 0);
            if (world.isRemote) player.swingItem();
        }
        return stack;
    }

    public static int selectedControlSlot(ItemStack stack) {
        return stack != null && stack.hasTagCompound() ? stack.getTagCompound().getInteger("selectedControlSlot") : 0;
    }

    public static int mappedSlot(ItemStack stack, int controlSlot) {
        if (stack == null || !stack.hasTagCompound()) return 0;
        return stack.getTagCompound().getCompoundTag("controlSlots").getInteger(Integer.toString(controlSlot));
    }

    /** Controller slots go helmet to boots; vanilla's armor inventory runs boots to helmet. */
    public static ItemStack controlledArmor(ItemStack[] armorInventory, int controlSlot) {
        if (controlSlot < 0 || controlSlot >= CONTROL_SLOT_COUNT) return null;
        return armorInventory[CONTROL_SLOT_COUNT - 1 - controlSlot];
    }

    public static void setSelectedControlSlot(ItemStack stack, int controlSlot, int slot) {
        if (stack == null) return;
        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
        stack.getTagCompound().setInteger("selectedControlSlot", controlSlot);
        NBTTagCompound mappings = stack.getTagCompound().getCompoundTag("controlSlots");
        mappings.setInteger(Integer.toString(controlSlot), slot);
        stack.getTagCompound().setTag("controlSlots", mappings);
    }
}
