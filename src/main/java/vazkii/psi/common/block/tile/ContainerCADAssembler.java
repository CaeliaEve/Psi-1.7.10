package vazkii.psi.common.block.tile;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import vazkii.psi.api.cad.CADComponentLookup;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.spell.ISpellAcceptor;

/** Legacy assembler container with component, CAD and bullet slots. */
public final class ContainerCADAssembler extends Container {

    private static final int SOCKETABLE_INDEX = 1 + TileCADAssembler.COMPONENT_END;
    private static final int BULLET_INDEX = SOCKETABLE_INDEX + 1;

    public final TileCADAssembler assembler;
    private final int playerStart;

    public ContainerCADAssembler(InventoryPlayer player, TileCADAssembler assembler) {
        this.assembler = assembler;
        addSlotToContainer(new OutputSlot(assembler, TileCADAssembler.OUTPUT_SLOT, 120, 35));
        addSlotToContainer(new ComponentSlot(assembler, TileCADAssembler.COMPONENT_START, 120, 91));
        addSlotToContainer(new ComponentSlot(assembler, TileCADAssembler.COMPONENT_START + 1, 100, 91));
        addSlotToContainer(new ComponentSlot(assembler, TileCADAssembler.COMPONENT_START + 2, 140, 91));
        addSlotToContainer(new ComponentSlot(assembler, TileCADAssembler.COMPONENT_START + 3, 110, 111));
        addSlotToContainer(new ComponentSlot(assembler, TileCADAssembler.COMPONENT_START + 4, 130, 111));
        addSlotToContainer(new SocketableSlot(assembler, TileCADAssembler.SOCKETABLE_SLOT, 35, 21));
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 3; col++) {
                addSlotToContainer(new BulletSlot(assembler, TileCADAssembler.BULLET_START + col + row * 3,
                    17 + col * 18, 57 + row * 18));
            }
        }

        playerStart = inventorySlots.size();
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlotToContainer(new Slot(player, col + row * 9 + 9,
                48 + col * 18, 143 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlotToContainer(new Slot(player, col, 48 + col * 18, 201));
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return assembler.isUseableByPlayer(player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        if (index < 0 || index >= inventorySlots.size()) return null;
        Slot slot = (Slot) inventorySlots.get(index);
        if (slot == null || !slot.canTakeStack(player)) return null;
        ItemStack source = slot.getStack();
        if (source == null || source.stackSize <= 0) return null;
        ItemStack copy = source.copy();
        ItemStack remaining = source.copy();
        if (index >= playerStart) {
            if (ISocketable.isSocketable(source)) {
                mergeIntoAssembler(remaining, SOCKETABLE_INDEX, BULLET_INDEX);
            } else if (ISpellAcceptor.isContainer(source)) {
                mergeIntoAssembler(remaining, BULLET_INDEX, playerStart);
            } else {
                EnumCADComponent type = CADComponentLookup.componentType(source);
                if (type != null) {
                    int componentIndex = 1 + type.ordinal();
                    mergeIntoAssembler(remaining, componentIndex, componentIndex + 1);
                }
            }
        } else {
            mergeItemStack(remaining, playerStart, inventorySlots.size(), true);
        }
        int moved = copy.stackSize - remaining.stackSize;
        if (moved == 0) return null;
        slot.onPickupFromSlot(player, slot.decrStackSize(moved));
        return copy;
    }

    private void mergeIntoAssembler(ItemStack stack, int start, int end) {
        // Vanilla's merge ignores slot validation. Fill matching stacks before using empty slots.
        for (int pass = 0; pass < 2 && stack.stackSize > 0; pass++) {
            for (int i = start; i < end && stack.stackSize > 0; i++) {
                Slot slot = (Slot) inventorySlots.get(i);
                if (!slot.isItemValid(stack)) continue;
                ItemStack existing = slot.getStack();
                if (pass == 0) {
                    if (existing == null || !stack.isStackable() || !stack.isItemEqual(existing)
                        || !ItemStack.areItemStackTagsEqual(stack, existing)) continue;
                } else if (existing != null) continue;

                int count = existing == null ? 0 : existing.stackSize;
                int limit = Math.min(slot.getSlotStackLimit(), stack.getMaxStackSize());
                int moved = Math.min(stack.stackSize, limit - count);
                if (moved <= 0) continue;
                ItemStack updated = stack.copy();
                updated.stackSize = count + moved;
                slot.putStack(updated);
                stack.stackSize -= moved;
            }
        }
    }

    private static class ComponentSlot extends Slot {
        ComponentSlot(TileCADAssembler inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return inventory.isItemValidForSlot(getSlotIndex(), stack);
        }
    }

    private static final class SocketableSlot extends Slot {
        SocketableSlot(TileCADAssembler inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return ISocketable.isSocketable(stack);
        }
    }

    private static final class BulletSlot extends Slot {
        BulletSlot(TileCADAssembler inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return inventory.isItemValidForSlot(getSlotIndex(), stack);
        }

        @Override
        public void onSlotChanged() {
            // A normal click can change an existing stack's count without calling putStack.
            ((TileCADAssembler) inventory).onSlotChanged(getSlotIndex());
        }
    }

    private static final class OutputSlot extends Slot {
        OutputSlot(TileCADAssembler inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return false;
        }

        @Override
        public boolean canTakeStack(EntityPlayer player) {
            return getHasStack();
        }

        @Override
        public void onPickupFromSlot(EntityPlayer player, ItemStack stack) {
            super.onPickupFromSlot(player, stack);
            ((TileCADAssembler) inventory).onCraftCAD(stack);
        }
    }
}
