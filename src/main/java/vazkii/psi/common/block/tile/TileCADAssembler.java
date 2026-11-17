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
import vazkii.psi.api.spell.ISpellAcceptor;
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
    private boolean syncing;

    public TileCADAssembler() {
        inventory.func_110134_a(new net.minecraft.inventory.IInvBasic() {
            @Override
            public void onInventoryChanged(InventoryBasic inv) {
                if (!syncing) {
                    outputDirty = true;
                    markDirty();
                }
            }
        });
    }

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
        for (int i = 0; i < SIZE; i++) {
            if (i == OUTPUT_SLOT) continue;
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack != null && stack.stackSize > 0) filled++;
        }
        return MathHelper.floor_float(filled * 15F / 18F);
    }

    public void onCraftCAD(ItemStack crafted) {
        boolean hadSocketable = inventory.getStackInSlot(SOCKETABLE_SLOT) != null;
        for (int i = SOCKETABLE_SLOT; i <= BULLET_END; i++) inventory.setInventorySlotContents(i, null);
        output = null;
        outputDirty = true;
        markDirty();
        if (worldObj != null && !worldObj.isRemote) {
            worldObj.playSoundEffect(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D, "psi:bullet_create", 0.5F,
                hadSocketable ? 1.0F : 1.1F);
        }
    }

    public void dropContents(World world, int x, int y, int z) {
        for (int i = 0; i < SIZE; i++) {
            if (i == OUTPUT_SLOT) continue;
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack == null || stack.stackSize <= 0) continue;
            float ox = world.rand.nextFloat() * 0.8F + 0.1F;
            float oy = world.rand.nextFloat() * 0.8F + 0.1F;
            float oz = world.rand.nextFloat() * 0.8F + 0.1F;
            EntityItem entity = new EntityItem(world, x + ox, y + oy, z + oz, stack.copy());
            entity.motionX = world.rand.nextGaussian() * 0.05D;
            entity.motionY = world.rand.nextGaussian() * 0.05D + 0.2D;
            entity.motionZ = world.rand.nextGaussian() * 0.05D;
            world.spawnEntityInWorld(entity);
            inventory.setInventorySlotContents(i, null);
        }
    }

    private void rebuildOutput() {
        if (!outputDirty) return;
        outputDirty = false;
        ItemStack socketable = inventory.getStackInSlot(SOCKETABLE_SLOT);
        ItemStack assembly = inventory.getStackInSlot(COMPONENT_START);
        if (!ISocketable.isSocketable(socketable) && (assembly == null || assembly.stackSize <= 0)) {
            output = null;
            return;
        }
        if (assembly == null || assembly.stackSize <= 0) {
            output = ISocketable.isSocketable(socketable) ? socketable.copy() : null;
            return;
        }

        ItemStack base = ISocketable.isSocketable(socketable) ? socketable.copy() : new ItemStack(ModCADItem.CAD);
        setComponent(base, assembly);
        for (int slot = COMPONENT_START + 1; slot <= COMPONENT_END; slot++) {
            ItemStack component = inventory.getStackInSlot(slot);
            if (component != null && component.stackSize > 0) setComponent(base, component);
        }
        output = base;
    }

    private static void setComponent(ItemStack cad, ItemStack component) {
        if (cad != null && component != null && component.stackSize > 0) ModCADItem.CAD.setCADComponent(cad, component);
    }

    private void syncBulletsFromSocketable() {
        syncing = true;
        try {
            ItemStack socketable = inventory.getStackInSlot(SOCKETABLE_SLOT);
            ISocketable magazine = ISocketable.isSocketable(socketable) ? ISocketable.socketable(socketable) : null;
            for (int i = 0; i < ISocketable.MAX_ASSEMBLER_SLOTS; i++) {
                inventory.setInventorySlotContents(BULLET_START + i,
                    magazine != null && magazine.isSocketSlotAvailable(i) ? magazine.getBulletInSocket(i) : null);
            }
        } finally {
            syncing = false;
        }
        outputDirty = true;
    }

    private boolean validComponent(int slot, ItemStack stack) {
        if (stack == null || stack.stackSize <= 0) return true;
        if (slot == SOCKETABLE_SLOT) return ISocketable.isSocketable(stack);
        if (slot >= COMPONENT_START && slot <= COMPONENT_END) {
            return CADComponentLookup.componentType(stack) == EnumCADComponent.values()[slot - COMPONENT_START];
        }
        if (slot >= BULLET_START && slot <= BULLET_END) {
            return isBulletSlotEnabled(slot - BULLET_START) && ISpellAcceptor.isContainer(stack);
        }
        return false;
    }

    @Override
    public int getSizeInventory() {
        return SIZE;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        if (slot == OUTPUT_SLOT) {
            rebuildOutput();
            return output == null ? null : output.copy();
        }
        return inventory.getStackInSlot(slot);
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        if (slot == OUTPUT_SLOT) {
            rebuildOutput();
            return output == null ? null : output.copy();
        }
        ItemStack result = inventory.decrStackSize(slot, amount);
        if (result != null) {
            if (slot == SOCKETABLE_SLOT) syncBulletsFromSocketable();
            if (slot >= BULLET_START && slot <= BULLET_END) syncBulletToSocketable(slot - BULLET_START);
            outputDirty = true;
            markDirty();
        }
        return result;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        if (slot == OUTPUT_SLOT) {
            rebuildOutput();
            ItemStack result = output == null ? null : output.copy();
            output = null;
            outputDirty = true;
            return result;
        }
        return inventory.getStackInSlotOnClosing(slot);
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        if (slot == OUTPUT_SLOT) return;
        if (!validComponent(slot, stack)) return;
        inventory.setInventorySlotContents(slot, stack);
        if (slot == SOCKETABLE_SLOT) syncBulletsFromSocketable();
        if (slot >= BULLET_START && slot <= BULLET_END) syncBulletToSocketable(slot - BULLET_START);
        outputDirty = true;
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
        return "tile.psi.cad_assembler";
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
        syncing = true;
        try {
            for (int i = 0; i < items.tagCount(); i++) {
                NBTTagCompound entry = items.getCompoundTagAt(i);
                int slot = entry.getByte("Slot") & 255;
                if (slot < SIZE && slot != OUTPUT_SLOT) inventory.setInventorySlotContents(slot,
                    ItemStack.loadItemStackFromNBT(entry));
            }
        } finally {
            syncing = false;
        }
        syncBulletsFromSocketable();
        outputDirty = true;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        NBTTagList items = new NBTTagList();
        for (int i = 0; i < SIZE; i++) {
            if (i == OUTPUT_SLOT) continue;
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
