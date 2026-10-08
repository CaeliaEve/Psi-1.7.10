package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;
import static vazkii.psi.common.spell.SpellFixtures.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import vazkii.psi.common.legacy.spell.SpellDocument;

class SpellExecutionTest {

    @Test
    void repeatedExecutionsUseIndependentResultsAndDebugSinks() {
        PieceRegistry registry = registry();
        AtomicInteger count = new AtomicInteger();
        registry.register(
            "psi:counter",
            behavior(
                PieceBehavior.Kind.CONSTANT,
                Integer.class,
                Collections.emptyList(),
                (p, e) -> count.incrementAndGet()));
        SpellDocument spell = spell("named");
        spell.put(0, 0, piece("read", INPUT, 4));
        spell.put(1, 0, piece("counter"));
        CompiledSpell compiled = compile(registry, spell);
        List<String> firstOutput = new ArrayList<>();
        List<String> secondOutput = new ArrayList<>();
        SpellExecutionContext first = compiled.execute(firstOutput::add);
        SpellExecutionContext second = compiled.execute(secondOutput::add);
        assertNotSame(first, second);
        assertEquals(Arrays.asList("read:1"), firstOutput);
        assertEquals(Arrays.asList("read:2"), secondOutput);
        assertEquals(1, first.result(1, 0));
        assertEquals(2, second.result(1, 0));
        assertNull(first.result(0, 0));
    }

    @Test
    void stopSkipsRemainingActionsAndDoesNotLeakToNextExecution() {
        PieceRegistry registry = registry();
        AtomicInteger count = new AtomicInteger();
        registry
            .register("psi:stop", behavior(PieceBehavior.Kind.TRICK, Void.class, Collections.emptyList(), (p, e) -> {
                if (count.incrementAndGet() == 1) e.stop();
                return null;
            }));
        SpellDocument spell = spell("named");
        spell.put(0, 0, piece("stop"));
        spell.put(1, 0, piece("entry"));
        CompiledSpell compiled = compile(registry, spell);
        List<String> output = new ArrayList<>();
        assertTrue(
            compiled.execute(output::add)
                .stopped());
        assertTrue(output.isEmpty());
        assertFalse(
            compiled.execute(output::add)
                .stopped());
        assertEquals(Arrays.asList("entry"), output);
    }

    @Test
    void optionalOffParametersReturnNullWithoutSameSideFailure() {
        PieceRegistry registry = registry();
        registry.register(
            "psi:optional",
            behavior(
                PieceBehavior.Kind.TRICK,
                Void.class,
                Arrays.asList(parameter(INPUT, true), parameter(SECOND, true)),
                (p, e) -> {
                    e.debug(e.parameter(INPUT) + ":" + e.parameter(SECOND));
                    return null;
                }));
        SpellDocument spell = spell("named");
        spell.put(0, 0, piece("optional"));
        List<String> output = new ArrayList<>();
        compile(registry, spell).execute(output::add);
        assertEquals(Arrays.asList("null:null"), output);
    }

    @Test
    void nonfiniteValuesOfEveryNumberSubtypeFailEvenForAnyParameter() {
        Number custom = new Number() {

            public int intValue() {
                return 0;
            }

            public long longValue() {
                return 0;
            }

            public float floatValue() {
                return Float.POSITIVE_INFINITY;
            }

            public double doubleValue() {
                return Double.NEGATIVE_INFINITY;
            }
        };
        for (Number value : Arrays.asList(Double.NaN, Double.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, custom)) {
            PieceRegistry registry = registry();
            registry.register(
                "psi:nonfinite",
                behavior(PieceBehavior.Kind.CONSTANT, Number.class, Collections.emptyList(), (p, e) -> value));
            registry.register(
                "psi:any",
                behavior(
                    PieceBehavior.Kind.TRICK,
                    Void.class,
                    Arrays.asList(new SpellParameter(INPUT, SpellParameter.Any.class, false, false)),
                    (p, e) -> e.parameter(INPUT)));
            SpellDocument spell = spell("named");
            spell.put(0, 0, piece("any", INPUT, 4));
            spell.put(1, 0, piece("nonfinite"));
            SpellRuntimeException error = assertThrows(
                SpellRuntimeException.class,
                () -> compile(registry, spell).execute(message -> {}));
            assertEquals("psi.spellerror.nan", error.getMessage());
        }
    }

    @Test
    void runtimeErrorsPropagateAndCompiledSpellCanBeReused() {
        PieceRegistry registry = registry();
        AtomicInteger count = new AtomicInteger();
        registry.register(
            "psi:fail_once",
            behavior(PieceBehavior.Kind.TRICK, Void.class, Collections.emptyList(), (p, e) -> {
                if (count.incrementAndGet() == 1) throw new SpellRuntimeException("fixture.error");
                e.debug("recovered");
                return null;
            }));
        SpellDocument spell = spell("named");
        spell.put(0, 0, piece("fail_once"));
        CompiledSpell compiled = compile(registry, spell);
        assertEquals(
            "fixture.error",
            assertThrows(SpellRuntimeException.class, () -> compiled.execute(message -> {})).getMessage());
        List<String> output = new ArrayList<>();
        compiled.execute(output::add);
        assertEquals(Arrays.asList("recovered"), output);
    }

    @Test
    void compiledActionsAreIsolatedFromLaterDocumentAndCompilerChanges() {
        SpellDocument spell = spell("named");
        spell.put(0, 0, piece("read", INPUT, 4));
        spell.put(1, 0, piece("value"));
        SpellCompiler compiler = new SpellCompiler(registry());
        CompiledSpell first = compiler.compile(spell);
        assertNotNull(first);
        spell.put(1, 0, null);
        SpellDocument other = spell("other");
        other.put(0, 0, piece("entry"));
        compiler.compile(other);
        List<String> output = new ArrayList<>();
        first.execute(output::add);
        assertEquals(Arrays.asList("value", "read:7"), output);
    }
}
