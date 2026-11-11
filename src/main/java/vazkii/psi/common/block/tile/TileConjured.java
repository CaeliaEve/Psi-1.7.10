package vazkii.psi.common.block.tile;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/** Only the colorizer is persistent; native scheduled block updates own the lifetime. */
public class TileConjured extends TileEntity {

    public ItemStack colorizer;

    @Override
    public boolean canUpdate() {
        return false;
    }

    public void setColorizer(ItemStack stack) {
        colorizer = stack;
        markDirty();
        if (worldObj != null) worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    @Override
    public boolean shouldRefresh(Block oldBlock, Block newBlock, int oldMeta, int newMeta, World world, int x, int y,
        int z) {
        return oldBlock != newBlock;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (colorizer != null && colorizer.stackSize > 0 && colorizer.getItem() != null) tag.setTag(
            "colorizer",
            colorizer.copy()
                .writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        readColorizer(tag);
    }

    private void readColorizer(NBTTagCompound tag) {
        colorizer = tag.hasKey(
            "colorizer",
            10) ? ItemStack.loadItemStackFromNBT((NBTTagCompound) tag.getCompoundTag("colorizer")
                .copy()) : null;
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, tag);
    }

    @Override
    public void onDataPacket(NetworkManager manager, S35PacketUpdateTileEntity packet) {
        readColorizer(packet.func_148857_g());
    }
}
