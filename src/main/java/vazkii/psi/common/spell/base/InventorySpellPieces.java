package vazkii.psi.common.spell.base;

import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.*;

/** Inventory selectors and absolute slot selection over the live cast owner. */
public final class InventorySpellPieces {

    private static final String SLOT = "psi.spellparam.slot";

    private InventorySpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:trick_change_slot", new ChangeSlot());
        registry.register("psi:selector_item_presence", new Presence());
        registry.register("psi:selector_item_count", new Count());
    }

    private static int count(ItemStack stack) {
        // Modern EMPTY has count zero even when its raw count is negative.
        return stack == null || stack.getItem() == null || stack.stackSize <= 0 ? 0 : stack.stackSize;
    }

    private static final class ChangeSlot implements PieceBehavior {

        private final List<SpellParameter> parameters = Collections
            .singletonList(new SpellParameter(SLOT, Number.class, false, false));

        public Kind kind() {
            return Kind.TRICK;
        }

        public Class<?> evaluationType() {
            return Void.class;
        }

        public List<SpellParameter> parameters() {
            return parameters;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
            metadata.addProjection(1);
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata, Evaluation evaluation) {
            addToMetadata(piece, metadata);
            Number slot = (Number) evaluation.parameter(SLOT);
            if (slot == null) throw evaluation.error("psi.spellerror.nullparam");
            if (slot.doubleValue() < 0) throw evaluation.error("psi.spellerror.nonpositivevalue");
            metadata.addComplexity(1);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            int slot = ((Number) execution.parameter(SLOT)).intValue();
            SpellContext owner = execution.castContext()
                .slotContext();
            owner.customTargetSlot = true;
            owner.targetSlot = slot;
            return null;
        }
    }

    private abstract static class InventorySelector implements PieceBehavior {

        public Kind kind() {
            return Kind.SELECTOR;
        }

        public Class<?> evaluationType() {
            return Double.class;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
        }
    }

    private static final class Presence extends InventorySelector {

        private final List<SpellParameter> parameters = Collections
            .singletonList(new SpellParameter(SLOT, Number.class, true, false));

        public List<SpellParameter> parameters() {
            return parameters;
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Number slot = (Number) execution.parameter(SLOT);
            SpellCastContext cast = execution.castContext();
            int selected = slot == null ? cast.getTargetSlot() : Math.abs(slot.intValue() - 1);
            EntityPlayer player = cast.caster();
            selected %= player.inventory.mainInventory.length;
            return (double) count(player.inventory.getStackInSlot(selected));
        }
    }

    private static final class Count extends InventorySelector {

        public List<SpellParameter> parameters() {
            return Collections.emptyList();
        }

        public Object execute(PieceDocument piece, Execution execution) {
            SpellCastContext cast = execution.castContext();
            ItemStack[] inventory = cast.caster().inventory.mainInventory;
            ItemStack template = inventory[cast.getTargetSlot()];
            if (count(template) == 0) return 0;
            int total = 0;
            for (ItemStack stack : inventory) {
                int size = count(stack);
                if (size > 0 && stack.getItem() == template.getItem()) total += size;
            }
            // Source declares Double but returns the Integer sum; consumers accept Number.
            return total;
        }
    }
}
