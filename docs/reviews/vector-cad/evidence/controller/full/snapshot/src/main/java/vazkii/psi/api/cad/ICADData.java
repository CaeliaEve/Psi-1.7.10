package vazkii.psi.api.cad;

import vazkii.psi.api.internal.Vector3;

public interface ICADData {

    int getTime();

    void setTime(int time);

    int getBattery();

    void setBattery(int battery);

    Vector3 getSavedVector(int memorySlot);

    void setSavedVector(int memorySlot, Vector3 value);
}
