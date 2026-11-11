package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;
import static vazkii.psi.common.spell.SpellFixtures.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class VectorSpellPiecesTest {

    private static final String PREFIX = "psi.spellparam.";
    private static final int[] SIDES = { 1, 4, 2 };
    private static final int[][] INPUTS = { { 4, 3 }, { 5, 4 }, { 4, 5 } };
    private static final int[][] VECTORS = { { 4, 3 }, { 6, 4 }, { 4, 6 } };
    private static final double[] A = { 2, -3, 6 };
    private static final double[] B = { -1, 4, 2 };
    private static final double[] C = { 1, 1, 1 };

    // These literal contracts come from the eighteen source classes, not the registry under test.
    private static final Case[] CASES = {
        new Case("vector_construct", "x,y,z", "nnn", 7, new Object[] { "2", "-3", "6" }, new double[] { 2, -3, 6 }, 3),
        new Case(
            "vector_sum",
            "vector1,vector2,vector3",
            "vvv",
            4,
            new Object[] { A, B, C },
            new double[] { 2, 2, 9 },
            6),
        new Case(
            "vector_subtract",
            "vector1,vector2,vector3",
            "vvv",
            4,
            new Object[] { A, B, C },
            new double[] { 2, -8, 3 },
            6),
        new Case("vector_multiply", "vector1,number2", "vn", 0, new Object[] { A, "2" }, new double[] { 4, -6, 12 }, 3),
        new Case("vector_divide", "vector1,number2", "vn", 0, new Object[] { A, "2" }, new double[] { 1, -1.5, 3 }, 3),
        new Case(
            "vector_cross_product",
            "vector1,vector2",
            "vv",
            0,
            new Object[] { A, B },
            new double[] { -30, -10, 5 },
            5),
        new Case(
            "vector_normalize",
            "target",
            "v",
            0,
            new Object[] { new double[] { 3, 4, 0 } },
            new double[] { .6, .8, 0 },
            3),
        new Case("vector_negate", "target", "v", 0, new Object[] { A }, new double[] { -2, 3, -6 }, 3),
        new Case("vector_magnitude", "target", "v", 0, new Object[] { A }, 7D, 3),
        new Case("vector_extract_x", "target", "v", 0, new Object[] { A }, 2D, 3),
        new Case("vector_extract_y", "target", "v", 0, new Object[] { A }, -3D, 3),
        new Case("vector_extract_z", "target", "v", 0, new Object[] { A }, 6D, 3),
        new Case(
            "vector_project",
            "vector1,vector2",
            "vv",
            0,
            new Object[] { A, new double[] { 0, 2, 0 } },
            new double[] { 0, -3, 0 },
            5),
        new Case("vector_dot_product", "vector1,vector2", "vv", 0, new Object[] { A, B }, -2D, 5),
        new Case(
            "vector_rotate",
            "vector,axis,angle",
            "vvn",
            0,
            new Object[] { new double[] { 1, 0, 0 }, new double[] { 0, 0, 2 }, "1.57" },
            new double[] { .0007963267107332633, .9999996829318346, 0 },
            5),
        new Case("vector_absolute", "vector", "v", 0, new Object[] { A }, new double[] { 2, 3, 6 }, 3),
        new Case("vector_extract_sign", "target", "v", 0, new Object[] { A }, new double[] { 1, -1, 1 }, 3),
        new Case("planar_normal_vector", "vector1", "v", 0, new Object[] { A }, new double[] { 6, 2, -3 }, 3) };

    @Test
    void piecewiseMinMaxDeclareSourceContractsAndCompileRealGraphs() {
        assertNotNull(
            BasicSpellPieces.registry()
                .resolve("psi:operator_vector_piecewise_minimum"));
        PieceRegistry registry = BasicSpellPieces.registry();
        for (String suffix : new String[] { "minimum", "maximum" }) {
            String id = "psi:operator_vector_piecewise_" + suffix;
            PieceBehavior behavior = registry.resolve(id);
            assertNotNull(behavior, id);
            assertEquals(PieceBehavior.Kind.OPERATOR, behavior.kind());
            assertEquals(Vector3.class, behavior.evaluationType());
            List<SpellParameter> parameters = behavior.parameters();
            assertEquals(2, parameters.size());
            for (int index = 0; index < 2; index++) {
                SpellParameter parameter = parameters.get(index);
                assertEquals(PREFIX + "vector" + (index + 1), parameter.name());
                assertEquals(Vector3.class, parameter.requiredType());
                assertFalse(parameter.canDisable());
                assertFalse(parameter.requiresConstant());
            }
            SpellMetadata own = new SpellMetadata();
            behavior.addToMetadata(piece(id), own);
            assertEquals(1, own.complexity());
            SpellDocument document = spell(suffix);
            document.put(3, 4, piece("trick_debug", "_target", 4));
            document.put(4, 4, piece(id, "_vector1", 1, "_vector2", 4));
            document.put(4, 3, piece("operator_vector_construct"));
            document.put(5, 4, piece("operator_vector_construct"));
            SpellMetadata graph = compileBasic(document).metadata();
            assertEquals(3, graph.complexity());
            assertEquals(3, graph.bandwidth());
            assertEquals(0, graph.cost());
            assertEquals(0, graph.potency());
            assertEquals(0, graph.projection());
        }
    }

    @Test
    void piecewiseMinMaxPreserveSourceSharedZeroAndEdgeSemantics() {
        class Inputs implements PieceBehavior.Execution {

            Vector3 first = new Vector3(Double.NaN, -0D, Double.POSITIVE_INFINITY);
            final Vector3 second = new Vector3(7, 0D, Double.NEGATIVE_INFINITY);
            int reads;

            public Object parameter(String name) {
                assertEquals(PREFIX + (reads == 0 ? "vector1" : "vector2"), name);
                return reads++ == 0 ? first : second;
            }

            public void debug(String message) {}

            public void stop() {}
        }
        Vector3 savedZero = Vector3.zero.copy();
        try {
            PieceRegistry registry = BasicSpellPieces.registry();
            String[] suffixes = { "vector_piecewise_minimum", "vector_piecewise_maximum" };
            Object[] values = { A, B };
            Vector3 previous = null;
            for (String suffix : suffixes) {
                boolean minimum = suffix.endsWith("minimum");
                Case test = new Case(suffix, "vector1,vector2", "vv", 0, values, null, 6);
                SpellExecutionContext context = run(fixture(test, values));
                Vector3 result = assertInstanceOf(Vector3.class, context.result(4, 4));
                assertSame(Vector3.zero, result);
                assertVector(result, minimum ? -1 : 2, minimum ? -3 : 4, minimum ? 2 : 6);
                if (previous != null) assertVector(previous, 2, 4, 6);
                previous = result;
                assertVector(context.result(4, 3), 2, -3, 6);
                assertVector(context.result(6, 4), -1, 4, 2);
            }
            Inputs inputs = new Inputs();
            for (String suffix : suffixes) {
                boolean minimum = suffix.endsWith("minimum");
                inputs.reads = 0;
                String id = "psi:operator_" + suffix;
                assertSame(
                    Vector3.zero,
                    registry.resolve(id)
                        .execute(piece(id), inputs));
                assertTrue(Double.isNaN(Vector3.zero.x));
                long expectedZero = minimum ? Long.MIN_VALUE : 0L;
                assertEquals(expectedZero, Double.doubleToRawLongBits(Vector3.zero.y));
                double expectedInfinity = minimum ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY;
                assertEquals(expectedInfinity, Vector3.zero.z);
                assertEquals(2, inputs.reads);
            }
            inputs.first = null;
            inputs.reads = 0;
            PieceBehavior minimum = registry.resolve("psi:operator_vector_piecewise_minimum");
            PieceDocument piece = piece("operator_vector_piecewise_minimum");
            assertThrows(NullPointerException.class, () -> minimum.execute(piece, inputs));
            assertEquals(2, inputs.reads);
        } finally {
            Vector3.zero.set(savedZero);
        }
    }

    @Test
    void codecConstructFeedsRealDebugWithLiteralVectorOutput() {
        SpellDocument document = spell("construct");
        document.put(4, 4, piece("trick_debug", "_target", 4));
        document.put(5, 4, piece("operator_vector_construct", "_x", 1, "_y", 4, "_z", 2));
        document.put(5, 3, number("2"));
        document.put(6, 4, number("-3"));
        document.put(5, 5, number("6"));
        List<String> messages = new ArrayList<>();
        CompiledSpell compiled = compileBasic(document);
        SpellExecutionContext context = compiled.execute(messages::add);
        assertEquals(Collections.singletonList("Vector[2, -3, 6]"), messages);
        assertVector(context.result(5, 4), 2, -3, 6);
        assertEquals(
            1,
            compiled.metadata()
                .complexity());
        assertEquals(
            3,
            compiled.metadata()
                .bandwidth());
    }

    @Test
    void allSourceOperatorsExecuteLiteralGraphsWithSourceTypesAndMetadata() {
        for (Case test : CASES) {
            CompiledSpell compiled = compileBasic(fixture(test, test.values));
            SpellExecutionContext context = compiled.execute(ignored -> {});
            assertResult(test.expected, context.result(4, 4));
            assertEquals(
                test.bandwidth,
                compiled.metadata()
                    .bandwidth(),
                test.id);
            int constructors = 0;
            for (Object value : test.values) if (value instanceof double[]) constructors++;
            assertEquals(
                1 + constructors,
                compiled.metadata()
                    .complexity(),
                test.id);
            assertEquals(
                0,
                compiled.metadata()
                    .cost(),
                test.id);
            assertEquals(
                0,
                compiled.metadata()
                    .potency(),
                test.id);
            assertEquals(
                0,
                compiled.metadata()
                    .projection(),
                test.id);
        }
    }

    @Test
    void everyDeclaredParameterEnforcesRealCompilerTypeRequiredAndEmptyInputRules() {
        PieceRegistry registry = BasicSpellPieces.registry();
        for (Case test : CASES) {
            PieceBehavior behavior = registry.resolve(test.id);
            assertNotNull(behavior, test.id);
            assertEquals(PieceBehavior.Kind.OPERATOR, behavior.kind(), test.id);
            assertEquals(
                test.expected instanceof double[] ? Vector3.class : Double.class,
                behavior.evaluationType(),
                test.id);
            assertEquals(
                test.names.length,
                behavior.parameters()
                    .size(),
                test.id);
            for (int index = 0; index < test.names.length; index++) {
                String label = test.id + "/" + test.names[index];
                SpellParameter parameter = behavior.parameters()
                    .get(index);
                boolean optional = (test.optionalMask & (1 << index)) != 0;
                assertEquals(PREFIX + test.names[index], parameter.name(), label);
                assertEquals(
                    test.types.charAt(index) == 'v' ? Vector3.class : Number.class,
                    parameter.requiredType(),
                    label);
                assertEquals(optional, parameter.canDisable(), label);
                assertFalse(parameter.requiresConstant(), label);

                Object[] wrong = test.values.clone();
                wrong[index] = test.types.charAt(index) == 'v' ? "2" : A;
                assertCompileError("invalidparam", fixture(test, wrong), label);

                SpellDocument empty = fixture(test, test.values);
                empty.put(INPUTS[index][0], INPUTS[index][1], null);
                assertCompileError("nullparam", empty, label);

                if (!optional) {
                    SpellDocument disabled = fixture(test, test.values);
                    disabled.put(4, 4, operator(test, index, false));
                    assertCompileError("unsetparam", disabled, label);
                }
            }
        }
    }

    @Test
    void optionalOffDefaultsConstructAxesAndThirdVectorsWhileEnabledInputsRemainRequired() {
        Case construct = CASES[0];
        for (int disabled = 0; disabled < 3; disabled++) {
            SpellDocument document = fixture(construct, construct.values);
            document.put(4, 4, operator(construct, disabled, false));
            double[] expected = { 2, -3, 6 };
            expected[disabled] = 0;
            assertResult(expected, run(document).result(4, 4));
        }
        SpellDocument zero = spell("zero");
        zero.put(3, 4, piece("trick_debug", "_target", 4));
        zero.put(4, 4, piece("operator_vector_construct"));
        CompiledSpell compiled = compileBasic(zero);
        Vector3 first = (Vector3) compiled.execute(ignored -> {})
            .result(4, 4);
        assertVector(first, 0, 0, 0);
        assertNotSame(Vector3.zero, first);
        first.set(91, 92, 93);
        assertVector(
            compiled.execute(ignored -> {})
                .result(4, 4),
            0,
            0,
            0);
        assertVector(Vector3.zero, 0, 0, 0);
        for (int index : new int[] { 1, 2 }) {
            Case test = CASES[index];
            SpellDocument document = fixture(test, test.values);
            document.put(4, 4, operator(test, 2, false));
            assertResult(index == 1 ? new double[] { 1, 1, 8 } : new double[] { 3, -7, 4 }, run(document).result(4, 4));
        }
    }

    @Test
    void allVectorTransformsPreserveInputsAndSeparateRepeatedResultObjects() {
        for (Case test : CASES) {
            CompiledSpell compiled = compileBasic(fixture(test, test.values));
            SpellExecutionContext first = compiled.execute(ignored -> {});
            Object result = first.result(4, 4);
            for (int index = 0; index < test.values.length; index++) {
                if (!(test.values[index] instanceof double[])) continue;
                Vector3 input = (Vector3) first.result(VECTORS[index][0], VECTORS[index][1]);
                assertResult(test.values[index], input);
                assertNotSame(result, input, test.id);
            }
            if (result instanceof Vector3) ((Vector3) result).set(91, 92, 93);
            for (int index = 0; index < test.values.length; index++) {
                if (test.values[index] instanceof double[])
                    assertResult(test.values[index], first.result(VECTORS[index][0], VECTORS[index][1]));
            }
            SpellExecutionContext second = compiled.execute(ignored -> {});
            assertResult(test.expected, second.result(4, 4));
            if (result instanceof Vector3) assertNotSame(result, second.result(4, 4), test.id);
            for (int index = 0; index < test.values.length; index++) {
                if (!(test.values[index] instanceof double[])) continue;
                Vector3 input = (Vector3) first.result(VECTORS[index][0], VECTORS[index][1]);
                input.set(-91, -92, -93);
                assertResult(test.expected, second.result(4, 4));
                assertResult(test.values[index], second.result(VECTORS[index][0], VECTORS[index][1]));
            }
            assertVector(Vector3.zero, 0, 0, 0);
        }
    }

    @Test
    void zeroNormalizeAndZeroProjectionAxisReturnIndependentZeroVectors() {
        Case normalize = CASES[6];
        assertVector(run(fixture(normalize, new Object[] { new double[] { 0, 0, 0 } })).result(4, 4), 0, 0, 0);
        Case project = CASES[12];
        SpellExecutionContext context = run(fixture(project, new Object[] { A, new double[] { 0, 0, 0 } }));
        assertVector(context.result(4, 4), 0, 0, 0);
        assertVector(context.result(4, 3), 2, -3, 6);
        assertNotSame(Vector3.zero, context.result(4, 4));
        assertNotSame(context.result(6, 4), context.result(4, 4));
    }

    @Test
    void rotationUsesRadiansAndNonUnitAxisWithoutMutatingEitherInput() {
        // Real Number's five-character limit: sum decimal terms for pi/2 within 1e-12.
        Case rotate = CASES[14];
        SpellDocument document = fixture(rotate, rotate.values);
        document.put(4, 5, piece("connector", "_target", 3));
        document.put(3, 5, piece("connector", "_target", 2));
        document.put(3, 6, piece("connector", "_target", 2));
        document.put(3, 7, piece("connector", "_target", 4));
        String[] terms = { "1.57", "7e-4", "9e-5", "6e-6", "3e-7", "2e-8", "6e-9", "7e-10", "9e-11", "4e-12" };
        for (int index = 0; index < 5; index++) {
            int x = 4 + index;
            document.put(x, 7, piece("operator_sum", "_number1", 1, "_number2", 2, "_number3", index == 4 ? 0 : 4));
            document.put(x, 6, number(terms[index * 2]));
            document.put(x, 8, number(terms[index * 2 + 1]));
        }
        SpellExecutionContext context = run(document);
        assertEquals(Math.PI / 2, (Double) context.result(4, 7), 1e-12);
        assertVector(context.result(4, 4), 0, 1, 0);
        assertVector(context.result(4, 3), 1, 0, 0);
        assertVector(context.result(6, 4), 0, 0, 2);
    }

    @Test
    void bothSignedZeroDivisorsRaiseTheSourceRuntimeError() {
        Case divide = CASES[4];
        for (String zero : new String[] { "0", "-0" }) {
            SpellRuntimeException error = assertThrows(
                SpellRuntimeException.class,
                () -> run(fixture(divide, new Object[] { A, zero })));
            assertEquals("psi.spellerror.dividebyzero", error.getMessage());
        }
    }

    @Test
    void realNumberNonfiniteInputsAreRejectedWhenConstructAndScalarOperatorsConsumeThem() {
        for (String value : new String[] { "NaN", "1e309" }) {
            for (int index : new int[] { 0, 3, 4, 14 }) {
                Case test = CASES[index];
                Object[] inputs = test.values.clone();
                inputs[index == 0 ? 0 : index == 14 ? 2 : 1] = value;
                assertEquals(
                    "psi.spellerror.nan",
                    assertThrows(SpellRuntimeException.class, () -> run(fixture(test, inputs))).getMessage(),
                    test.id);
            }
        }
    }

    @Test
    void overflowingVectorCoordinatesRemainVectorsUntilNumericResultIsConsumed() {
        // Finite 1e308 * 2 becomes infinity; 0 * infinity in the next cross gives NaN.
        SpellDocument infinity = nonfiniteGraph(false, null);
        SpellExecutionContext context = run(infinity);
        Vector3 vector = (Vector3) context.result(4, 4);
        assertEquals(Double.POSITIVE_INFINITY, vector.x);
        assertEquals(0D, vector.y);
        assertEquals(0D, vector.z);
        SpellExecutionContext nanContext = run(nonfiniteGraph(true, null));
        Vector3 nan = (Vector3) nanContext.result(4, 4);
        assertTrue(Double.isNaN(nan.z));
        assertEquals(0D, nan.x);
        assertEquals(Double.NEGATIVE_INFINITY, nan.y);
        for (String numeric : new String[] { "vector_extract_x", "vector_magnitude" }) {
            assertEquals(
                "psi.spellerror.nan",
                assertThrows(SpellRuntimeException.class, () -> run(nonfiniteGraph(false, numeric))).getMessage());
        }
        assertEquals(
            "psi.spellerror.nan",
            assertThrows(SpellRuntimeException.class, () -> run(nonfiniteGraph(true, "vector_extract_z")))
                .getMessage());
    }

    @Test
    void legacyPieceAndParameterAliasesExecuteAllEighteenBehaviors() {
        for (Case test : CASES) {
            SpellDocument document = fixture(test, test.values);
            PieceDocument original = document.get(4, 4);
            NBTTagCompound data = original.data();
            data.setString("key", "_" + test.id.substring("psi:".length()));
            NBTTagCompound full = new NBTTagCompound();
            for (int index = 0; index < test.names.length; index++)
                full.setInteger(PREFIX + test.names[index], SIDES[index]);
            data.setTag("params", full);
            document.put(4, 4, new PieceDocument(data));
            assertResult(test.expected, run(document).result(4, 4));
        }
    }

    private static SpellDocument nonfiniteGraph(boolean nan, String numeric) {
        SpellDocument document = spell("nonfinite");
        // Consume the vector through a numeric extraction of its finite y (or x for the cross).
        document.put(2, 4, piece("trick_debug", "_target", 4));
        document.put(
            3,
            4,
            piece(
                "operator_" + (numeric == null ? (nan ? "vector_extract_x" : "vector_extract_y") : numeric),
                "_target",
                4));
        document.put(
            4,
            4,
            nan ? piece("operator_vector_cross_product", "_vector1", 1, "_vector2", 4)
                : piece("operator_vector_multiply", "_vector1", 1, "_number2", 4));
        document.put(
            4,
            3,
            nan ? piece("operator_vector_multiply", "_vector1", 1, "_number2", 4)
                : piece("operator_vector_construct", "_x", 1));
        if (nan) {
            document.put(4, 2, piece("operator_vector_construct", "_x", 1));
            document.put(4, 1, number("1e308"));
            document.put(5, 3, number("2"));
            document.put(5, 4, piece("operator_vector_construct", "_z", 4));
            document.put(6, 4, number("1"));
        } else {
            document.put(4, 2, number("1e308"));
            document.put(5, 4, number("2"));
        }
        return document;
    }

    private static SpellDocument fixture(Case test, Object[] values) {
        SpellDocument document = spell(test.id);
        document.put(3, 4, piece("trick_debug", "_target", 4));
        document.put(4, 4, operator(test, -1, false));
        for (int index = 0; index < values.length; index++) {
            if (values[index] instanceof double[]) {
                int x = VECTORS[index][0];
                int y = VECTORS[index][1];
                if (index > 0)
                    document.put(INPUTS[index][0], INPUTS[index][1], piece("connector", "_target", SIDES[index]));
                int[][] directions = index == 0 ? new int[][] { { 0, -1, 1 }, { -1, 0, 3 }, { 1, 0, 4 } }
                    : index == 1 ? new int[][] { { 0, -1, 1 }, { 1, 0, 4 }, { 0, 1, 2 } }
                        : new int[][] { { -1, 0, 3 }, { 0, 1, 2 }, { 1, 0, 4 } };
                document.put(
                    x,
                    y,
                    piece(
                        "operator_vector_construct",
                        "_x",
                        directions[0][2],
                        "_y",
                        directions[1][2],
                        "_z",
                        directions[2][2]));
                double[] vector = (double[]) values[index];
                for (int axis = 0; axis < 3; axis++) document
                    .put(x + directions[axis][0], y + directions[axis][1], number(Double.toString(vector[axis])));
            } else document.put(INPUTS[index][0], INPUTS[index][1], number((String) values[index]));
        }
        return document;
    }

    private static PieceDocument operator(Case test, int changed, boolean enabled) {
        Object[] params = new Object[test.names.length * 2];
        for (int index = 0; index < test.names.length; index++) {
            params[index * 2] = "_" + test.names[index];
            params[index * 2 + 1] = index == changed && !enabled ? 0 : SIDES[index];
        }
        return piece(test.id, params);
    }

    private static PieceDocument number(String value) {
        NBTTagCompound data = piece("constant_number").data();
        data.setString("constantValue", value);
        return new PieceDocument(data);
    }

    private static CompiledSpell compileBasic(SpellDocument document) {
        return assertDoesNotThrow(
            () -> new SpellCompiler(BasicSpellPieces.registry())
                .compile(SpellDocumentCodec.read(SpellDocumentCodec.write(document))),
            "real graph must compile");
    }

    private static SpellExecutionContext run(SpellDocument document) {
        return compileBasic(document).execute(ignored -> {});
    }

    private static void assertCompileError(String suffix, SpellDocument document, String label) {
        SpellCompilationException error = assertThrows(
            SpellCompilationException.class,
            () -> new SpellCompiler(BasicSpellPieces.registry())
                .compile(SpellDocumentCodec.read(SpellDocumentCodec.write(document))),
            label);
        assertEquals("psi.spellerror." + suffix, error.getMessage(), label);
    }

    private static void assertResult(Object expected, Object result) {
        if (expected instanceof double[]) {
            double[] vector = (double[]) expected;
            assertVector(result, vector[0], vector[1], vector[2]);
        } else {
            assertInstanceOf(Double.class, result);
            assertEquals(expected, result);
        }
    }

    private static void assertVector(Object result, double x, double y, double z) {
        Vector3 vector = assertInstanceOf(Vector3.class, result);
        assertEquals(x, vector.x, 1e-12, "x");
        assertEquals(y, vector.y, 1e-12, "y");
        assertEquals(z, vector.z, 1e-12, "z");
    }

    private static final class Case {

        final String id;
        final String[] names;
        final String types;
        final int optionalMask;
        final Object[] values;
        final Object expected;
        final int bandwidth;

        Case(String suffix, String names, String types, int optionalMask, Object[] values, Object expected,
            int bandwidth) {
            id = "psi:operator_" + suffix;
            this.names = names.split(",");
            this.types = types;
            this.optionalMask = optionalMask;
            this.values = values;
            this.expected = expected;
            this.bandwidth = bandwidth;
        }
    }
}
