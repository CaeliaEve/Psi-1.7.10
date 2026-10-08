package vazkii.psi.common.legacy.player;

import net.minecraft.nbt.NBTTagCompound;

/** Isolated persisted player energy, without player or world side effects. */
public final class PlayerPsiState {

    private int availablePsi;
    private int regenCooldown;
    private boolean overflowed;

    private NBTTagCompound root = new NBTTagCompound();
    private NBTTagCompound customData;

    public void read(NBTTagCompound tag) {
        root = (NBTTagCompound) tag.copy();
        availablePsi = root.getInteger("availablePsi");
        regenCooldown = root.getInteger("regenCd");
        overflowed = root.getBoolean("overflowed");
        customData = (NBTTagCompound) root.getCompoundTag("customData")
            .copy();
    }

    public NBTTagCompound write() {
        NBTTagCompound result = (NBTTagCompound) root.copy();
        result.setInteger("availablePsi", availablePsi);
        result.setInteger("regenCd", regenCooldown);
        result.setBoolean("overflowed", overflowed);
        result.setDouble("eidosAnchorX", root.getDouble("eidosAnchorX"));
        result.setDouble("eidosAnchorY", root.getDouble("eidosAnchorY"));
        result.setDouble("eidosAnchorZ", root.getDouble("eidosAnchorZ"));
        result.setDouble("eidosAnchorPitch", root.getDouble("eidosAnchorPitch"));
        result.setDouble("eidosAnchorYaw", root.getDouble("eidosAnchorYaw"));
        result.setInteger("eidosAnchorTime", root.getInteger("eidosAnchorTime"));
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
        return result;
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
