package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;
import static vazkii.psi.common.spell.SpellFixtures.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;

class SpellCompilerTest {

    @Test
    void nullSpellFails() {
        failure(new SpellCompiler(registry()), null, "nospell", -1, -1);
    }

    @Test
    void emptySpellHasNoTricks() {
        failure(new SpellCompiler(registry()), spell("named"), "notricks", -1, -1);
    }

    @Test
    void constantOnlySpellHasNoTricks() {
        SpellDocument spell = spell("named");
        spell.put(0, 0, piece("value"));
        failure(new SpellCompiler(registry()), spell, "notricks", -1, -1);
    }

    @Test
    void unnamedValidSpellFailsAfterStructure() {
        SpellDocument spell = spell("");
        spell.put(3, 4, piece("entry"));
        failure(new SpellCompiler(registry()), spell, "noname", -1, -1);
    }

    @Test
    void structuralErrorPrecedesMissingName() {
        SpellDocument spell = spell("");
        spell.put(3, 4, piece("read"));
        failure(new SpellCompiler(registry()), spell, "unsetparam", 3, 4);
    }

    @Test
    void requiredOffParameterFailsAtConsumer() {
        SpellDocument spell = spell("named");
        spell.put(3, 4, piece("read", INPUT, 0));
        failure(new SpellCompiler(registry()), spell, "unsetparam", 3, 4);
    }

    @Test
    void emptyTargetFailsAtConsumer() {
        SpellDocument spell = spell("named");
        spell.put(3, 4, piece("read", INPUT, 1));
        failure(new SpellCompiler(registry()), spell, "nullparam", 3, 4);
    }

    @Test
    void outsideGridTargetFailsAtConsumer() {
        SpellDocument spell = spell("named");
        spell.put(0, 0, piece("read", INPUT, 3));
        failure(new SpellCompiler(registry()), spell, "nullparam", 0, 0);
    }

    @Test
    void twoParametersOnSameEnabledSideFail() {
        PieceRegistry registry = registry();
        registry.register(
            "psi:two",
            behavior(
                PieceBehavior.Kind.TRICK,
                Void.class,
                Arrays.asList(parameter(INPUT, false), parameter(SECOND, false)),
                (p, e) -> null));
        SpellDocument spell = spell("named");
        spell.put(3, 4, piece("two", INPUT, 4, SECOND, 4));
        spell.put(4, 4, piece("value"));
        failure(new SpellCompiler(registry), spell, "samesideparams", 3, 4);
    }

    @Test
    void wrongEvaluationTypeFailsAtConsumer() {
        SpellDocument spell = spell("named");
        spell.put(3, 4, piece("read", INPUT, 4));
        spell.put(4, 4, piece("text"));
        failure(new SpellCompiler(registry()), spell, "invalidparam", 3, 4);
    }

    @Test
    void constantRequirementRejectsMatchingOperator() {
        PieceRegistry registry = registry();
        registry.register(
            "psi:constant_read",
            behavior(
                PieceBehavior.Kind.TRICK,
                Void.class,
                Arrays.asList(new SpellParameter(INPUT, Number.class, false, true)),
                (p, e) -> null));
        SpellDocument spell = spell("named");
        spell.put(3, 4, piece("constant_read", INPUT, 4));
        spell.put(4, 4, piece("operator", INPUT, 4));
        spell.put(5, 4, piece("value"));
        failure(new SpellCompiler(registry), spell, "invalidparam", 3, 4);
    }

    @Test
    void reachableOperatorCycleFailsWithoutStackOverflow() {
        SpellDocument spell = spell("named");
        spell.put(0, 1, piece("read", INPUT, 4));
        spell.put(1, 1, piece("operator", INPUT, 4));
        spell.put(2, 1, piece("operator", INPUT, 3));
        failure(new SpellCompiler(registry()), spell, "loop", 1, 1);
    }

    @Test
    void unknownUnreferencedPieceFailsWithoutRewritingDocument() {
        SpellDocument spell = spell("named");
        PieceDocument unknown = piece("foreign:unknown");
        spell.put(8, 8, unknown);
        spell.put(0, 0, piece("entry"));
        failure(new SpellCompiler(registry()), spell, "unknown_piece", 8, 8);
        assertEquals(
            unknown.data(),
            spell.get(8, 8)
                .data());
    }

    @Test
    void disabledUnreferencedPieceIsCheckedByCanonicalId() {
        SpellDocument spell = spell("named");
        spell.put(8, 8, piece("_value"));
        spell.put(0, 0, piece("entry"));
        failure(new SpellCompiler(registry(), availability("psi:value", null)), spell, "disabled_piece", 8, 8);
    }

    @Test
    void lockedUnreferencedPieceFails() {
        SpellDocument spell = spell("named");
        spell.put(8, 8, piece("value"));
        spell.put(0, 0, piece("entry"));
        failure(new SpellCompiler(registry(), availability(null, "psi:value")), spell, "locked_piece", 8, 8);
    }

    @Test
    void availabilityChecksWholeGridInSourceReverseScanOrder() {
        SpellDocument spell = spell("named");
        spell.put(8, 0, piece("value"));
        spell.put(0, 1, piece("entry"));
        failure(new SpellCompiler(registry(), availability("psi:entry", "psi:value")), spell, "disabled_piece", 0, 1);
    }

    @Test
    void entryOutputUsesSourceRowThenColumnOrderIncludingModifier() {
        PieceRegistry registry = registry();
        for (String id : Arrays.asList("a", "b", "modifier")) {
            registry.register(
                "psi:" + id,
                behavior(
                    id.equals("modifier") ? PieceBehavior.Kind.MODIFIER : PieceBehavior.Kind.TRICK,
                    Void.class,
                    Collections.emptyList(),
                    (p, e) -> {
                        e.debug(id);
                        return null;
                    }));
        }
        SpellDocument spell = spell("named");
        spell.put(8, 0, piece("b"));
        spell.put(0, 1, piece("modifier"));
        spell.put(4, 0, piece("a"));
        List<String> output = new ArrayList<>();
        compile(registry, spell).execute(output::add);
        assertEquals(Arrays.asList("a", "b", "modifier"), output);
    }

    @Test
    void modifierAloneIsAnExecutionEntry() {
        PieceRegistry registry = registry();
        registry.register(
            "psi:modifier",
            behavior(PieceBehavior.Kind.MODIFIER, Void.class, Collections.emptyList(), (p, e) -> {
                e.debug("modifier");
                return null;
            }));
        SpellDocument spell = spell("named");
        spell.put(5, 5, piece("modifier"));
        List<String> output = new ArrayList<>();
        compile(registry, spell).execute(output::add);
        assertEquals(Arrays.asList("modifier"), output);
    }

    @Test
    void sharedDependencyExecutesOnceBeforeBothEntries() {
        SpellDocument spell = sharedSpell();
        List<String> output = new ArrayList<>();
        compile(registry(), spell).execute(output::add);
        assertEquals(Arrays.asList("value", "read:7", "read:7"), output);
    }

    @Test
    void sharedActionMoveAlsoRevisitsItsDependencies() {
        SpellDocument spell = spell("named");
        spell.put(0, 0, piece("read", INPUT, 4));
        spell.put(1, 0, piece("operator", INPUT, 2));
        spell.put(1, 1, piece("value"));
        spell.put(1, 2, piece("read", INPUT, 1));
        List<String> output = new ArrayList<>();
        compile(registry(), spell).execute(output::add);
        assertEquals(Arrays.asList("value", "operator", "read:7", "read:7"), output);
    }

    @Test
    void independentSiblingDependenciesExecuteBeforeTheirConsumer() {
        PieceRegistry registry = registry();
        registry.register(
            "psi:first",
            behavior(PieceBehavior.Kind.CONSTANT, Integer.class, Collections.emptyList(), (p, e) -> {
                e.debug("first");
                return 11;
            }));
        registry.register(
            "psi:second",
            behavior(PieceBehavior.Kind.CONSTANT, Integer.class, Collections.emptyList(), (p, e) -> {
                e.debug("second");
                return 23;
            }));
        registry.register(
            "psi:consume_two",
            behavior(
                PieceBehavior.Kind.TRICK,
                Void.class,
                Arrays.asList(parameter(INPUT, false), parameter(SECOND, false)),
                (p, e) -> {
                    e.debug("consumer:" + e.parameter(INPUT) + ":" + e.parameter(SECOND));
                    return null;
                }));
        SpellDocument spell = spell("named");
        spell.put(3, 4, piece("first"));
        spell.put(4, 4, piece("consume_two", INPUT, 3, SECOND, 4));
        spell.put(5, 4, piece("second"));
        List<String> output = new ArrayList<>();
        compile(registry, spell).execute(output::add);
        assertEquals(3, output.size());
        assertTrue(
            output.subList(0, 2)
                .containsAll(Arrays.asList("first", "second")));
        assertEquals("consumer:11:23", output.get(2));
    }

    @Test
    void allFiveMetadataContributionsCountEachReachableCellOnce() {
        SpellDocument spell = sharedSpell();
        spell.put(8, 8, piece("value"));
        SpellMetadata metadata = compile(registry(), spell).metadata();
        assertAll(
            () -> assertEquals(3, metadata.complexity()),
            () -> assertEquals(6, metadata.potency()),
            () -> assertEquals(9, metadata.cost()),
            () -> assertEquals(12, metadata.projection()),
            () -> assertEquals(24, metadata.bandwidth()));
    }

    @Test
    void negativeCostFailsAfterBuildingTheExecutionGraph() {
        PieceRegistry registry = registry();
        registry.register(
            "psi:negative_cost",
            behavior(
                PieceBehavior.Kind.TRICK,
                Void.class,
                Collections.emptyList(),
                (p, e) -> null,
                metadata -> metadata.addCost(-1)));
        SpellDocument spell = spell("named");
        spell.put(2, 3, piece("negative_cost"));
        failure(new SpellCompiler(registry), spell, "statoverflow", -1, -1);
    }

    @Test
    void negativePotencyFailsAfterBuildingTheExecutionGraph() {
        PieceRegistry registry = registry();
        registry.register(
            "psi:negative_potency",
            behavior(
                PieceBehavior.Kind.TRICK,
                Void.class,
                Collections.emptyList(),
                (p, e) -> null,
                metadata -> metadata.addPotency(-1)));
        SpellDocument spell = spell("named");
        spell.put(2, 3, piece("negative_potency"));
        failure(new SpellCompiler(registry), spell, "statoverflow", -1, -1);
    }

    static SpellDocument sharedSpell() {
        SpellDocument spell = spell("named");
        spell.put(0, 1, piece("read", INPUT, 4));
        spell.put(1, 1, piece("value"));
        spell.put(2, 1, piece("read", INPUT, 3));
        return spell;
    }

    static void failure(SpellCompiler compiler, SpellDocument spell, String suffix, int x, int y) {
        SpellCompilationException exception = assertThrows(
            SpellCompilationException.class,
            () -> compiler.compile(spell));
        assertAll(
            () -> assertEquals("psi.spellerror." + suffix, exception.getMessage()),
            () -> assertEquals(x, exception.x()),
            () -> assertEquals(y, exception.y()));
    }

    private static SpellCompiler.Availability availability(String disabled, String locked) {
        return new SpellCompiler.Availability() {

            public boolean enabled(String id) {
                return !id.equals(disabled);
            }

            public boolean unlocked(String id) {
                return !id.equals(locked);
            }
        };
    }
}
