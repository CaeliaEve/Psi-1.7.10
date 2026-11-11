package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;
import static vazkii.psi.common.spell.SpellFixtures.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.wrapper.EntityListWrapper;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class CompileConstantsTest {

    private static final String TIME = "psi.spellparam.time";

    @Test
    void wrapperCompilesAndExecutesWithDifferentValues() {
        // A missing registration or a clamp which preserves the target's sign breaks this path.
        PieceRegistry registry = BasicSpellPieces.registry();
        PieceBehavior behavior = registry.resolve("psi:constant_wrapper");
        assertNotNull(behavior, "the real registry must provide wrapper");
        assertEquals(PieceBehavior.Kind.CONSTANT, behavior.kind());
        assertEquals(Double.class, behavior.evaluationType());
        assertEquals(
            2,
            behavior.parameters()
                .size());
        SpellParameter target = behavior.parameters()
            .get(0);
        SpellParameter constant = behavior.parameters()
            .get(1);
        assertEquals("psi.spellparam.target", target.name());
        assertEquals("psi.spellparam.constant", constant.name());
        assertEquals(Number.class, target.requiredType());
        assertEquals(Number.class, constant.requiredType());
        assertFalse(target.canDisable());
        assertFalse(constant.canDisable());
        assertFalse(target.requiresConstant());
        assertTrue(constant.requiresConstant());

        MetadataConsumer consumer = new MetadataConsumer(false);
        registry.register("test:consumer", consumer);
        Object[][] cases = { { "-9", "5", 5D, 5D }, { "9", "-5", -5D, -5D }, { "-2.9", "5", 5D, 2.9D },
            { "9", "0", 0D, 0D } };
        for (Object[] test : cases) {
            consumer.values.clear();
            SpellDocument document = wrapper((String) test[0], (String) test[1]);
            document.put(4, 3, piece("test:consumer", "_time", 2));
            CompiledSpell compiled = roundTrip(registry, document);
            assertEquals(Arrays.asList(test[2]), consumer.values, "metadata must read the bound, not the target");
            assertEquals(
                2,
                compiled.metadata()
                    .complexity());
            List<String> debug = new ArrayList<>();
            assertEquals(
                test[3],
                compiled.execute(debug::add)
                    .result(4, 4));
            assertEquals(Arrays.asList(String.valueOf(test[3])), debug);
        }
    }

    @Test
    void metadataEvaluationRespectsRawConstantsRoutingAndErrorOrder() {
        // Folding sum, validating an unused redirect channel early, or applying runtime finite checks must fail.
        PieceRegistry registry = BasicSpellPieces.registry();
        MetadataConsumer raw = new MetadataConsumer(false);
        registry.register("test:consumer", raw);
        Object[][] constants = { { number("7"), 7D }, { number("bad"), 0D }, { number("123456"), 0D },
            { number(""), 0D }, { piece("constant_pi"), 3.141592653589793D },
            { piece("constant_e"), 2.718281828459045D }, { piece("constant_tau"), 6.283185307179586D },
            { number("NaN"), Double.NaN } };
        for (Object[] test : constants) {
            raw.values.clear();
            CompiledSpell compiled = roundTrip(registry, consuming((PieceDocument) test[0]));
            assertEquals(Arrays.asList(test[1]), raw.values);
            assertInstanceOf(Double.class, raw.values.get(0));
            assertEquals(
                test[1],
                compiled.execute(message -> {})
                    .result(4, 4));
        }
        SpellMetadata legacy = new SpellMetadata();
        raw.addToMetadata(piece("test:consumer"), legacy);
        assertEquals(0, legacy.complexity(), "the old overload contributes nothing for this observer");

        MetadataConsumer positive = new MetadataConsumer(true);
        registry.register("test:positive", positive);
        SpellDocument off = spell("OFF metadata");
        off.put(4, 5, piece("test:positive"));
        assertCompileError(registry, off, "nonpositiveinteger", 4, 5);
        off.put(4, 5, piece("test:positive", "_time", 1));
        assertCompileError(registry, off, "nonpositiveinteger", 4, 5);
        off.put(4, 4, piece("operator_sum", "_number1", 3, "_number2", 4));
        off.put(3, 4, number("1"));
        off.put(5, 4, number("2"));
        positive.values.clear();
        assertCompileError(registry, off, "nonpositiveinteger", 4, 5);
        assertEquals(Collections.singletonList(null), positive.values, "sum must not be folded into constant 3");
        for (PieceDocument bad : Arrays.asList(number("NaN"), piece("constant_pi"))) {
            off.put(4, 4, bad);
            assertCompileError(registry, off, "nonpositiveinteger", 4, 5);
        }

        SpellDocument routed = spell("no walker during metadata");
        routed.put(4, 5, piece("test:positive", "_time", 1));
        routed.put(4, 4, piece("cross_connector", "_from1", 1, "_to1", 2, "_from2", 3, "_to2", 0));
        routed.put(4, 3, number("0"));
        assertCompileError(registry, routed, "nonpositiveinteger", 4, 5);
        routed.put(4, 3, number("2"));
        assertCompileError(registry, routed, "unsetparam", 4, 4);
        routed.put(4, 4, piece("cross_connector", "_from1", 1, "_to1", 2, "_from2", 3, "_to2", 4));
        routed.put(4, 3, piece("connector", "_target", 1));
        routed.put(4, 2, number("2"));
        // Evaluation and formal build share the route, but only build contributes redirect metadata.
        positive.values.clear();
        CompiledSpell legal = roundTrip(registry, routed);
        assertEquals(Arrays.asList(2D), positive.values);
        assertEquals(
            2,
            legal.metadata()
                .complexity());
        assertEquals(
            2,
            legal.metadata()
                .potency());
        routed.put(4, 4, piece("connector", "_target", 1));
        routed.put(4, 3, piece("connector", "_target", 2));
        assertCompileError(registry, routed, "loop", -1, -1);

        registry.register("test:typo", new MetadataConsumer(false) {

            public void addToMetadata(PieceDocument piece, SpellMetadata metadata, Evaluation evaluation) {
                evaluation.parameter("psi.spellparam.typo");
            }
        });
        SpellDocument typo = spell("unknown parameter");
        typo.put(4, 5, piece("test:typo"));
        assertThrows(IllegalArgumentException.class, () -> roundTrip(registry, typo));
    }

    @Test
    void wrapperReentryIsLocalAndCompileDoesNotRunTarget() {
        // A behavior-global guard breaks nesting; missing finally cleanup hides the second routing failure.
        PieceRegistry registry = BasicSpellPieces.registry();
        MetadataConsumer consumer = new MetadataConsumer(true);
        registry.register("test:consumer", consumer);
        int[] targetExecutions = { 0 };
        registry.register(
            "test:dynamic",
            behavior(PieceBehavior.Kind.SELECTOR, Double.class, Collections.emptyList(), (piece, execution) -> {
                targetExecutions[0]++;
                return .9D;
            }, metadata -> {}));
        SpellDocument nested = spell("nested wrappers share behavior");
        nested.put(4, 5, piece("test:consumer", "_time", 1));
        nested.put(4, 4, piece("constant_wrapper", "_target", 3, "_constant", 4));
        nested.put(3, 4, piece("test:dynamic"));
        nested.put(5, 4, piece("constant_wrapper", "_target", 2, "_constant", 4));
        nested.put(5, 5, number("2.9"));
        nested.put(6, 4, number("5"));
        nested.put(4, 3, piece("trick_debug", "_target", 2));
        CompiledSpell compiled = roundTrip(registry, nested);
        assertEquals(Arrays.asList(5D), consumer.values, "nested cells cannot share one active guard");
        assertEquals(0, targetExecutions[0], "metadata must not run the dynamic target");
        List<String> debug = new ArrayList<>();
        SpellExecutionContext result = compiled.execute(debug::add);
        assertEquals(1, targetExecutions[0]);
        assertEquals(2.9D, result.result(5, 4));
        assertEquals(.9D, result.result(4, 4));
        assertEquals(Arrays.asList("0.9"), debug);

        CompiledSpell zero = roundTrip(registry, wrapper("NaN", "0"));
        SpellRuntimeException nan = assertThrows(SpellRuntimeException.class, () -> zero.execute(message -> {}));
        assertEquals("psi.spellerror.nan", nan.getMessage(), "zero must still read target before constant");

        SpellDocument cycle = spell("wrapper cycle");
        cycle.put(4, 5, piece("test:consumer", "_time", 1));
        cycle.put(4, 4, piece("constant_wrapper", "_target", 1, "_constant", 4));
        cycle.put(4, 3, number("2"));
        cycle.put(5, 4, piece("constant_wrapper", "_target", 1, "_constant", 3));
        cycle.put(5, 3, number("3"));
        assertCompileError(registry, cycle, "nonpositiveinteger", 4, 5);
        cycle.put(4, 5, piece("trick_debug", "_target", 1));
        SpellCompilationException dependencyLoop = assertThrows(
            SpellCompilationException.class,
            () -> roundTrip(registry, cycle));
        assertEquals("psi.spellerror.loop", dependencyLoop.getMessage());
        assertTrue(dependencyLoop.x() == 4 || dependencyLoop.x() == 5);
        assertEquals(4, dependencyLoop.y());

        registry.register("test:retry", new MetadataConsumer(false) {

            public void addToMetadata(PieceDocument piece, SpellMetadata metadata, Evaluation evaluation) {
                for (int attempt = 0; attempt < 2; attempt++) {
                    SpellCompilationException loop = assertThrows(
                        SpellCompilationException.class,
                        () -> evaluation.parameter(TIME));
                    assertEquals("psi.spellerror.loop", loop.getMessage());
                    assertEquals(-1, loop.x());
                    assertEquals(-1, loop.y());
                }
                throw evaluation.error("psi.spellerror.nonpositiveinteger");
            }
        });
        SpellDocument retry = consuming(piece("constant_wrapper", "_target", 3, "_constant", 4));
        retry.put(4, 5, piece("test:retry", "_time", 1));
        retry.put(3, 4, number("1"));
        retry.put(5, 4, piece("connector", "_target", 4));
        retry.put(6, 4, piece("connector", "_target", 3));
        assertCompileError(registry, retry, "nonpositiveinteger", 4, 5);
    }

    @Test
    void nearbySelectorsKeepSourceMetadataContract() {
        assertNotNull(
            BasicSpellPieces.registry()
                .resolve("psi:selector_nearby_items"));
        PieceRegistry registry = BasicSpellPieces.registry();
        String[] suffixes = { "items", "living", "players", "falling_blocks", "animals", "enemies", "vehicles" };
        for (String suffix : suffixes) {
            String id = "psi:selector_nearby_" + suffix;
            PieceBehavior nearby = registry.resolve(id);
            assertNotNull(nearby, id);
            assertEquals(PieceBehavior.Kind.SELECTOR, nearby.kind());
            assertEquals(EntityListWrapper.class, nearby.evaluationType());
            assertEquals(
                2,
                nearby.parameters()
                    .size());
            SpellParameter position = nearby.parameters()
                .get(0);
            SpellParameter radius = nearby.parameters()
                .get(1);
            assertEquals("psi.spellparam.position", position.name());
            assertEquals("psi.spellparam.radius", radius.name());
            assertEquals(Vector3.class, position.requiredType());
            assertEquals(Number.class, radius.requiredType());
            assertTrue(position.canDisable());
            assertTrue(radius.canDisable());
            assertFalse(position.requiresConstant());
            assertTrue(radius.requiresConstant());
            PieceDocument selector = piece(id);
            assertEquals(SpellParameter.Side.OFF, position.side(selector));
            assertEquals(SpellParameter.Side.OFF, radius.side(selector));
            assertNull(nearby.evaluate(selector, null));
            SpellMetadata direct = new SpellMetadata();
            nearby.addToMetadata(selector, direct);
            assertEquals(1, direct.complexity());
            assertEquals(0, direct.potency());
            assertEquals(0, direct.cost());
            assertEquals(0, direct.projection());
            assertEquals(0, direct.bandwidth());
            SpellDocument document = spell("nearby defaults");
            document.put(4, 5, piece("trick_debug", "_target", 1));
            document.put(4, 4, selector);
            assertEquals(
                1,
                roundTrip(registry, document).metadata()
                    .complexity());
        }
        SpellDocument document = spell("nearby radius metadata");
        document.put(4, 5, piece("trick_debug", "_target", 1));
        document.put(4, 4, piece("selector_nearby_items", "_radius", 4));
        for (String value : new String[] { "2.5", "80", "NaN" }) {
            document.put(5, 4, number(value));
            assertEquals(
                1,
                roundTrip(registry, document).metadata()
                    .complexity());
        }
        for (String value : new String[] { "0", "-0", "-1" }) {
            document.put(5, 4, number(value));
            assertCompileError(registry, document, "nonpositivevalue", 4, 4);
        }
        document.put(5, 4, piece("operator_sum"));
        assertCompileError(registry, document, "invalidparam", 4, 4);
        PieceBehavior nearby = registry.resolve("psi:selector_nearby_items");
        SpellMetadata partial = new SpellMetadata();
        IllegalStateException failure = new IllegalStateException("radius evaluation");
        PieceBehavior.Evaluation evaluation = new PieceBehavior.Evaluation() {

            public Object parameter(String name) {
                assertEquals("psi.spellparam.radius", name);
                assertEquals(1, partial.complexity());
                throw failure;
            }

            public Object withReentryFallback(Object fallback, java.util.function.Supplier<Object> body) {
                throw new AssertionError();
            }

            public SpellCompilationException error(String key) {
                throw new AssertionError(key);
            }
        };
        assertSame(
            failure,
            assertThrows(
                IllegalStateException.class,
                () -> nearby.addToMetadata(piece("selector_nearby_items"), partial, evaluation)));
    }

    private static SpellDocument consuming(PieceDocument target) {
        SpellDocument document = spell("metadata consumer");
        document.put(4, 5, piece("test:consumer", "_time", 1));
        document.put(4, 4, target);
        return document;
    }

    private static void assertCompileError(PieceRegistry registry, SpellDocument document, String suffix, int x,
        int y) {
        SpellCompilationException error = assertThrows(
            SpellCompilationException.class,
            () -> roundTrip(registry, document));
        assertEquals("psi.spellerror." + suffix, error.getMessage());
        assertEquals(x, error.x());
        assertEquals(y, error.y());
    }

    private static SpellDocument wrapper(String target, String constant) {
        SpellDocument document = spell("wrapper");
        document.put(4, 5, piece("trick_debug", "_target", 1));
        document.put(4, 4, piece("constant_wrapper", "_target", 3, "_constant", 4));
        document.put(3, 4, number(target));
        document.put(5, 4, number(constant));
        return document;
    }

    private static PieceDocument number(String value) {
        NBTTagCompound data = piece("constant_number").data();
        data.setString("constantValue", value);
        return new PieceDocument(data);
    }

    private static CompiledSpell roundTrip(PieceRegistry registry, SpellDocument document) {
        return new SpellCompiler(registry).compile(SpellDocumentCodec.read(SpellDocumentCodec.write(document)));
    }

    /** An interface observer only; it is never part of the production registry. */
    private static class MetadataConsumer implements PieceBehavior {

        final List<Object> values = new ArrayList<>();
        private final boolean positive;

        MetadataConsumer(boolean positive) {
            this.positive = positive;
        }

        public Kind kind() {
            return Kind.TRICK;
        }

        public Class<?> evaluationType() {
            return Void.class;
        }

        public List<SpellParameter> parameters() {
            return Collections.singletonList(new SpellParameter(TIME, Number.class, false, true));
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {}

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata, Evaluation evaluation) {
            Double value = (Double) evaluation.parameter(TIME);
            values.add(value);
            if (positive && (value == null || value <= 0 || value != value.intValue())) {
                throw evaluation.error("psi.spellerror.nonpositiveinteger");
            }
            metadata.addComplexity(1);
            if (positive) metadata.addPotency(value.intValue());
        }

        public Object execute(PieceDocument piece, Execution execution) {
            return null;
        }
    }
}
