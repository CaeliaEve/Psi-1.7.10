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

    public final TileCADAssembler assembler;
    private final int playerStart;

    public ContainerCADAssembler(InventoryPlayer player, TileCADAssembler assembler) {
        this.assembler = assembler;
        assembler.getOutput();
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
        if (slot == null || !slot.getHasStack()) return null;
        ItemStack source = slot.getStack();
        ItemStack copy = source.copy();
        if (index >= playerStart) {
            if (ISocketable.isSocketable(source)) {
                if (!mergeItemStack(source, 6, 7, false)) return null;
            } else if (ISpellAcceptor.isContainer(source)) {
                if (!mergeItemStack(source, 7, 19, false)) return null;
            } else {
                EnumCADComponent type = CADComponentLookup.componentType(source);
                if (type != null && !mergeItemStack(source, 1 + type.ordinal(), 2 + type.ordinal(), false))
                    return null;
                if (type == null && !mergeItemStack(source, playerStart, inventorySlots.size(), false)) return null;
            }
        } else if (!mergeItemStack(source, playerStart, inventorySlots.size(), true)) return null;
        if (source.stackSize == 0) slot.putStack(null);
        else slot.onSlotChanged();
        slot.onPickupFromSlot(player, copy);
        return copy;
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
