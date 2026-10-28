package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;
import static vazkii.psi.common.spell.SpellFixtures.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class BasicSpellPiecesTest {

    @Test
    void codecRoundTripExecutesRealNumberSumDebugWithSourceMetadata() {
        List<String> messages = new ArrayList<>();
        CompiledSpell compiled = compileBasic(fixture());
        SpellExecutionContext context = compiled.execute(messages::add);
        assertEquals(Collections.singletonList("4.0"), messages);
        assertEquals(4D, context.result(5, 4));
        assertEquals(
            Double.class,
            context.result(5, 4)
                .getClass());
        assertNull(context.result(4, 4));
        assertEquals(
            1,
            compiled.metadata()
                .complexity());
        assertEquals(
            3,
            compiled.metadata()
                .bandwidth());
        assertEquals(
            0,
            compiled.metadata()
                .potency());
        assertEquals(
            0,
            compiled.metadata()
                .cost());
        assertEquals(
            0,
            compiled.metadata()
                .projection());
    }

    @Test
    void sumIncludesEnabledThirdNumber() {
        SpellDocument spell = fixture();
        spell.put(5, 4, piece("operator_sum", "_number1", 1, "_number2", 4, "_number3", 2));
        spell.put(5, 5, number("-3"));
        assertEquals(Collections.singletonList("1.0"), output(compileBasic(spell)));
    }

    @Test
    void emptyOverlongInvalidAndMissingConstantsFallBackToZero() {
        for (String value : new String[] { "", "123456", "bad", "Infinity" }) {
            assertEquals(Collections.singletonList("0.0"), output(compileBasic(debugTarget(value))), value);
        }
        SpellDocument spell = debugTarget("1");
        spell.put(5, 4, piece("constant_number"));
        assertEquals(Collections.singletonList("0.0"), output(compileBasic(spell)));
    }

    @Test
    void numberSupportsFiveCharactersAndNegativeZero() {
        assertEquals(Collections.singletonList("12345.0"), output(compileBasic(debugTarget("12345"))));
        assertEquals(Collections.singletonList("-0.0"), output(compileBasic(debugTarget("-0"))));
    }

    @Test
    void nonfiniteRealConstantFailsWhenAnyTargetConsumesIt() {
        for (String value : new String[] { "NaN", "1e309" }) {
            CompiledSpell spell = compileBasic(debugTarget(value));
            SpellRuntimeException error = assertThrows(SpellRuntimeException.class, () -> output(spell));
            assertEquals("psi.spellerror.nan", error.getMessage());
        }
    }

    @Test
    void nonfiniteRealConstantFailsWhenSumConsumesIt() {
        for (String value : new String[] { "NaN", "1e309" }) {
            SpellDocument spell = fixture();
            spell.put(5, 3, number(value));
            assertEquals(
                "psi.spellerror.nan",
                assertThrows(SpellRuntimeException.class, () -> output(compileBasic(spell))).getMessage());
        }
    }

    @Test
    void debugPreservesSourceIntegerDecimalNegativeZeroAndLargeNumberLabels() {
        String[][] cases = { { "2", "[2] 7.0" }, { "2.5", "[2.5] 7.0" }, { "-0", "[0] 7.0" },
            { "1e10", "[1.0E10] 7.0" }, { "-2", "[-2] 7.0" } };
        for (String[] test : cases) {
            SpellDocument spell = debugTarget("7");
            spell.put(4, 4, piece("trick_debug", "_target", 4, "_number", 1));
            spell.put(4, 3, number(test[0]));
            assertEquals(Collections.singletonList(test[1]), output(compileBasic(spell)), test[0]);
        }
    }

    @Test
    void requiredSumNumbersAndDebugTargetCannotBeOff() {
        for (String disabled : new String[] { "_number1", "_number2" }) {
            SpellDocument spell = fixture();
            spell.put(
                5,
                4,
                piece(
                    "operator_sum",
                    "_number1",
                    disabled.equals("_number1") ? 0 : 1,
                    "_number2",
                    disabled.equals("_number2") ? 0 : 4));
            assertEquals(
                "psi.spellerror.unsetparam",
                assertThrows(SpellCompilationException.class, () -> compileBasic(spell)).getMessage());
        }
        SpellDocument spell = spell("named");
        spell.put(4, 4, piece("trick_debug"));
        assertEquals(
            "psi.spellerror.unsetparam",
            assertThrows(SpellCompilationException.class, () -> compileBasic(spell)).getMessage());
    }

    @Test
    void registryLeavesOtherComponentsUnknownAndSupportsLegacyAliases() {
        assertNull(
            BasicSpellPieces.registry()
                .resolve("psi:trick_explode"));
        SpellDocument spell = debugTarget("7");
        spell.put(5, 4, numberWithId("_constant_number", "7"));
        spell.put(4, 4, piece("_trick_debug", "_target", 4));
        assertEquals(Collections.singletonList("7.0"), output(compileBasic(spell)));
    }

    @Test
    void realCompiledSpellCopiesDocumentAndSeparatesResultsAndStopState() {
        SpellDocument document = SpellDocumentCodec.read(SpellDocumentCodec.write(fixture()));
        CompiledSpell compiled = new SpellCompiler(BasicSpellPieces.registry()).compile(document);
        document.put(5, 3, number("9"));
        document.put(4, 4, null);
        List<String> firstOutput = new ArrayList<>();
        SpellExecutionContext first = compiled.execute(firstOutput::add);
        first.stop();
        first.results[5][4] = -100D;
        List<String> secondOutput = new ArrayList<>();
        SpellExecutionContext second = compiled.execute(secondOutput::add);
        assertNotSame(first, second);
        assertTrue(first.stopped());
        assertFalse(second.stopped());
        assertEquals(4D, second.result(5, 4));
        assertEquals(Collections.singletonList("4.0"), firstOutput);
        assertEquals(Collections.singletonList("4.0"), secondOutput);
    }

    @Test
    void debugKeepsOriginalFiniteNumberSubtypeString() {
        Number[] values = { Long.valueOf(2147483648L), Float.valueOf(0.1F) };
        String[] expected = { "[2147483648] 7.0", "[0.1] 7.0" };
        for (int i = 0; i < values.length; i++) {
            Number value = values[i];
            PieceRegistry registry = BasicSpellPieces.registry();
            registry.register(
                "psi:label_source",
                behavior(
                    PieceBehavior.Kind.CONSTANT,
                    Number.class,
                    Collections.emptyList(),
                    (p, e) -> value,
                    metadata -> {}));
            SpellDocument spell = debugTarget("7");
            spell.put(4, 4, piece("trick_debug", "_target", 4, "_number", 1));
            spell.put(4, 3, piece("label_source"));
            CompiledSpell compiled = new SpellCompiler(registry)
                .compile(SpellDocumentCodec.read(SpellDocumentCodec.write(spell)));
            assertEquals(Collections.singletonList(expected[i]), output(compiled));
        }
    }

    @Test
    void debugStringifiesTextAndNullAnyTargets() {
        for (String value : new String[] { "text", null }) {
            PieceRegistry registry = BasicSpellPieces.registry();
            registry.register(
                "psi:target_source",
                behavior(
                    PieceBehavior.Kind.CONSTANT,
                    String.class,
                    Collections.emptyList(),
                    (p, e) -> value,
                    metadata -> {}));
            SpellDocument spell = debugTarget("7");
            spell.put(5, 4, piece("target_source"));
            CompiledSpell compiled = new SpellCompiler(registry)
                .compile(SpellDocumentCodec.read(SpellDocumentCodec.write(spell)));
            assertEquals(Collections.singletonList(value == null ? "null" : "text"), output(compiled));
        }
    }

    private static SpellDocument fixture() {
        SpellDocument spell = spell("basic");
        spell.put(4, 4, piece("trick_debug", "_target", 4, "_number", 0));
        spell.put(5, 4, piece("operator_sum", "_number1", 1, "_number2", 4, "_number3", 0));
        spell.put(5, 3, number("1.5"));
        spell.put(6, 4, number("2.5"));
        return spell;
    }

    private static SpellDocument debugTarget(String value) {
        SpellDocument spell = spell("debug");
        spell.put(4, 4, piece("trick_debug", "_target", 4, "_number", 0));
        spell.put(5, 4, number(value));
        return spell;
    }

    private static PieceDocument number(String value) {
        return numberWithId("psi:constant_number", value);
    }

    private static PieceDocument numberWithId(String id, String value) {
        NBTTagCompound data = piece(id).data();
        data.setString("constantValue", value);
        return new PieceDocument(data);
    }

    private static CompiledSpell compileBasic(SpellDocument spell) {
        return new SpellCompiler(BasicSpellPieces.registry())
            .compile(SpellDocumentCodec.read(SpellDocumentCodec.write(spell)));
    }

    private static List<String> output(CompiledSpell compiled) {
        List<String> messages = new ArrayList<>();
        compiled.execute(messages::add);
        return messages;
    }
}
