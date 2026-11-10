package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;
import static vazkii.psi.common.spell.SpellFixtures.*;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class NumberSpellPiecesTest {

    @Test
    void allSourceNumberPiecesCompileAndExecuteWithTheirDeclaredContracts() {
        NumberCase[] cases = { op("subtract", "number1,number2,number3?", 4, "9", "2", "3"),
            op("multiply", "number1,number2,number3?", 24, "2", "3", "4"),
            op("divide", "number1,number2,number3?", 4, "24", "3", "2"),
            op("integer_divide", "number1,number2,number3?", -3, "-7", "2", null),
            op("modulus", "number1,number2", -1, "-7", "3"), op("min", "number1,number2,number3?", -2, "4", "-2", "3"),
            op("max", "number1,number2,number3?", 7, "4", "-2", "7"), op("absolute", "target", 3, "-3"),
            op("inverse", "target", .25, "4"), op("extract_sign", "target", -0D, "-0"), op("square", "number", 9, "-3"),
            op("cube", "number", -8, "-2"), op("power", "base,power", 8, "2", "3"),
            op("root", "number,root", 4, "16", "2"), op("square_root", "number", 3, "9"),
            op("log", "target,base?", 2, "100", null), op("ceiling", "number", -1, "-1.2"),
            op("floor", "number", -2, "-1.2"), op("round", "number", 0, "-.5"),
            op("gamma_function", "number1", 24, "5"), op("sin", "target", 0, "0"), op("cos", "target", 1, "0"),
            op("asin", "target", 1.5707963267948966, "1"), op("acos", "target", 3.141592653589793, "-1"),
            constant("pi", 3.141592653589793), constant("e", 2.718281828459045), constant("tau", 6.283185307179586) };
        PieceRegistry registry = BasicSpellPieces.registry();
        for (NumberCase test : cases) {
            PieceBehavior behavior = registry.resolve(test.id);
            assertNotNull(behavior, test.id + " must be registered");
            assertEquals(
                test.constant ? PieceBehavior.Kind.CONSTANT : PieceBehavior.Kind.OPERATOR,
                behavior.kind(),
                test.id);
            assertEquals(Double.class, behavior.evaluationType(), test.id);
            assertEquals(
                test.parameters.length,
                behavior.parameters()
                    .size(),
                test.id);
            for (int i = 0; i < test.parameters.length; i++) {
                String parameter = test.parameters[i];
                SpellParameter actual = behavior.parameters()
                    .get(i);
                assertEquals("psi.spellparam." + parameter.replace("?", ""), actual.name(), test.id);
                assertEquals(Number.class, actual.requiredType(), test.id);
                assertEquals(parameter.endsWith("?"), actual.canDisable(), test.id);
                assertFalse(actual.requiresConstant(), test.id);
            }
            CompiledSpell compiled = compileNumber(document(test));
            assertEquals(
                test.constant ? 0 : 1,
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
            assertResult(test, compiled, 1e-12);
        }
    }

    @Test
    void optionalInputsAndSourceFloatingPointBranchesKeepTheirActualResults() {
        NumberCase[] cases = { op("subtract", "number1,number2,number3?", 7, "9", "2", null),
            op("multiply", "number1,number2,number3?", 6, "2", "3", null),
            op("min", "number1,number2,number3?", 2, "4", "2", null),
            op("min", "number1,number2,number3?", -3, "4", "2", "-3"),
            op("max", "number1,number2,number3?", -2, "-4", "-2", null),
            op("divide", "number1,number2,number3?", 8, "24", "3", null),
            op("integer_divide", "number1,number2,number3?", -1, "-7", "2", "2"),
            op("integer_divide", "number1,number2,number3?", 3, "7", "2", null), op("log", "target,base?", 3, "8", "2"),
            op("divide", "number1,number2,number3?", 0, "1e308", "1e308", "1e308"),
            op("modulus", "number1,number2", .09999999999999998, ".3", ".1"), op("round", "number", 1, ".5"),
            op("extract_sign", "target", -0D, "-0"), op("gamma_function", "number1", 1.772453850905516, ".5"),
            op("gamma_function", "number1", 39916800, "12") };
        for (NumberCase test : cases) {
            assertResult(test, compileNumber(document(test)), test.id.endsWith("gamma_function") ? 1e-10 : 1e-16);
        }
        // Independent mathematical reference for Gamma(1/10000), with the source approximation's tolerance.
        NumberCase smallGamma = op("gamma_function", "number1", 9999.422883231624, ".0001");
        assertResult(smallGamma, compileNumber(document(smallGamma)), 1e-6);
    }

    @Test
    void sourceDomainErrorsAndDeferredNonfiniteConsumptionKeepTheirErrorKeys() {
        Object[][] cases = { { op("inverse", "target", 0, "0"), "dividebyzero" },
            { op("inverse", "target", 0, "-0"), "dividebyzero" },
            { op("divide", "number1,number2,number3?", 0, "1", "0", null), "dividebyzero" },
            { op("divide", "number1,number2,number3?", 0, "1", "2", "0"), "dividebyzero" },
            { op("integer_divide", "number1,number2,number3?", 0, "1", ".5", null), "dividebyzero" },
            { op("integer_divide", "number1,number2,number3?", 0, "1", "-.5", null), "dividebyzero" },
            { op("integer_divide", "number1,number2,number3?", 0, "1", "2", ".5"), "dividebyzero" },
            { op("integer_divide", "number1,number2,number3?", 0, "1", "2", "-.5"), "dividebyzero" },
            { op("modulus", "number1,number2", 0, "1", "0"), "dividebyzero" },
            { op("square_root", "number", 0, "-1"), "negativenumber" },
            { op("root", "number,root", 0, "-8", "2"), "nthroot" },
            { op("log", "target,base?", 0, "-1", null), "negativenumber" },
            { op("log", "target,base?", 0, "2", "-1"), "negativenumber" },
            { op("gamma_function", "number1", 0, "0"), "nonpositivevalue" },
            { op("gamma_function", "number1", 0, "-1"), "nonpositivevalue" },
            { op("asin", "target", 0, "2"), "outsidetrigdomain" },
            { op("acos", "target", 0, "-2"), "outsidetrigdomain" }, { op("root", "number,root", 0, "-8", "3"), "nan" },
            { op("power", "base,power", 0, "-1", ".5"), "nan" }, { op("log", "target,base?", 0, "0", null), "nan" },
            { op("log", "target,base?", 0, "2", "1"), "nan" }, { op("gamma_function", "number1", 0, "172"), "nan" } };
        for (Object[] test : cases) {
            NumberCase input = (NumberCase) test[0];
            assertError(document(input), (String) test[1], input.id);
        }
        SpellDocument deferred = spell("negative log with overflowing Gamma base");
        deferred.put(4, 5, piece("trick_debug", "_target", 1, "_number", 0));
        deferred.put(4, 4, piece("operator_log", "_target", 1, "_base", 3));
        deferred.put(4, 3, number("-1"));
        deferred.put(3, 4, piece("operator_gamma_function", "_number1", 3));
        deferred.put(2, 4, number("172"));
        assertError(deferred, "negativenumber", "log must reject target before consuming Gamma Infinity");
    }

    private static void assertResult(NumberCase test, CompiledSpell compiled, double relativeTolerance) {
        List<String> debug = new ArrayList<>();
        SpellExecutionContext context = compiled.execute(debug::add);
        Object result = context.result(4, 4);
        assertInstanceOf(Double.class, result, test.id);
        double value = (Double) result;
        assertEquals(test.expected, value, Math.abs(test.expected) * relativeTolerance, test.id);
        if (test.expected == 0) {
            assertEquals(Double.doubleToRawLongBits(test.expected), Double.doubleToRawLongBits(value), test.id);
        }
        assertEquals(1, debug.size(), test.id + " must reach the real debug consumer");
    }

    private static void assertError(SpellDocument document, String suffix, String message) {
        CompiledSpell compiled = compileNumber(document);
        SpellRuntimeException error = assertThrows(
            SpellRuntimeException.class,
            () -> compiled.execute(value -> {}),
            message);
        assertEquals("psi.spellerror." + suffix, error.getMessage(), message);
    }

    private static SpellDocument document(NumberCase test) {
        SpellDocument document = spell(test.id);
        document.put(4, 5, piece("trick_debug", "_target", 1, "_number", 0));
        Object[] directions = new Object[test.parameters.length * 2];
        int[][] positions = { { 4, 3 }, { 3, 4 }, { 5, 4 } };
        int[] sides = { 1, 3, 4 };
        for (int i = 0; i < test.parameters.length; i++) {
            directions[i * 2] = "_" + test.parameters[i].replace("?", "");
            directions[i * 2 + 1] = test.inputs[i] == null ? 0 : sides[i];
            if (test.inputs[i] != null) document.put(positions[i][0], positions[i][1], number(test.inputs[i]));
        }
        document.put(4, 4, piece(test.id, directions));
        return document;
    }

    private static PieceDocument number(String value) {
        assertTrue(value.length() <= 5, "fixture must preserve the actual constant_number text limit");
        NBTTagCompound data = piece("constant_number").data();
        data.setString("constantValue", value);
        return new PieceDocument(data);
    }

    private static CompiledSpell compileNumber(SpellDocument document) {
        NBTTagCompound encoded = SpellDocumentCodec.write(document);
        return new SpellCompiler(BasicSpellPieces.registry()).compile(SpellDocumentCodec.read(encoded));
    }

    private static NumberCase op(String suffix, String parameters, double expected, String... inputs) {
        return new NumberCase("psi:operator_" + suffix, parameters.split(","), expected, inputs, false);
    }

    private static NumberCase constant(String suffix, double expected) {
        return new NumberCase("psi:constant_" + suffix, new String[0], expected, new String[0], true);
    }

    private static final class NumberCase {

        final String id;
        final String[] parameters;
        final double expected;
        final String[] inputs;
        final boolean constant;

        NumberCase(String id, String[] parameters, double expected, String[] inputs, boolean constant) {
            this.id = id;
            this.parameters = parameters;
            this.expected = expected;
            this.inputs = inputs;
            this.constant = constant;
        }
    }
}
