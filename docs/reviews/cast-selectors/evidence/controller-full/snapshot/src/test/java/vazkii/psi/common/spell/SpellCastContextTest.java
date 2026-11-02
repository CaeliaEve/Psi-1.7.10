package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;
import static vazkii.psi.common.spell.SpellFixtures.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;

class SpellCastContextTest {

    @Test
    void explicitLoopcastInputsReachEachExecutionAndLegacyEntryUsesZero() {
        PieceRegistry registry = contextRegistry();
        CompiledSpell compiled = compileRoundTrip(registry, contextSpell("inputs"));

        List<String> sevenDebug = new ArrayList<>();
        List<String> negativeDebug = new ArrayList<>();
        List<String> legacyDebug = new ArrayList<>();
        SpellExecutionContext seven = compiled.execute(new SpellCastContext(null, null, 7), sevenDebug::add);
        SpellExecutionContext negative = compiled.execute(new SpellCastContext(null, null, -3), negativeDebug::add);
        SpellExecutionContext legacy = compiled.execute(legacyDebug::add);

        assertEquals(7, seven.result(0, 0));
        assertEquals(-3, negative.result(0, 0));
        assertEquals(0, legacy.result(0, 0));
        assertEquals(Collections.singletonList("loop:7"), sevenDebug);
        assertEquals(Collections.singletonList("loop:-3"), negativeDebug);
        assertEquals(Collections.singletonList("loop:0"), legacyDebug);
    }

    @Test
    void nestedExecutionKeepsOuterInputAndOwnResultAndDebug() {
        PieceRegistry registry = new PieceRegistry();
        AtomicReference<CompiledSpell> recursive = new AtomicReference<>();
        AtomicReference<SpellExecutionContext> innerContext = new AtomicReference<>();
        List<String> innerDebug = new ArrayList<>();
        registry.register(
            "psi:nested_context",
            behavior(PieceBehavior.Kind.TRICK, Integer.class, Collections.emptyList(), (piece, execution) -> {
                int before = execution.castContext()
                    .loopcastIndex();
                execution.debug("before:" + before);
                if (before == 7) {
                    innerContext.set(
                        recursive.get()
                            .execute(new SpellCastContext(null, null, -3), innerDebug::add));
                }
                int after = execution.castContext()
                    .loopcastIndex();
                execution.debug("after:" + after);
                return after;
            }));
        CompiledSpell compiled = compileRoundTrip(registry, singlePieceSpell("nested", "nested_context"));
        recursive.set(compiled);
        List<String> outerDebug = new ArrayList<>();

        SpellExecutionContext outer = compiled.execute(new SpellCastContext(null, null, 7), outerDebug::add);

        assertEquals(7, outer.result(0, 0));
        assertEquals(
            -3,
            innerContext.get()
                .result(0, 0));
        assertEquals(Arrays.asList("before:7", "after:7"), outerDebug);
        assertEquals(Arrays.asList("before:-3", "after:-3"), innerDebug);
    }

    @Test
    void repeatedExecutionWithSameInputDoesNotShareStopResultOrDebug() {
        PieceRegistry registry = contextRegistry();
        AtomicInteger runs = new AtomicInteger();
        registry.register(
            "psi:stop_once",
            behavior(PieceBehavior.Kind.TRICK, Void.class, Collections.emptyList(), (piece, execution) -> {
                execution.debug(
                    "stop:" + execution.castContext()
                        .loopcastIndex());
                if (runs.incrementAndGet() == 1) execution.stop();
                return null;
            }));
        SpellDocument spell = contextSpell("repeated");
        spell.put(1, 0, spell.get(0, 0));
        spell.put(0, 0, piece("stop_once"));
        CompiledSpell compiled = compileRoundTrip(registry, spell);
        SpellCastContext input = new SpellCastContext(null, null, 7);
        List<String> firstDebug = new ArrayList<>();
        List<String> secondDebug = new ArrayList<>();

        SpellExecutionContext first = compiled.execute(input, firstDebug::add);
        SpellExecutionContext second = compiled.execute(input, secondDebug::add);

        assertNotSame(first, second);
        assertTrue(first.stopped());
        assertFalse(second.stopped());
        assertNull(first.result(1, 0));
        assertEquals(7, second.result(1, 0));
        assertEquals(Collections.singletonList("stop:7"), firstDebug);
        assertEquals(Arrays.asList("stop:7", "loop:7"), secondDebug);
    }

    @Test
    void explicitNullInputIsRejected() {
        CompiledSpell compiled = compileRoundTrip(contextRegistry(), contextSpell("null"));

        assertThrows(NullPointerException.class, () -> compiled.execute(null, message -> {}));
    }

    private static PieceRegistry contextRegistry() {
        PieceRegistry registry = new PieceRegistry();
        registry.register(
            "psi:cast_context",
            behavior(PieceBehavior.Kind.TRICK, Integer.class, Collections.emptyList(), (piece, execution) -> {
                int index = execution.castContext()
                    .loopcastIndex();
                execution.debug("loop:" + index);
                return index;
            }));
        return registry;
    }

    private static SpellDocument contextSpell(String name) {
        return singlePieceSpell(name, "cast_context");
    }

    private static SpellDocument singlePieceSpell(String name, String id) {
        SpellDocument spell = spell(name);
        spell.put(0, 0, piece(id));
        return spell;
    }

    private static CompiledSpell compileRoundTrip(PieceRegistry registry, SpellDocument spell) {
        return compile(registry, SpellDocumentCodec.read(SpellDocumentCodec.write(spell)));
    }
}
