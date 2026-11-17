package vazkii.psi.common.legacy.player;

import net.minecraft.nbt.NBTTagCompound;

import vazkii.psi.api.internal.Vector3;

/** Isolated persisted player energy, without player or world side effects. */
public final class PlayerPsiState {

    private int availablePsi;
    private int regenCooldown;
    private boolean overflowed;

    private NBTTagCompound root = new NBTTagCompound();
    private NBTTagCompound customData;
    private double eidosAnchorX;
    private double eidosAnchorY;
    private double eidosAnchorZ;
    private double eidosAnchorPitch;
    private double eidosAnchorYaw;
    private int eidosAnchorTime;

    public void read(NBTTagCompound tag) {
        root = (NBTTagCompound) tag.copy();
        availablePsi = root.getInteger("availablePsi");
        regenCooldown = root.getInteger("regenCd");
        overflowed = root.getBoolean("overflowed");
        eidosAnchorX = root.getDouble("eidosAnchorX");
        eidosAnchorY = root.getDouble("eidosAnchorY");
        eidosAnchorZ = root.getDouble("eidosAnchorZ");
        eidosAnchorPitch = root.getDouble("eidosAnchorPitch");
        eidosAnchorYaw = root.getDouble("eidosAnchorYaw");
        eidosAnchorTime = root.getInteger("eidosAnchorTime");
        customData = (NBTTagCompound) root.getCompoundTag("customData")
            .copy();
    }

    public NBTTagCompound write() {
        NBTTagCompound result = (NBTTagCompound) root.copy();
        result.setInteger("availablePsi", availablePsi);
        result.setInteger("regenCd", regenCooldown);
        result.setBoolean("overflowed", overflowed);
        result.setDouble("eidosAnchorX", eidosAnchorX);
        result.setDouble("eidosAnchorY", eidosAnchorY);
        result.setDouble("eidosAnchorZ", eidosAnchorZ);
        result.setDouble("eidosAnchorPitch", eidosAnchorPitch);
        result.setDouble("eidosAnchorYaw", eidosAnchorYaw);
        result.setInteger("eidosAnchorTime", eidosAnchorTime);
        if (customData != null) {
            result.setTag("customData", customData.copy());
        }
        return result;
    }

    public PlayerPsiState copy() {
        PlayerPsiState result = new PlayerPsiState();
        result.availablePsi = availablePsi;
        result.regenCooldown = regenCooldown;
        result.overflowed = overflowed;
        result.root = (NBTTagCompound) root.copy();
        result.customData = customData == null ? null : (NBTTagCompound) customData.copy();
        result.eidosAnchorX = eidosAnchorX;
        result.eidosAnchorY = eidosAnchorY;
        result.eidosAnchorZ = eidosAnchorZ;
        result.eidosAnchorPitch = eidosAnchorPitch;
        result.eidosAnchorYaw = eidosAnchorYaw;
        result.eidosAnchorTime = eidosAnchorTime;
        return result;
    }

    public Vector3 eidosAnchor() {
        return new Vector3(eidosAnchorX, eidosAnchorY, eidosAnchorZ);
    }

    public double eidosAnchorPitch() {
        return eidosAnchorPitch;
    }

    public double eidosAnchorYaw() {
        return eidosAnchorYaw;
    }

    public int eidosAnchorTime() {
        return eidosAnchorTime;
    }

    public void setEidosAnchor(Vector3 position, double pitch, double yaw, int ticks) {
        eidosAnchorX = position.x;
        eidosAnchorY = position.y;
        eidosAnchorZ = position.z;
        eidosAnchorPitch = pitch;
        eidosAnchorYaw = yaw;
        eidosAnchorTime = Math.max(0, ticks);
    }

    public void eidosAnchorTime(int ticks) {
        eidosAnchorTime = Math.max(0, ticks);
    }

    public NBTTagCompound customData() {
        return (NBTTagCompound) customDataForOwner().copy();
    }

    NBTTagCompound customDataForOwner() {
        if (customData == null) {
            customData = new NBTTagCompound();
        }
        return customData;
    }

    public void customData(NBTTagCompound tag) {
        customData = (NBTTagCompound) tag.copy();
    }

    public int availablePsi() {
        return availablePsi;
    }

    public void availablePsi(int value) {
        availablePsi = value;
    }

    public int regenCooldown() {
        return regenCooldown;
    }

    public void regenCooldown(int value) {
        regenCooldown = value;
    }

    public boolean overflowed() {
        return overflowed;
    }

    public void overflowed(boolean value) {
        overflowed = value;
    }
}
