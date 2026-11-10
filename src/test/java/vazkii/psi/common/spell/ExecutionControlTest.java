package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class ExecutionControlTest {

    @Test
    void flowControlsMatchSourceThroughRealCompiler() {
        // Missing IDs, an extra Evaluate parameter read, and closed Die endpoints are regressions.
        PieceRegistry registry = BasicSpellPieces.registry();
        PieceBehavior suppressor = registry.resolve("psi:error_suppressor");
        assertNotNull(suppressor, "psi:error_suppressor must be registered");
        PieceBehavior die = registry.resolve("psi:trick_die");
        assertNotNull(die, "psi:trick_die must be registered");
        PieceBehavior evaluate = registry.resolve("psi:trick_evaluate");
        assertNotNull(evaluate, "psi:trick_evaluate must be registered");
        assertEquals(PieceBehavior.Kind.MODIFIER, suppressor.kind());
        assertEquals(Void.class, suppressor.evaluationType());
        assertTrue(
            suppressor.parameters()
                .isEmpty());
        control(die, Number.class);
        control(evaluate, SpellParameter.Any.class);

        SpellDocument silent = document();
        silent.put(0, 0, piece("error_suppressor"));
        CompiledSpell suppressed = compile(silent);
        assertTrue(suppressed.metadata().errorsSuppressed);
        stats(suppressed, 0);
        suppressed.execute(message -> fail("suppressor must not produce output"));

        SpellDocument dependency = document();
        dependency.put(0, 0, piece("trick_evaluate", "target", 4));
        dependency.put(1, 0, number("NaN"));
        CompiledSpell evaluated = compile(dependency);
        stats(evaluated, 0);
        SpellExecutionContext result = evaluated.execute(message -> fail("Evaluate must not produce output"));
        assertTrue(Double.isNaN((Double) result.result(1, 0)), "the real dependency must execute and store NaN");
        assertFalse(result.stopped());

        for (String value : new String[] { ".5", "-.5", "-1", "1" }) {
            SpellDocument graph = document();
            graph.put(0, 0, piece("trick_die", "target", 4));
            graph.put(1, 0, number(value));
            graph.put(0, 1, piece("trick_debug", "target", 4));
            graph.put(1, 1, number("9"));
            CompiledSpell compiled = compile(graph);
            stats(compiled, 1);
            List<String> output = new ArrayList<>();
            SpellExecutionContext execution = compiled.execute(output::add);
            boolean stops = value.equals(".5") || value.equals("-.5");
            assertEquals(stops, execution.stopped(), value);
            assertEquals(stops ? Collections.emptyList() : Collections.singletonList("9.0"), output, value);
        }
    }

    @Test
    void randomUsesIntegerBoundsAndLocalOptionalFallback() {
        // These single-point intervals distinguish truncation, negative bounds and local NaN fallback.
        PieceBehavior random = BasicSpellPieces.registry()
            .resolve("psi:operator_random");
        assertNotNull(random, "psi:operator_random must be registered");
        assertEquals(PieceBehavior.Kind.OPERATOR, random.kind());
        assertEquals(Double.class, random.evaluationType());
        assertEquals(
            2,
            random.parameters()
                .size());
        parameter(
            random.parameters()
                .get(0),
            "max",
            Number.class,
            false);
        parameter(
            random.parameters()
                .get(1),
            "min",
            Number.class,
            true);
        randomResult("3.9", "2.1", 2D);
        randomResult("-1.2", "-2.8", -2D);
        randomResult("1", null, 0D);
        randomResult("1", "NaN", 0D);
        randomError("NaN", null, "nan");
        randomError("2.9", "2.1", "negativenumber");
        randomError("1e9", "-2e9", "negativenumber");
    }

    private static void control(PieceBehavior behavior, Class<?> targetType) {
        assertEquals(PieceBehavior.Kind.TRICK, behavior.kind());
        assertEquals(Void.class, behavior.evaluationType());
        assertEquals(
            1,
            behavior.parameters()
                .size());
        parameter(
            behavior.parameters()
                .get(0),
            "target",
            targetType,
            false);
    }

    private static void parameter(SpellParameter parameter, String name, Class<?> type, boolean optional) {
        assertEquals("psi.spellparam." + name, parameter.name());
        assertEquals(type, parameter.requiredType());
        assertEquals(optional, parameter.canDisable());
        assertFalse(parameter.requiresConstant());
    }

    private static void stats(CompiledSpell spell, int complexity) {
        assertEquals(
            complexity,
            spell.metadata()
                .complexity());
        assertEquals(
            0,
            spell.metadata()
                .potency());
        assertEquals(
            0,
            spell.metadata()
                .cost());
        assertEquals(
            0,
            spell.metadata()
                .projection());
    }

    private static void randomResult(String max, String min, double expected) {
        CompiledSpell compiled = compile(random(max, min));
        stats(compiled, 1);
        List<String> output = new ArrayList<>();
        SpellExecutionContext execution = compiled.execute(output::add);
        assertEquals(expected, execution.result(1, 1));
        assertEquals(Collections.singletonList(Double.toString(expected)), output);
    }

    private static void randomError(String max, String min, String suffix) {
        CompiledSpell compiled = compile(random(max, min));
        SpellRuntimeException error = assertThrows(SpellRuntimeException.class, () -> compiled.execute(message -> {}));
        assertEquals("psi.spellerror." + suffix, error.getMessage());
    }

    private static SpellDocument random(String max, String min) {
        SpellDocument graph = document();
        graph.put(1, 0, number(max));
        if (min != null) graph.put(0, 1, number(min));
        graph.put(1, 1, piece("operator_random", "max", 1, "min", min == null ? 0 : 3));
        graph.put(1, 2, piece("trick_debug", "target", 1));
        return graph;
    }

    private static CompiledSpell compile(SpellDocument graph) {
        return new SpellCompiler(BasicSpellPieces.registry())
            .compile(SpellDocumentCodec.read(SpellDocumentCodec.write(graph)));
    }

    private static SpellDocument document() {
        return new SpellDocument("execution control", new UUID(0, 92));
    }

    private static PieceDocument number(String value) {
        assertTrue(value.length() <= 5, "preserve the real constant_number text limit");
        NBTTagCompound data = piece("constant_number").data();
        data.setString("constantValue", value);
        return new PieceDocument(data);
    }

    private static PieceDocument piece(String id, Object... parameters) {
        NBTTagCompound data = new NBTTagCompound();
        data.setString("key", "psi:" + id);
        NBTTagCompound params = new NBTTagCompound();
        for (int i = 0; i < parameters.length; i += 2) {
            params.setInteger("psi.spellparam." + parameters[i], (Integer) parameters[i + 1]);
        }
        data.setTag("params", params);
        return new PieceDocument(data);
    }
}
