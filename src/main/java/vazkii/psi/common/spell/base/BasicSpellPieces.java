package vazkii.psi.common.spell.base;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRedirector;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;

/** Isolated source component behaviors; game feedback is injected by the caller. */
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
        registry.register("psi:connector", new Connector());
        registry.register("psi:cross_connector", new CrossConnector());
        VectorSpellPieces.register(registry);
        ContextSpellPieces.register(registry);
        NumberSpellPieces.register(registry);
        ConstantSpellPieces.register(registry);
        FlowControlSpellPieces.register(registry);
        ModifierSpellPieces.register(registry);
        ErrorHandlingSpellPieces.register(registry);
        MemorySpellPieces.register(registry);
        EntitySpellPieces.register(registry);
        SelectorSpellPieces.register(registry);
        ListSpellPieces.register(registry);
        NearbySpellPieces.register(registry);
        PotionSpellPieces.register(registry);
        AddMotionSpellPieces.register(registry);
        BlinkSpellPieces.register(registry);
        EntityTrickSpellPieces.register(registry);
        ElementalSpellPieces.register(registry);
        SoundSpellPieces.register(registry);
        BlockTrickSpellPieces.register(registry);
        BlockMotionSpellPieces.register(registry);
        BlockPropertySpellPieces.register(registry);
        RaycastSpellPieces.register(registry);
        EidosAndInfusionSpellPieces.register(registry);
        HarvestBlockSpellPieces.register(registry);
        PlacementSpellPieces.register(registry);
        InventorySpellPieces.register(registry);
        ConjureSpellPieces.register(registry);
        MiscTrickSpellPieces.register(registry);
        AdvancedSpellPieces.register(registry);
        return registry;
    }

    private abstract static class Redirector implements PieceRedirector {

        public Kind kind() {
            return Kind.CONNECTOR;
        }

        public Class<?> evaluationType() {
            return Void.class;
        }

        public Object execute(PieceDocument piece, Execution execution) {
            return null;
        }
    }

    private static final class Connector extends Redirector {

        private final SpellParameter target = new SpellParameter(TARGET, SpellParameter.Any.class, false, false);

        public List<SpellParameter> parameters() {
            return Collections.singletonList(target);
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {}

        public SpellParameter.Side remapSide(PieceDocument piece, SpellParameter.Side incomingSide) {
            return target.side(piece);
        }
    }

    private static final class CrossConnector extends Redirector {

        private final SpellParameter in1 = new SpellParameter(
            "psi.spellparam.from1",
            SpellParameter.Any.class,
            false,
            false);
        private final SpellParameter out1 = new SpellParameter(
            "psi.spellparam.to1",
            SpellParameter.Any.class,
            false,
            false);
        private final SpellParameter in2 = new SpellParameter(
            "psi.spellparam.from2",
            SpellParameter.Any.class,
            false,
            false);
        private final SpellParameter out2 = new SpellParameter(
            "psi.spellparam.to2",
            SpellParameter.Any.class,
            false,
            false);
        private final List<SpellParameter> parameters = Collections
            .unmodifiableList(Arrays.asList(in1, out1, in2, out2));

        public List<SpellParameter> parameters() {
            return parameters;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
        }

        public SpellParameter.Side remapSide(PieceDocument piece, SpellParameter.Side incomingSide) {
            if (isOpposite(out1.side(piece), incomingSide)) return in1.side(piece);
            if (isOpposite(out2.side(piece), incomingSide)) return in2.side(piece);
            return SpellParameter.Side.OFF;
        }

        private boolean isOpposite(SpellParameter.Side output, SpellParameter.Side incoming) {
            return output.offx == -incoming.offx && output.offy == -incoming.offy;
        }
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
            return value(piece);
        }

        public Object evaluate(PieceDocument piece, Evaluation evaluation) {
            return value(piece);
        }

        private double value(PieceDocument piece) {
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
