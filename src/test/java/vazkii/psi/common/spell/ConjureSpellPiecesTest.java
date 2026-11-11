package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;
import static vazkii.psi.common.spell.SpellFixtures.*;

import org.junit.jupiter.api.Test;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.IClientPredictable;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class ConjureSpellPiecesTest {

    @Test
    void conjureContractsPreserveSourceMetadataAndPorts() {
        PieceRegistry registry = BasicSpellPieces.registry();
        for (String id : new String[] { "trick_conjure_block", "trick_conjure_light",
            "trick_conjure_block_sequence" }) {
            PieceBehavior behavior = registry.resolve("psi:" + id);
            assertNotNull(behavior, id);
            boolean sequence = id.endsWith("sequence"), light = id.endsWith("light");
            assertEquals(PieceBehavior.Kind.TRICK, behavior.kind());
            assertEquals(Void.class, behavior.evaluationType());
            assertFalse(behavior instanceof IClientPredictable);
            String[] names = sequence ? new String[] { "position", "target", "max", "time" }
                : new String[] { "position", "time" };
            assertEquals(
                names.length,
                behavior.parameters()
                    .size());
            for (int i = 0; i < names.length; i++) {
                SpellParameter parameter = behavior.parameters()
                    .get(i);
                assertEquals("psi.spellparam." + names[i], parameter.name());
                assertEquals(
                    names[i].equals("position") || names[i].equals("target") ? Vector3.class : Number.class,
                    parameter.requiredType());
                assertEquals(names[i].equals("time"), parameter.canDisable());
                assertEquals(names[i].equals("max"), parameter.requiresConstant());
                assertEquals(SpellParameter.Side.OFF, parameter.side(piece(id)));
            }
            for (Object[] row : new Object[][] { { null, 0, 0 }, { 0D, 0, 0 }, { -1D, 0, 0 }, { .25D, 3, 13 },
                { 1D, 15, 24 }, { 2.5D, 37, 45 }, { Double.NaN, 0, 0 },
                { Double.POSITIVE_INFINITY, Integer.MAX_VALUE, Integer.MAX_VALUE } }) {
                PieceBehavior.Evaluation eval = new PieceBehavior.Evaluation() {

                    public Object parameter(String key) {
                        assertEquals("psi.spellparam.max", key);
                        return row[0];
                    }

                    public Object withReentryFallback(Object value, java.util.function.Supplier<Object> body) {
                        return body.get();
                    }

                    public SpellCompilationException error(String key) {
                        return new SpellCompilationException(key, 3, 4);
                    }
                };
                SpellMetadata meta = new SpellMetadata();
                if (sequence && (row[0] == null || (Double) row[0] <= 0)) {
                    SpellCompilationException error = assertThrows(
                        SpellCompilationException.class,
                        () -> behavior.addToMetadata(piece(id), meta, eval));
                    assertEquals("psi.spellerror.nonpositivevalue", error.getMessage());
                    assertEquals(3, error.x());
                    assertEquals(4, error.y());
                    assertEquals(0, meta.cost());
                    assertEquals(0, meta.potency());
                } else {
                    behavior.addToMetadata(piece(id), meta, eval);
                    assertEquals(sequence ? row[1] : light ? 25 : 15, meta.potency());
                    assertEquals(sequence ? row[2] : light ? 100 : 20, meta.cost());
                }
                assertEquals(1, meta.complexity());
                assertEquals(1, meta.projection());
            }
        }
    }
}
