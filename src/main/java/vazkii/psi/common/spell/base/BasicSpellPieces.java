package vazkii.psi.common.spell.base;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;

/** Isolated source behavior for the first three components; game feedback is injected by the caller. */
public final class BasicSpellPieces {

    private static final String NUMBER1 = "psi.spellparam.number1";
    private static final String NUMBER2 = "psi.spellparam.number2";
    private static final String NUMBER3 = "psi.spellparam.number3";
    private static final String TARGET = "psi.spellparam.target";
    private static final String NUMBER = "psi.spellparam.number";

    private BasicSpellPieces() {}

    public static PieceRegistry registry() {
        PieceRegistry registry = new PieceRegistry();
        registry.register("psi:constant_number", new ConstantNumber());
        registry.register("psi:operator_sum", new Sum());
        registry.register("psi:trick_debug", new Debug());
        return registry;
    }

    private static final class ConstantNumber implements PieceBehavior {

        public Kind kind() {
            return Kind.CONSTANT;
        }

        public Class<?> evaluationType() {
            return Double.class;
        }

        public List<SpellParameter> parameters() {
            return Collections.emptyList();
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {}

        public Object execute(PieceDocument piece, Execution execution) {
            String value = piece.data()
                .getString("constantValue");
            if (value.isEmpty() || value.length() > 5) return 0D;
            try {
                return Double.parseDouble(value);
            } catch (NumberFormatException invalid) {
                return 0D;
            }
        }
    }

    private static final class Sum implements PieceBehavior {

        private final List<SpellParameter> parameters = Collections.unmodifiableList(
            Arrays.asList(
                new SpellParameter(NUMBER1, Number.class, false, false),
                new SpellParameter(NUMBER2, Number.class, false, false),
                new SpellParameter(NUMBER3, Number.class, true, false)));

        public Kind kind() {
            return Kind.OPERATOR;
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

        public Object execute(PieceDocument piece, Execution execution) {
            double first = ((Number) execution.parameter(NUMBER1)).doubleValue();
            double second = ((Number) execution.parameter(NUMBER2)).doubleValue();
            Number third = (Number) execution.parameter(NUMBER3);
            return first + second + (third == null ? 0D : third.doubleValue());
        }
    }

    private static final class Debug implements PieceBehavior {

        private final List<SpellParameter> parameters = Collections.unmodifiableList(
            Arrays.asList(
                new SpellParameter(TARGET, SpellParameter.Any.class, false, false),
                new SpellParameter(NUMBER, Number.class, true, false)));

        public Kind kind() {
            return Kind.TRICK;
        }

        public Class<?> evaluationType() {
            return Void.class;
        }

        public List<SpellParameter> parameters() {
            return parameters;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {}

        public Object execute(PieceDocument piece, Execution execution) {
            Number number = (Number) execution.parameter(NUMBER);
            Object target = execution.parameter(TARGET);
            String message = String.valueOf(target);
            if (number != null) {
                String label = String.valueOf(number);
                if (number.doubleValue() - number.intValue() == 0) label = String.valueOf(number.intValue());
                message = "[" + label + "] " + message;
            }
            execution.debug(message);
            return null;
        }
    }
}
