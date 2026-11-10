package vazkii.psi.common.spell.base;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;

import vazkii.psi.api.internal.math.Gamma;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.SpellRuntimeException;

/** Source-derived scalar number operators and mathematical constants. */
public final class NumberSpellPieces {

    private static final String PREFIX = "psi.spellparam.";
    private static final String NUMBER1 = PREFIX + "number1";
    private static final String NUMBER2 = PREFIX + "number2";
    private static final String NUMBER3 = PREFIX + "number3";
    private static final String TARGET = PREFIX + "target";
    private static final String NUMBER = PREFIX + "number";
    private static final String BASE = PREFIX + "base";
    private static final String POWER = PREFIX + "power";
    private static final String ROOT = PREFIX + "root";
    private static final String MAX = PREFIX + "max";
    private static final String MIN = PREFIX + "min";

    private NumberSpellPieces() {}

    static void register(PieceRegistry registry) {
        register(
            registry,
            "subtract",
            execution -> number(execution, NUMBER1) - number(execution, NUMBER2) - optional(execution, NUMBER3, 0),
            required(NUMBER1),
            required(NUMBER2),
            optional(NUMBER3));
        register(
            registry,
            "multiply",
            execution -> number(execution, NUMBER1) * number(execution, NUMBER2) * optional(execution, NUMBER3, 1),
            required(NUMBER1),
            required(NUMBER2),
            optional(NUMBER3));
        register(
            registry,
            "divide",
            NumberSpellPieces::divide,
            required(NUMBER1),
            required(NUMBER2),
            optional(NUMBER3));
        register(
            registry,
            "integer_divide",
            NumberSpellPieces::integerDivide,
            required(NUMBER1),
            required(NUMBER2),
            optional(NUMBER3));
        register(registry, "modulus", NumberSpellPieces::modulus, required(NUMBER1), required(NUMBER2));
        register(
            registry,
            "min",
            execution -> Math.min(
                number(execution, NUMBER1),
                Math.min(number(execution, NUMBER2), optional(execution, NUMBER3, Double.MAX_VALUE))),
            required(NUMBER1),
            required(NUMBER2),
            optional(NUMBER3));
        register(
            registry,
            "max",
            execution -> Math.max(
                number(execution, NUMBER1),
                Math.max(number(execution, NUMBER2), optional(execution, NUMBER3, Double.NEGATIVE_INFINITY))),
            required(NUMBER1),
            required(NUMBER2),
            optional(NUMBER3));
        register(registry, "absolute", execution -> Math.abs(number(execution, TARGET)), required(TARGET));
        register(registry, "inverse", execution -> {
            double value = number(execution, TARGET);
            if (value == 0) throw error("dividebyzero");
            return 1.0 / value;
        }, required(TARGET));
        register(registry, "extract_sign", execution -> Math.signum(number(execution, TARGET)), required(TARGET));
        register(registry, "square", execution -> {
            double value = number(execution, NUMBER);
            return value * value;
        }, required(NUMBER));
        register(registry, "cube", execution -> {
            double value = number(execution, NUMBER);
            return value * value * value;
        }, required(NUMBER));
        register(
            registry,
            "power",
            execution -> Math.pow(number(execution, BASE), number(execution, POWER)),
            required(BASE),
            required(POWER));
        register(registry, "root", NumberSpellPieces::root, required(NUMBER), required(ROOT));
        register(registry, "square_root", execution -> {
            double value = number(execution, NUMBER);
            if (value < 0) throw error("negativenumber");
            return Math.sqrt(value);
        }, required(NUMBER));
        register(registry, "log", NumberSpellPieces::log, required(TARGET), optional(BASE));
        register(registry, "ceiling", execution -> Math.ceil(number(execution, NUMBER)), required(NUMBER));
        register(registry, "floor", execution -> Math.floor(number(execution, NUMBER)), required(NUMBER));
        register(registry, "round", execution -> (double) Math.round(number(execution, NUMBER)), required(NUMBER));
        register(registry, "gamma_function", NumberSpellPieces::gamma, required(NUMBER1));
        register(registry, "sin", execution -> Math.sin(number(execution, TARGET)), required(TARGET));
        register(registry, "cos", execution -> Math.cos(number(execution, TARGET)), required(TARGET));
        register(registry, "asin", execution -> Math.asin(trigArgument(execution)), required(TARGET));
        register(registry, "acos", execution -> Math.acos(trigArgument(execution)), required(TARGET));
        register(registry, "random", NumberSpellPieces::random, required(MAX), optional(MIN));
        registry.register("psi:constant_pi", new Constant(Math.PI));
        registry.register("psi:constant_e", new Constant(Math.E));
        registry.register("psi:constant_tau", new Constant(2 * Math.PI));
    }

    private static double random(PieceBehavior.Execution execution) {
        int max = ((Number) execution.parameter(MAX)).intValue();
        int min = randomMinimum(execution).intValue();
        int span = max - min;
        if (span <= 0) throw error("negativenumber");
        return (double) (ThreadLocalRandom.current()
            .nextInt(span) + min);
    }

    private static Number randomMinimum(PieceBehavior.Execution execution) {
        try {
            Number value = (Number) execution.parameter(MIN);
            return value == null ? 0 : value;
        } catch (SpellRuntimeException error) {
            return 0;
        }
    }

    private static double divide(PieceBehavior.Execution execution) {
        double first = number(execution, NUMBER1);
        double second = number(execution, NUMBER2);
        Number third = (Number) execution.parameter(NUMBER3);
        if (second == 0 || (third != null && third.doubleValue() == 0)) throw error("dividebyzero");
        // Preserve the source denominator product, including its overflow/underflow behavior.
        return third != null ? first / (second * third.doubleValue()) : first / second;
    }

    private static double integerDivide(PieceBehavior.Execution execution) {
        double first = number(execution, NUMBER1);
        Number second = number(execution, NUMBER2);
        Number third = (Number) execution.parameter(NUMBER3);
        if (second.doubleValue() == 0 || second.intValue() == 0
            || (third != null && (third.doubleValue() == 0 || third.intValue() == 0))) {
            throw error("dividebyzero");
        }
        double quotient = third != null ? first / (second.doubleValue() * third.doubleValue())
            : first / second.doubleValue();
        return quotient < 0 ? Math.ceil(quotient) : Math.floor(quotient);
    }

    private static double modulus(PieceBehavior.Execution execution) {
        double first = number(execution, NUMBER1);
        double second = number(execution, NUMBER2);
        if (second == 0) throw error("dividebyzero");
        return new BigDecimal(first).remainder(new BigDecimal(second))
            .doubleValue();
    }

    private static double root(PieceBehavior.Execution execution) {
        double base = number(execution, NUMBER);
        double root = number(execution, ROOT);
        if (base < 0 && root % 2 == 0) throw error("nthroot");
        return Math.pow(base, 1.0 / root);
    }

    private static double log(PieceBehavior.Execution execution) {
        double target = number(execution, TARGET);
        // The source rejects a negative target before consuming the optional base.
        if (target < 0) throw error("negativenumber");
        double result = Math.log10(target);
        Number base = (Number) execution.parameter(BASE);
        if (base != null) {
            if (base.doubleValue() < 0) throw error("negativenumber");
            result /= Math.log10(base.doubleValue());
        }
        return result;
    }

    private static double gamma(PieceBehavior.Execution execution) {
        double value = number(execution, NUMBER1);
        if (value <= 0) throw error("nonpositivevalue");
        return Gamma.gamma(value);
    }

    private static double trigArgument(PieceBehavior.Execution execution) {
        double value = number(execution, TARGET);
        if (value < -1 || value > 1) throw error("outsidetrigdomain");
        return value;
    }

    private static SpellRuntimeException error(String suffix) {
        return new SpellRuntimeException("psi.spellerror." + suffix);
    }

    private static double number(PieceBehavior.Execution execution, String name) {
        return ((Number) execution.parameter(name)).doubleValue();
    }

    private static double optional(PieceBehavior.Execution execution, String name, double fallback) {
        Number value = (Number) execution.parameter(name);
        return value == null ? fallback : value.doubleValue();
    }

    private static SpellParameter required(String name) {
        return new SpellParameter(name, Number.class, false, false);
    }

    private static SpellParameter optional(String name) {
        return new SpellParameter(name, Number.class, true, false);
    }

    private static void register(PieceRegistry registry, String suffix,
        Function<PieceBehavior.Execution, Double> operation, SpellParameter... parameters) {
        registry.register("psi:operator_" + suffix, new Operator(operation, parameters));
    }

    private static final class Operator implements PieceBehavior {

        private final Function<Execution, Double> operation;
        private final List<SpellParameter> parameters;

        Operator(Function<Execution, Double> operation, SpellParameter[] parameters) {
            this.operation = operation;
            this.parameters = Collections.unmodifiableList(Arrays.asList(parameters));
        }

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
            return operation.apply(execution);
        }
    }

    private static final class Constant implements PieceBehavior {

        private final double value;

        Constant(double value) {
            this.value = value;
        }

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
            return value;
        }

        public Object evaluate(PieceDocument piece, Evaluation evaluation) {
            return value;
        }
    }
}
