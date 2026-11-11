package vazkii.psi.common.spell.base;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.SpellRuntimeException;

/** Source-derived pure vector operators for the isolated common spell runtime. */
public final class VectorSpellPieces {

    private static final String PREFIX = "psi.spellparam.";
    private static final String VECTOR1 = PREFIX + "vector1";
    private static final String VECTOR2 = PREFIX + "vector2";
    private static final String VECTOR3 = PREFIX + "vector3";
    private static final String NUMBER2 = PREFIX + "number2";
    private static final String TARGET = PREFIX + "target";
    private static final String VECTOR = PREFIX + "vector";
    private static final String AXIS = PREFIX + "axis";
    private static final String ANGLE = PREFIX + "angle";
    private static final String X = PREFIX + "x";
    private static final String Y = PREFIX + "y";
    private static final String Z = PREFIX + "z";

    private VectorSpellPieces() {}

    static void register(PieceRegistry registry) {
        register(
            registry,
            "vector_construct",
            Vector3.class,
            execution -> new Vector3(
                optionalNumber(execution, X),
                optionalNumber(execution, Y),
                optionalNumber(execution, Z)),
            number(X, true),
            number(Y, true),
            number(Z, true));
        register(registry, "vector_sum", Vector3.class, execution -> {
            Vector3 result = vector(execution, VECTOR1).copy()
                .add(vector(execution, VECTOR2));
            Vector3 third = vector(execution, VECTOR3);
            if (third != null) result.add(third);
            return result;
        }, vector(VECTOR1), vector(VECTOR2), new SpellParameter(VECTOR3, Vector3.class, true, false));
        register(registry, "vector_subtract", Vector3.class, execution -> {
            Vector3 result = vector(execution, VECTOR1).copy()
                .sub(vector(execution, VECTOR2));
            Vector3 third = vector(execution, VECTOR3);
            if (third != null) result.sub(third);
            return result;
        }, vector(VECTOR1), vector(VECTOR2), new SpellParameter(VECTOR3, Vector3.class, true, false));
        register(
            registry,
            "vector_multiply",
            Vector3.class,
            execution -> vector(execution, VECTOR1).copy()
                .multiply(number(execution, NUMBER2)),
            vector(VECTOR1),
            number(NUMBER2, false));
        register(registry, "vector_divide", Vector3.class, execution -> {
            Vector3 first = vector(execution, VECTOR1);
            double divisor = number(execution, NUMBER2);
            if (divisor == 0) throw new SpellRuntimeException(SpellRuntimeException.DIVIDE_BY_ZERO);
            return first.copy()
                .multiply(1.0 / divisor);
        }, vector(VECTOR1), number(NUMBER2, false));
        register(
            registry,
            "vector_cross_product",
            Vector3.class,
            execution -> vector(execution, VECTOR1).copy()
                .crossProduct(vector(execution, VECTOR2)),
            vector(VECTOR1),
            vector(VECTOR2));
        register(
            registry,
            "vector_normalize",
            Vector3.class,
            execution -> vector(execution, TARGET).copy()
                .normalize(),
            vector(TARGET));
        register(
            registry,
            "vector_negate",
            Vector3.class,
            execution -> vector(execution, TARGET).copy()
                .negate(),
            vector(TARGET));
        register(
            registry,
            "vector_magnitude",
            Double.class,
            execution -> vector(execution, TARGET).mag(),
            vector(TARGET));
        register(registry, "vector_extract_x", Double.class, execution -> vector(execution, TARGET).x, vector(TARGET));
        register(registry, "vector_extract_y", Double.class, execution -> vector(execution, TARGET).y, vector(TARGET));
        register(registry, "vector_extract_z", Double.class, execution -> vector(execution, TARGET).z, vector(TARGET));
        register(
            registry,
            "vector_project",
            Vector3.class,
            execution -> vector(execution, VECTOR1).copy()
                .project(vector(execution, VECTOR2)),
            vector(VECTOR1),
            vector(VECTOR2));
        register(
            registry,
            "vector_dot_product",
            Double.class,
            execution -> vector(execution, VECTOR1).copy()
                .dotProduct(vector(execution, VECTOR2)),
            vector(VECTOR1),
            vector(VECTOR2));
        register(
            registry,
            "vector_rotate",
            Vector3.class,
            execution -> vector(execution, VECTOR).copy()
                .rotate(number(execution, ANGLE), vector(execution, AXIS).copy()),
            vector(VECTOR),
            vector(AXIS),
            number(ANGLE, false));
        register(registry, "vector_absolute", Vector3.class, execution -> {
            Vector3 value = vector(execution, VECTOR);
            return new Vector3(Math.abs(value.x), Math.abs(value.y), Math.abs(value.z));
        }, vector(VECTOR));
        register(registry, "vector_extract_sign", Vector3.class, execution -> {
            Vector3 value = vector(execution, TARGET);
            return new Vector3(Math.signum(value.x), Math.signum(value.y), Math.signum(value.z));
        }, vector(TARGET));
        register(registry, "vector_piecewise_minimum", Vector3.class, execution -> {
            Vector3 first = vector(execution, VECTOR1);
            Vector3 second = vector(execution, VECTOR2);
            Vector3 result = Vector3.zero;
            result.x = Math.min(first.x, second.x);
            result.y = Math.min(first.y, second.y);
            result.z = Math.min(first.z, second.z);
            return result;
        }, vector(VECTOR1), vector(VECTOR2));
        register(registry, "vector_piecewise_maximum", Vector3.class, execution -> {
            Vector3 first = vector(execution, VECTOR1);
            Vector3 second = vector(execution, VECTOR2);
            Vector3 result = Vector3.zero;
            result.x = Math.max(first.x, second.x);
            result.y = Math.max(first.y, second.y);
            result.z = Math.max(first.z, second.z);
            return result;
        }, vector(VECTOR1), vector(VECTOR2));
        register(registry, "planar_normal_vector", Vector3.class, execution -> {
            Vector3 value = vector(execution, VECTOR1);
            return new Vector3(value.z, value.x, value.y);
        }, vector(VECTOR1));
    }

    private static void register(PieceRegistry registry, String suffix, Class<?> type,
        Function<PieceBehavior.Execution, Object> operation, SpellParameter... parameters) {
        registry.register("psi:operator_" + suffix, new Operator(type, operation, parameters));
    }

    private static SpellParameter vector(String name) {
        return new SpellParameter(name, Vector3.class, false, false);
    }

    private static SpellParameter number(String name, boolean optional) {
        return new SpellParameter(name, Number.class, optional, false);
    }

    private static Vector3 vector(PieceBehavior.Execution execution, String name) {
        return (Vector3) execution.parameter(name);
    }

    private static double number(PieceBehavior.Execution execution, String name) {
        return ((Number) execution.parameter(name)).doubleValue();
    }

    private static double optionalNumber(PieceBehavior.Execution execution, String name) {
        Number value = (Number) execution.parameter(name);
        return value == null ? 0D : value.doubleValue();
    }

    private static final class Operator implements PieceBehavior {

        private final Class<?> type;
        private final Function<Execution, Object> operation;
        private final List<SpellParameter> parameters;

        Operator(Class<?> type, Function<Execution, Object> operation, SpellParameter[] parameters) {
            this.type = type;
            this.operation = operation;
            this.parameters = Collections.unmodifiableList(Arrays.asList(parameters));
        }

        public Kind kind() {
            return Kind.OPERATOR;
        }

        public Class<?> evaluationType() {
            return type;
        }

        public List<SpellParameter> parameters() {
            return parameters;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            return operation.apply(execution);
        }
    }
}
