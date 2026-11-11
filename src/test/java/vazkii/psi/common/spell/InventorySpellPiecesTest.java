package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;
import static vazkii.psi.common.spell.SpellFixtures.*;

import org.junit.jupiter.api.Test;

import vazkii.psi.api.spell.IClientPredictable;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class InventorySpellPiecesTest {

    @Test
    void inventoryContractsKeepSourceMetadataAndDynamicPorts() {
        PieceRegistry registry = BasicSpellPieces.registry();
        for (String id : new String[] { "trick_change_slot", "selector_item_presence", "selector_item_count" }) {
            PieceBehavior behavior = registry.resolve("psi:" + id);
            assertNotNull(behavior, id);
            boolean change = id.startsWith("trick"), count = id.endsWith("count");
            assertEquals(change ? PieceBehavior.Kind.TRICK : PieceBehavior.Kind.SELECTOR, behavior.kind());
            assertEquals(change ? Void.class : Double.class, behavior.evaluationType());
            assertFalse(behavior instanceof IClientPredictable);
            assertEquals(
                count ? 0 : 1,
                behavior.parameters()
                    .size());
            if (!count) {
                SpellParameter param = behavior.parameters()
                    .get(0);
                assertEquals("psi.spellparam.slot", param.name());
                assertEquals(Number.class, param.requiredType());
                assertEquals(!change, param.canDisable());
                assertFalse(param.requiresConstant());
                assertEquals(SpellParameter.Side.OFF, param.side(piece(id)));
            }
            for (Number value : new Number[] { null, -1D, -.5D, 0D, .25D, 18, Double.NaN, Double.POSITIVE_INFINITY }) {
                PieceBehavior.Evaluation eval = new PieceBehavior.Evaluation() {

                    public Object parameter(String name) {
                        assertEquals("psi.spellparam.slot", name);
                        return value;
                    }

                    public Object withReentryFallback(Object fallback, java.util.function.Supplier<Object> body) {
                        return body.get();
                    }

                    public SpellCompilationException error(String key) {
                        return new SpellCompilationException(key, 3, 4);
                    }
                };
                SpellMetadata meta = new SpellMetadata();
                if (change && (value == null || value.doubleValue() < 0)) {
                    SpellCompilationException error = assertThrows(
                        SpellCompilationException.class,
                        () -> behavior.addToMetadata(piece(id), meta, eval));
                    assertEquals(
                        value == null ? "psi.spellerror.nullparam" : "psi.spellerror.nonpositivevalue",
                        error.getMessage());
                    assertEquals(3, error.x());
                    assertEquals(4, error.y());
                    assertEquals(1, meta.complexity());
                    assertEquals(1, meta.projection());
                } else {
                    behavior.addToMetadata(piece(id), meta, eval);
                    assertEquals(change ? 2 : 1, meta.complexity());
                    assertEquals(change ? 1 : 0, meta.projection());
                    assertEquals(0, meta.cost());
                    assertEquals(0, meta.potency());
                }
            }
        }
        var doc = spell("custom slot");
        doc.put(3, 4, piece("trick_change_slot", "_slot", 4));
        doc.put(4, 4, piece("selector_loopcast_index"));
        SpellCompilationException error = assertThrows(SpellCompilationException.class, () -> compile(registry, doc));
        assertEquals("psi.spellerror.nullparam", error.getMessage());
        assertEquals(3, error.x());
        assertEquals(4, error.y());
        var data = piece("constant_number").data();
        data.setString("constantValue", "18.75");
        doc.put(4, 4, new vazkii.psi.common.legacy.spell.PieceDocument(data));
        SpellContext owner = new SpellContext();
        owner.shiftTargetSlot = false;
        compile(registry, doc)
            .execute(new SpellCastContext(null, null, 0, () -> null, owner), message -> fail(message));
        assertTrue(owner.customTargetSlot);
        assertEquals(18, owner.targetSlot);
        assertFalse(owner.shiftTargetSlot);
    }
}
