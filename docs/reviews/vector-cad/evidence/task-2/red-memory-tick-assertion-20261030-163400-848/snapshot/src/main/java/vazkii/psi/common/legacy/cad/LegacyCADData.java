package vazkii.psi.common.legacy.cad;

import net.minecraft.item.ItemStack;

import vazkii.psi.api.cad.ICADData;
import vazkii.psi.api.internal.Vector3;

public final class LegacyCADData implements ICADData {

    public LegacyCADData(ItemStack cad) {}

    @Override
    public int getTime() {
        return 0;
    }

    @Override
    public void setTime(int time) {}

    @Override
    public int getBattery() {
        return 0;
    }

    @Override
    public void setBattery(int battery) {}

    @Override
    public Vector3 getSavedVector(int memorySlot) {
        return Vector3.zero.copy();
    }

    @Override
    public void setSavedVector(int memorySlot, Vector3 value) {}
}
