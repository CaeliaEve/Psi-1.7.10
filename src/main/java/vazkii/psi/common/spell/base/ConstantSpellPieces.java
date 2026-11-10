package vazkii.psi.common.spell.base;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;

/** Constants whose compile-time bounds can differ from their runtime values. */
public final class ConstantSpellPieces {

    private static final String TARGET = "psi.spellparam.target";
    private static final String CONSTANT = "psi.spellparam.constant";

    private ConstantSpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:constant_wrapper", new Wrapper());
    }

    private static final class Wrapper implements PieceBehavior {

        private final List<SpellParameter> parameters = Collections.unmodifiableList(
            Arrays.asList(
                new SpellParameter(TARGET, Number.class, false, false),
                new SpellParameter(CONSTANT, Number.class, false, true)));

        public Kind kind() {
            return Kind.CONSTANT;
        }

        public Class<?> evaluationType() {
            return Double.class;
        }

        public List<SpellParameter> parameters() {
            return parameters;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
        }

        public Object evaluate(PieceDocument piece, Evaluation evaluation) {
            return evaluation.withReentryFallback(0D, () -> evaluation.parameter(CONSTANT));
        }

        public Object execute(PieceDocument piece, Execution execution) {
            double target = ((Number) execution.parameter(TARGET)).doubleValue();
            double constant = ((Number) execution.parameter(CONSTANT)).doubleValue();
            if (constant > 0) return Math.min(constant, Math.abs(target));
            if (constant < 0) return Math.max(constant, -Math.abs(target));
            return 0D;
        }
    }
}
