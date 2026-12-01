package vazkii.psi.common.block.tile;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import vazkii.psi.api.cad.CADComponentLookup;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.common.item.base.ModCADItem;

/** Persistent 1.7.10 CAD assembler inventory and output calculation. */
public final class TileCADAssembler extends TileEntity implements IInventory {

    public static final int SOCKETABLE_SLOT = 0;
    public static final int COMPONENT_START = 1;
    public static final int COMPONENT_END = 5;
    public static final int BULLET_START = 6;
    public static final int BULLET_END = 17;
    public static final int OUTPUT_SLOT = 18;
    public static final int SIZE = 19;

    private final InventoryBasic inventory = new InventoryBasic("tile.psi.cad_assembler", false, SIZE);
    private ItemStack output;
    private boolean outputDirty = true;

    public ItemStack getOutput() {
        rebuildOutput();
        return output == null ? null : output.copy();
    }

    public boolean isBulletSlotEnabled(int slot) {
        ItemStack socketable = inventory.getStackInSlot(SOCKETABLE_SLOT);
        if (!ISocketable.isSocketable(socketable)) return false;
        return ISocketable.socketable(socketable).isSocketSlotAvailable(slot);
    }

    public int getComparatorValue() {
        int filled = 0;
        for (int i = SOCKETABLE_SLOT; i <= COMPONENT_END; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack != null && stack.stackSize > 0) filled++;
        }
        return MathHelper.floor_float(filled * 15F / (COMPONENT_END - SOCKETABLE_SLOT + 1));
    }

    public void onCraftCAD(ItemStack crafted) {
        for (int i = COMPONENT_START; i <= COMPONENT_END; i++) inventory.decrStackSize(i, 1);
        markDirty();
        if (worldObj != null && !worldObj.isRemote) {
            worldObj.playSoundEffect(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D, "psi:bullet_create", 0.5F, 1.1F);
        }
    }

    public void dropContents(World world, int x, int y, int z) {
        if (world.isRemote) return;
        for (int i = SOCKETABLE_SLOT; i <= COMPONENT_END; i++) {
            ItemStack stack = getStackInSlotOnClosing(i);
            if (stack == null || stack.stackSize <= 0) continue;
            float ox = world.rand.nextFloat() * 0.8F + 0.1F;
            float oy = world.rand.nextFloat() * 0.8F + 0.1F;
            float oz = world.rand.nextFloat() * 0.8F + 0.1F;
            EntityItem entity = new EntityItem(world, x + ox, y + oy, z + oz, stack.copy());
            entity.motionX = world.rand.nextGaussian() * 0.05D;
            entity.motionY = world.rand.nextGaussian() * 0.05D + 0.2D;
            entity.motionZ = world.rand.nextGaussian() * 0.05D;
            world.spawnEntityInWorld(entity);
        }
    }

    private void rebuildOutput() {
        if (!outputDirty) return;
        outputDirty = false;
        ItemStack assembly = inventory.getStackInSlot(COMPONENT_START);
        if (assembly == null || assembly.stackSize <= 0
            || CADComponentLookup.componentType(assembly) != EnumCADComponent.ASSEMBLY) {
            output = null;
            return;
        }

        ItemStack base = new ItemStack(ModCADItem.CAD);
        ModCADItem.CAD.setCADComponent(base, assembly);
        for (int slot = COMPONENT_START + 1; slot <= COMPONENT_END; slot++) {
            ItemStack component = inventory.getStackInSlot(slot);
            if (component != null && component.stackSize > 0 && isItemValidForSlot(slot, component)) {
                ModCADItem.CAD.setCADComponent(base, component);
            }
        }
        output = base;
    }

    private void syncBulletsFromSocketable() {
        ItemStack socketable = inventory.getStackInSlot(SOCKETABLE_SLOT);
        ISocketable magazine = ISocketable.isSocketable(socketable) ? ISocketable.socketable(socketable) : null;
        for (int i = 0; i < ISocketable.MAX_ASSEMBLER_SLOTS; i++) {
            inventory.setInventorySlotContents(BULLET_START + i,
                magazine != null && magazine.isSocketSlotAvailable(i) ? magazine.getBulletInSocket(i) : null);
        }
    }

    private boolean validComponent(int slot, ItemStack stack) {
        if (stack == null || stack.stackSize <= 0) return true;
        if (slot == SOCKETABLE_SLOT) return ISocketable.isSocketable(stack);
        if (slot >= COMPONENT_START && slot <= COMPONENT_END) {
            return CADComponentLookup.componentType(stack) == EnumCADComponent.values()[slot - COMPONENT_START];
        }
        if (slot >= BULLET_START && slot <= BULLET_END) {
            ItemStack socketable = inventory.getStackInSlot(SOCKETABLE_SLOT);
            return ISocketable.isSocketable(socketable) && ISocketable.socketable(socketable)
                .isItemValid(slot - BULLET_START, stack);
        }
        return false;
    }

    @Override
    public int getSizeInventory() {
        return SIZE;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return slot == OUTPUT_SLOT ? getOutput() : inventory.getStackInSlot(slot);
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        if (amount <= 0) return null;
        if (slot == OUTPUT_SLOT) return getOutput();
        ItemStack result = inventory.decrStackSize(slot, amount);
        if (result != null) onSlotChanged(slot);
        return result;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        if (slot == OUTPUT_SLOT) return null;
        ItemStack result = inventory.getStackInSlotOnClosing(slot);
        if (result != null) onSlotChanged(slot);
        return result;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        if (slot == OUTPUT_SLOT || !validComponent(slot, stack)) return;
        inventory.setInventorySlotContents(slot, stack);
        onSlotChanged(slot);
    }

    void onSlotChanged(int slot) {
        if (slot == SOCKETABLE_SLOT) syncBulletsFromSocketable();
        if (slot >= BULLET_START && slot <= BULLET_END) syncBulletToSocketable(slot - BULLET_START);
        markDirty();
    }

    private void syncBulletToSocketable(int bulletSlot) {
        ItemStack socketable = inventory.getStackInSlot(SOCKETABLE_SLOT);
        if (!ISocketable.isSocketable(socketable)) return;
        ISocketable magazine = ISocketable.socketable(socketable);
        ItemStack bullet = inventory.getStackInSlot(BULLET_START + bulletSlot);
        if (magazine.isSocketSlotAvailable(bulletSlot)) magazine.setBulletInSocket(bulletSlot, bullet);
    }

    @Override
    public String getInventoryName() {
        return "tile.psi.cad_assembler.name";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return worldObj != null && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this
            && player.getDistanceSq(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D) <= 64D;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return validComponent(slot, stack);
    }

    @Override
    public void markDirty() {
        super.markDirty();
        outputDirty = true;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        NBTTagList items = tag.getTagList("Items", 10);
        for (int slot = SOCKETABLE_SLOT; slot <= COMPONENT_END; slot++) {
            inventory.setInventorySlotContents(slot, null);
        }
        for (int i = 0; i < items.tagCount(); i++) {
            NBTTagCompound entry = items.getCompoundTagAt(i);
            int slot = entry.getByte("Slot") & 255;
            if (slot <= COMPONENT_END) inventory.setInventorySlotContents(slot, ItemStack.loadItemStackFromNBT(entry));
        }
        syncBulletsFromSocketable();
        outputDirty = true;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        NBTTagList items = new NBTTagList();
        for (int i = SOCKETABLE_SLOT; i <= COMPONENT_END; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack == null || stack.stackSize <= 0) continue;
            NBTTagCompound entry = new NBTTagCompound();
            entry.setByte("Slot", (byte) i);
            stack.writeToNBT(entry);
            items.appendTag(entry);
        }
        tag.setTag("Items", items);
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, tag);
    }

    @Override
    public void onDataPacket(NetworkManager manager, S35PacketUpdateTileEntity packet) {
        readFromNBT(packet.func_148857_g());
    }
}
