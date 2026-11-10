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

class ErrorCatchTest {

    @Test
    void compilerBindsOnlySelectedReachableCatchers() {
        PieceRegistry registry = BasicSpellPieces.registry();
        PieceBehavior catcher = registry.resolve("psi:error_catch");
        assertNotNull(catcher, "missing source error_catch behavior");
        assertEquals(PieceBehavior.Kind.ERROR_HANDLER, catcher.kind());
        assertEquals(Void.class, catcher.evaluationType());
        assertEquals(
            2,
            catcher.parameters()
                .size());
        for (int i = 0; i < 2; i++) {
            SpellParameter parameter = catcher.parameters()
                .get(i);
            assertEquals("psi.spellparam." + (i == 0 ? "target" : "fallback"), parameter.name());
            assertEquals(SpellParameter.Any.class, parameter.requiredType());
            assertFalse(parameter.canDisable());
            assertFalse(parameter.requiresConstant());
        }
        SpellMetadata increment = new SpellMetadata();
        catcher.addToMetadata(piece("error_catch"), increment);
        assertEquals(1, increment.complexity());
        CompiledSpell basic = compile(registry, basic());
        assertEquals(
            2,
            basic.metadata()
                .complexity(),
            "divide and selected catcher counted once");
        assertThrows(UnsupportedOperationException.class, () -> basic.errorHandlers.clear());

        SpellDocument noTricks = basic();
        noTricks.put(0, 2, null);
        noTricks.put(2, 2, piece("error_catch", "target", 3));
        invalid(registry, noTricks, "notricks", -1, -1);
        noTricks.put(2, 2, piece("error_catch"));
        invalid(registry, noTricks, "unsetparam", 2, 2);

        SpellDocument wrongType = basic();
        wrongType.put(3, 2, piece("operator_vector_construct"));
        invalid(registry, wrongType, "invalidparam", 2, 2);
        SpellDocument assignable = basic();
        assignable.put(1, 2, piece("selector_focal_point"));
        assignable.put(3, 2, piece("selector_caster"));
        compile(registry, assignable);
        assignable.put(1, 2, piece("selector_caster"));
        assignable.put(3, 2, piece("selector_focal_point"));
        invalid(registry, assignable, "invalidparam", 2, 2);

        SpellDocument loop = document();
        loop.put(0, 2, piece("trick_debug", "target", 4));
        loop.put(1, 2, piece("operator_inverse", "target", 1));
        loop.put(1, 1, number("0"));
        loop.put(2, 2, piece("error_catch", "target", 3, "fallback", 2));
        loop.put(2, 3, piece("operator_absolute", "target", 3));
        loop.put(1, 3, piece("connector", "target", 1));
        invalid(registry, loop, "loop", 1, 2);

        SpellDocument competition = document();
        competition.put(3, 3, piece("operator_inverse", "target", 2));
        competition.put(3, 4, number("0"));
        competition.put(3, 2, piece("trick_debug", "target", 2));
        competition.put(2, 3, piece("error_catch", "target", 4, "fallback", 1));
        competition.put(2, 2, number("7"));
        competition.put(4, 3, piece("error_catch", "target", 3));
        CompiledSpell winner = compile(registry, competition);
        List<String> output = new ArrayList<>();
        winner.execute(output::add);
        assertEquals(Collections.singletonList("7.0"), output);
        assertEquals(
            2,
            winner.metadata()
                .complexity(),
            "loser fallback and metadata stay unreachable");
    }

    @Test
    void actionRecoveryPreservesRawValuesAndFailureOwnership() {
        PieceRegistry registry = BasicSpellPieces.registry();
        CompiledSpell compiled = compile(registry, basic());
        List<String> output = new ArrayList<>();
        SpellExecutionContext first = compiled.execute(output::add);
        assertEquals(Collections.singletonList("7.0"), output);
        assertEquals(7D, first.result(1, 2));
        assertEquals(1, Collections.frequency(compiled.actions, compiled.grid[1][2]));
        output.clear();
        SpellExecutionContext second = compiled.execute(output::add);
        assertNotSame(first, second);
        assertNotSame(first.results, second.results);
        assertEquals(7D, second.result(1, 2));
        assertEquals(Collections.singletonList("7.0"), output);

        SpellDocument dependency = basic();
        dependency.put(1, 2, piece("operator_absolute", "target", 1));
        dependency.put(1, 1, piece("operator_inverse", "target", 1));
        dependency.put(1, 0, number("0"));
        output.clear();
        CompiledSpell outer = compile(registry, dependency);
        SpellRuntimeException original = assertThrows(SpellRuntimeException.class, () -> outer.execute(output::add));
        assertEquals("psi.spellerror.dividebyzero", original.getMessage());
        assertTrue(output.isEmpty(), "consumer handler cannot catch a dependency action");

        SpellDocument nan = basic();
        nan.put(3, 2, number("NaN"));
        CompiledSpell raw = compile(registry, nan);
        SpellExecutionContext execution = raw.begin(SpellCastContext.EMPTY, output::add);
        SpellRuntimeException finite = assertThrows(SpellRuntimeException.class, () -> raw.resume(execution));
        assertEquals("psi.spellerror.nan", finite.getMessage());
        assertTrue(Double.isNaN((Double) execution.result(1, 2)), "raw NaN was copied before Debug rejected it");
        assertTrue(output.isEmpty());
        assertTrue(execution.terminal);
        assertTrue(execution.remaining.isEmpty());
        assertNull(execution.current);

        registry.register("test:typed_null", new Observation(null));
        SpellDocument nullable = basic();
        nullable.put(3, 2, piece("test:typed_null"));
        SpellExecutionContext nullResult = compile(registry, nullable).execute(output::add);
        assertNull(nullResult.result(1, 2));
        assertEquals(Collections.singletonList("null"), output);

        IllegalStateException unchecked = new IllegalStateException("original unchecked failure");
        registry.register("test:unchecked", new Observation(unchecked));
        SpellDocument unhandled = basic();
        unhandled.put(1, 2, piece("test:unchecked"));
        output.clear();
        CompiledSpell uncheckedSpell = compile(registry, unhandled);
        assertSame(unchecked, assertThrows(IllegalStateException.class, () -> uncheckedSpell.execute(output::add)));
        assertTrue(output.isEmpty());

        SpellDocument voidTarget = document();
        voidTarget.put(0, 2, piece("trick_debug", "target", 1));
        voidTarget.put(0, 1, number("NaN"));
        voidTarget.put(1, 2, piece("error_catch", "target", 3, "fallback", 4));
        voidTarget.put(2, 2, piece("trick_evaluate", "target", 2));
        voidTarget.put(2, 3, number("NaN"));
        voidTarget.put(0, 4, piece("trick_debug", "target", 4));
        voidTarget.put(1, 4, number("9"));
        SpellExecutionContext resumed = compile(registry, voidTarget).execute(output::add);
        assertEquals(Collections.singletonList("9.0"), output);
        assertNull(resumed.result(0, 2));
    }

    private static void invalid(PieceRegistry registry, SpellDocument doc, String suffix, int x, int y) {
        SpellCompilationException error = assertThrows(SpellCompilationException.class, () -> compile(registry, doc));
        assertEquals("psi.spellerror." + suffix, error.getMessage());
        assertEquals(x, error.x());
        assertEquals(y, error.y());
    }

    private static SpellDocument basic() {
        SpellDocument doc = document();
        doc.put(0, 2, piece("trick_debug", "target", 4));
        doc.put(1, 2, piece("operator_divide", "number1", 1, "number2", 2));
        doc.put(1, 1, number("1"));
        doc.put(1, 3, number("0"));
        doc.put(2, 2, piece("error_catch", "target", 3, "fallback", 4));
        doc.put(3, 2, number("7"));
        return doc;
    }

    private static SpellDocument document() {
        return new SpellDocument("catch", new UUID(0, 92));
    }

    private static PieceDocument piece(String id, Object... parameters) {
        NBTTagCompound data = new NBTTagCompound();
        data.setString("key", id.contains(":") ? id : "psi:" + id);
        NBTTagCompound params = new NBTTagCompound();
        for (int i = 0; i < parameters.length; i += 2)
            params.setInteger("psi.spellparam." + parameters[i], (Integer) parameters[i + 1]);
        data.setTag("params", params);
        return new PieceDocument(data);
    }

    private static PieceDocument number(String text) {
        NBTTagCompound data = piece("constant_number").data();
        data.setString("constantValue", text);
        return new PieceDocument(data);
    }

    private static CompiledSpell compile(PieceRegistry registry, SpellDocument doc) {
        return new SpellCompiler(registry).compile(SpellDocumentCodec.read(SpellDocumentCodec.write(doc)));
    }

    /** Legal typed-null producer or unchecked exception identity observation; never a catcher. */
    private static final class Observation implements PieceBehavior {

        private final IllegalStateException error;

        Observation(IllegalStateException error) {
            this.error = error;
        }

        public Kind kind() {
            return Kind.OPERATOR;
        }

        public Class<?> evaluationType() {
            return Double.class;
        }

        public List<SpellParameter> parameters() {
            return Collections.emptyList();
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {}

        public Object execute(PieceDocument piece, Execution execution) {
            if (error != null) throw error;
            return null;
        }
    }
}
