package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;
import static vazkii.psi.common.spell.SpellFixtures.*;

import org.junit.jupiter.api.Test;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.IClientPredictable;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class BlockTrickSpellPiecesTest {

    @Test
    void overgrowAndTillExposePositionContractsAndFixedMetadata() {
        PieceRegistry registry = BasicSpellPieces.registry();
        for (String id : new String[] { "trick_overgrow", "trick_till" }) {
            PieceBehavior behavior = registry.resolve("psi:" + id);
            assertNotNull(behavior, id);
            assertEquals(PieceBehavior.Kind.TRICK, behavior.kind());
            assertEquals(Void.class, behavior.evaluationType());
            assertFalse(behavior instanceof IClientPredictable);
            assertEquals(
                1,
                behavior.parameters()
                    .size());
            SpellParameter position = behavior.parameters()
                .get(0);
            assertEquals("psi.spellparam.position", position.name());
            assertEquals(Vector3.class, position.requiredType());
            assertFalse(position.canDisable());
            assertFalse(position.requiresConstant());
            assertEquals(SpellParameter.Side.OFF, position.side(piece(id)));
            SpellDocument doc = spell("native tools");
            doc.put(4, 4, piece(id, "_position", 4));
            doc.put(5, 4, piece("operator_vector_construct"));
            SpellMetadata metadata = new SpellCompiler(registry).compile(doc)
                .metadata();
            assertEquals(id.equals("trick_overgrow") ? 100 : 10, metadata.potency());
            assertEquals(id.equals("trick_overgrow") ? 200 : 10, metadata.cost());
            assertEquals(1, metadata.projection());
            SpellMetadata pieceMetadata = new SpellMetadata();
            behavior.addToMetadata(null, pieceMetadata);
            assertEquals(1, pieceMetadata.complexity());
        }
    }

    @Test
    void explodeAndSmeltBlockPreserveContractsAndMetadata() {
        PieceRegistry registry = BasicSpellPieces.registry();
        for (String id : new String[] { "trick_explode", "trick_smelt_block" }) {
            PieceBehavior behavior = registry.resolve("psi:" + id);
            assertNotNull(behavior, id);
            boolean explode = id.equals("trick_explode");
            assertEquals(PieceBehavior.Kind.TRICK, behavior.kind());
            assertEquals(Void.class, behavior.evaluationType());
            assertFalse(behavior instanceof IClientPredictable);
            assertEquals(
                explode ? 2 : 1,
                behavior.parameters()
                    .size());
            for (int i = 0; i < behavior.parameters()
                .size(); i++) {
                SpellParameter param = behavior.parameters()
                    .get(i);
                assertEquals("psi.spellparam." + (i == 0 ? "position" : "power"), param.name());
                assertEquals(i == 0 ? Vector3.class : Number.class, param.requiredType());
                assertFalse(param.canDisable());
                assertEquals(i == 1, param.requiresConstant());
                assertEquals(SpellParameter.Side.OFF, param.side(piece(id)));
            }
            for (Object[] row : new Object[][] { { null, 0, 0 }, { -1D, 0, 0 }, { 0D, 0, 0 }, { 0.25D, 35, 105 },
                { 0.5D, 35, 105 }, { 1.11D, 77, 233 }, { Double.NaN, 0, 0 },
                { Double.POSITIVE_INFINITY, Integer.MAX_VALUE, Integer.MAX_VALUE } }) {
                Double value = (Double) row[0];
                PieceBehavior.Evaluation input = new PieceBehavior.Evaluation() {

                    public Object parameter(String name) {
                        return value;
                    }

                    public Object withReentryFallback(Object fallback, java.util.function.Supplier<Object> body) {
                        return body.get();
                    }

                    public SpellCompilationException error(String key) {
                        return new SpellCompilationException(key, 4, 4);
                    }
                };
                SpellMetadata metadata = new SpellMetadata();
                if (explode && (value == null || value <= 0)) {
                    SpellCompilationException error = assertThrows(
                        SpellCompilationException.class,
                        () -> behavior.addToMetadata(null, metadata, input));
                    assertEquals("psi.spellerror.nonpositivevalue", error.getMessage());
                    assertEquals(4, error.x());
                    assertEquals(4, error.y());
                } else {
                    behavior.addToMetadata(null, metadata, input);
                    assertEquals(explode ? row[1] : 20, metadata.potency());
                    assertEquals(explode ? row[2] : 80, metadata.cost());
                    assertEquals(1, metadata.complexity());
                    assertEquals(1, metadata.projection());
                }
            }
        }
    }

    @Test
    void blockSequencesPreserveDistinctMaximumContracts() {
        for (boolean smelt : new boolean[] { true, false }) {
            String id = smelt ? "trick_smelt_block_sequence" : "trick_till_sequence";
            PieceBehavior behavior = BasicSpellPieces.registry()
                .resolve("psi:" + id);
            assertNotNull(behavior, id);
            assertEquals(PieceBehavior.Kind.TRICK, behavior.kind());
            assertEquals(Void.class, behavior.evaluationType());
            assertFalse(behavior instanceof IClientPredictable);
            String[] names = { "position", "target", "max" };
            assertEquals(
                3,
                behavior.parameters()
                    .size());
            for (int i = 0; i < 3; i++) {
                SpellParameter param = behavior.parameters()
                    .get(i);
                assertEquals("psi.spellparam." + names[i], param.name());
                assertEquals(i == 2 ? Number.class : Vector3.class, param.requiredType());
                assertFalse(param.canDisable());
                assertEquals(i == 2, param.requiresConstant());
                assertEquals(SpellParameter.Side.OFF, param.side(piece(id)));
            }
            for (Object[] row : new Object[][] { { null, 0, 0, 0, 0 }, { -1D, 0, 0, 0, 0 }, { 0D, 0, 0, 0, 0 },
                { .25D, 5, 48, 2, 6 }, { 1D, 20, 96, 10, 12 }, { 2.5D, 50, 192, 25, 22 }, { Double.NaN, 0, 0, 0, 0 },
                { Double.POSITIVE_INFINITY, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE,
                    Integer.MAX_VALUE } }) {
                Double value = (Double) row[0];
                PieceBehavior.Evaluation evaluation = new PieceBehavior.Evaluation() {

                    public Object parameter(String name) {
                        return value;
                    }

                    public Object withReentryFallback(Object fallback, java.util.function.Supplier<Object> body) {
                        return body.get();
                    }

                    public SpellCompilationException error(String key) {
                        return new SpellCompilationException(key, 4, 4);
                    }
                };
                SpellMetadata meta = new SpellMetadata();
                if (value == null || value <= 0) {
                    SpellCompilationException error = assertThrows(
                        SpellCompilationException.class,
                        () -> behavior.addToMetadata(null, meta, evaluation));
                    assertEquals(
                        value == null && !smelt ? "psi.spellerror.nullparam" : "psi.spellerror.nonpositivevalue",
                        error.getMessage());
                    assertEquals(4, error.x());
                    assertEquals(4, error.y());
                } else {
                    behavior.addToMetadata(null, meta, evaluation);
                    assertEquals(row[smelt ? 1 : 3], meta.potency());
                    assertEquals(row[smelt ? 2 : 4], meta.cost());
                    assertEquals(1, meta.complexity());
                    assertEquals(1, meta.projection());
                }
            }
        }
    }

}
