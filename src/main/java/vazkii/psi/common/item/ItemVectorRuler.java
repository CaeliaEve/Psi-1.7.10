package vazkii.psi.common.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import vazkii.psi.api.internal.Vector3;

/** Stores two block positions and exposes their difference to the ruler selector. */
public final class ItemVectorRuler extends Item {

    public ItemVectorRuler() {
        setMaxStackSize(1);
        setUnlocalizedName("psi.vector_ruler");
        setTextureName("psi:vector_ruler");
    }

    public static Vector3 getRulerVector(EntityPlayer player) {
        if (player == null) return new Vector3();
        for (int slot = 0; slot < player.inventory.getSizeInventory(); slot++) {
            ItemStack stack = player.inventory.getStackInSlot(slot);
            if (stack != null && stack.stackSize > 0 && stack.getItem() instanceof ItemVectorRuler)
                return readVector(stack);
        }
        return new Vector3();
    }

    @Override
    public boolean onItemUse(
        ItemStack stack,
        EntityPlayer player,
        World world,
        int x,
        int y,
        int z,
        int side,
        float hitX,
        float hitY,
        float hitZ) {
        if (player.isSneaking() || !hasSource(stack)) {
            setPoint(stack, "src", x, y, z);
            removePoint(stack, "dst");
        } else {
            setPoint(stack, "dst", x, y, z);
        }
        return true;
    }

    public static Vector3 readVector(ItemStack stack) {
        NBTTagCompound tag = stack == null ? null : stack.getTagCompound();
        if (tag == null || !tag.hasKey("src", 10)) return new Vector3();
        NBTTagCompound source = tag.getCompoundTag("src");
        double sx = source.getDouble("x"), sy = source.getDouble("y"), sz = source.getDouble("z");
        if (!tag.hasKey("dst", 10)) return new Vector3(sx, sy, sz);
        NBTTagCompound destination = tag.getCompoundTag("dst");
        return new Vector3(
            destination.getDouble("x") - sx,
            destination.getDouble("y") - sy,
            destination.getDouble("z") - sz);
    }

    private static boolean hasSource(ItemStack stack) {
        return stack != null && stack.hasTagCompound() && stack.getTagCompound().hasKey("src", 10);
    }

    private static void setPoint(ItemStack stack, String key, int x, int y, int z) {
        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
        NBTTagCompound point = new NBTTagCompound();
        point.setDouble("x", x);
        point.setDouble("y", y);
        point.setDouble("z", z);
        stack.getTagCompound().setTag(key, point);
    }

    private static void removePoint(ItemStack stack, String key) {
        if (stack.hasTagCompound()) stack.getTagCompound().removeTag(key);
    }
}
