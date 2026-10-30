package vazkii.psi.common.legacy.cad;

import java.util.Objects;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import vazkii.psi.api.cad.ICADData;
import vazkii.psi.api.internal.Vector3;

public final class LegacyCADData implements ICADData {

    private static final String TIME = "time";
    private static final String BATTERY = "storedPsi";
    private static final String VECTOR = "storedVector";
    private final ItemStack cad;

    public LegacyCADData(ItemStack cad) {
        this.cad = Objects.requireNonNull(cad, "cad");
    }

    private static void checkSlot(int memorySlot) {
        if (memorySlot < 0) throw new IndexOutOfBoundsException("memorySlot: " + memorySlot);
    }

    private NBTTagCompound dataForWrite() {
        if (!cad.hasTagCompound()) cad.setTagCompound(new NBTTagCompound());
        return cad.getTagCompound();
    }

    @Override
    public int getTime() {
        return cad.hasTagCompound() ? cad.getTagCompound()
            .getInteger(TIME) : 0;
    }

    @Override
    public void setTime(int time) {
        if (getTime() != time) dataForWrite().setInteger(TIME, time);
    }

    @Override
    public int getBattery() {
        return cad.hasTagCompound() ? cad.getTagCompound()
            .getInteger(BATTERY) : 0;
    }

    @Override
    public void setBattery(int battery) {
        if (getBattery() != battery) dataForWrite().setInteger(BATTERY, battery);
    }

    @Override
    public Vector3 getSavedVector(int memorySlot) {
        checkSlot(memorySlot);
        if (!cad.hasTagCompound()) return Vector3.zero.copy();
        NBTTagCompound root = cad.getTagCompound();
        String key = VECTOR + memorySlot;
        if (!root.hasKey(key, 10)) return Vector3.zero.copy();
        NBTTagCompound value = root.getCompoundTag(key);
        return new Vector3(value.getDouble("x"), value.getDouble("y"), value.getDouble("z"));
    }

    @Override
    public void setSavedVector(int memorySlot, Vector3 value) {
        checkSlot(memorySlot);
        Objects.requireNonNull(value, "value");
        NBTTagCompound stored = new NBTTagCompound();
        stored.setDouble("x", value.x);
        stored.setDouble("y", value.y);
        stored.setDouble("z", value.z);
        dataForWrite().setTag(VECTOR + memorySlot, stored);
    }
}
