package vazkii.psi.common.spell.base;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.ItemStack;

import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.IClientPredictable;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.SpellRuntimeException;

/** Source CAD vector memory behaviors with locks owned by the current cast. */
public final class MemorySpellPieces {

    private static final String NUMBER = "psi.spellparam.number";
    private static final String TARGET = "psi.spellparam.target";

    private MemorySpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:selector_saved_vector", new SavedVector());
        registry.register("psi:trick_save_vector", new SaveVector());
    }

    private abstract static class MemoryPiece implements PieceBehavior {

        private final List<SpellParameter> parameters;
        private final int multiplier;

        MemoryPiece(List<SpellParameter> parameters, int multiplier) {
            this.parameters = parameters;
            this.multiplier = multiplier;
        }

        public List<SpellParameter> parameters() {
            return parameters;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata, Evaluation evaluation) {
            addToMetadata(piece, metadata);
            Double number = (Double) evaluation.parameter(NUMBER);
            if (number == null || number <= 0 || number != number.intValue()) {
                throw evaluation.error("psi.spellerror.nonpositiveinteger");
            }
            metadata.addPotency(number.intValue() * multiplier);
        }
    }

    private static final class SavedVector extends MemoryPiece {

        SavedVector() {
            super(Collections.singletonList(new SpellParameter(NUMBER, Number.class, false, true)), 6);
        }

        public Kind kind() {
            return Kind.SELECTOR;
        }

        public Class<?> evaluationType() {
            return Vector3.class;
        }

        public Object execute(PieceDocument piece, Execution execution) {
            int number = ((Number) execution.parameter(NUMBER)).intValue();
            int slot = number - 1;
            if (execution.isMemorySlotLocked(slot))
                throw new SpellRuntimeException(SpellRuntimeException.LOCKED_MEMORY);
            ItemStack cad = PsiAPI.getPlayerCAD(
                execution.castContext()
                    .caster());
            if (cad == null) throw new SpellRuntimeException(SpellRuntimeException.NO_CAD);
            return ((ICAD) cad.getItem()).getStoredVector(cad, slot);
        }
    }

    private static final class SaveVector extends MemoryPiece implements IClientPredictable {

        SaveVector() {
            super(
                Collections.unmodifiableList(
                    Arrays.asList(
                        new SpellParameter(NUMBER, Number.class, false, true),
                        new SpellParameter(TARGET, Vector3.class, false, false))),
                8);
        }

        public Kind kind() {
            return Kind.TRICK;
        }

        public Class<?> evaluationType() {
            return Void.class;
        }

        public Object executePrediction(PieceDocument piece, Execution execution) {
            return execute(piece, execution);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Number number = ((Number) execution.parameter(NUMBER)).doubleValue();
            Vector3 target = (Vector3) execution.parameter(TARGET);
            int slot = number.intValue() - 1;
            if (execution.isMemorySlotLocked(slot)) return null;
            ItemStack cad = PsiAPI.getPlayerCAD(
                execution.castContext()
                    .caster());
            if (cad == null) throw new SpellRuntimeException(SpellRuntimeException.NO_CAD);
            ((ICAD) cad.getItem()).setStoredVector(cad, slot, target);
            execution.lockMemorySlot(slot);
            return null;
        }
    }
}
