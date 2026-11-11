package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;
import static vazkii.psi.common.spell.SpellFixtures.*;

import org.junit.jupiter.api.Test;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.IClientPredictable;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class PlacementSpellPiecesTest {

    @Test
    void directionRulesAndMutableSlotStateRemainIsolated() {
        double inf = Double.POSITIVE_INFINITY;
        double[][] vectors = { { 0, 0, 0 }, { 1, 1, 0 }, { -1, -1, 0 }, { 1, 0, 1 }, { Double.MIN_VALUE, 0, 0 },
            { Double.NaN, 1, 0 }, { inf, 0, 0 }, { inf, inf, 0 }, { 0, 1, 0 }, { 0, 0, -1 } };
        net.minecraftforge.common.util.ForgeDirection[] expected = {
            net.minecraftforge.common.util.ForgeDirection.NORTH, net.minecraftforge.common.util.ForgeDirection.UP,
            net.minecraftforge.common.util.ForgeDirection.DOWN, net.minecraftforge.common.util.ForgeDirection.SOUTH,
            net.minecraftforge.common.util.ForgeDirection.NORTH, net.minecraftforge.common.util.ForgeDirection.NORTH,
            net.minecraftforge.common.util.ForgeDirection.EAST, net.minecraftforge.common.util.ForgeDirection.NORTH,
            net.minecraftforge.common.util.ForgeDirection.UP, net.minecraftforge.common.util.ForgeDirection.NORTH };
        for (int i = 0; i < vectors.length; i++) assertEquals(
            expected[i],
            vazkii.psi.common.spell.base.PlacementSpellPieces
                .nearestDirection(vectors[i][0], vectors[i][1], vectors[i][2]));
        PieceRegistry registry = BasicSpellPieces.registry();
        var doc = spell("independent slots");
        doc.put(4, 4, piece("trick_switch_target_slot", "_position", 4));
        var value = piece("constant_number").data();
        value.setString("constantValue", "7");
        doc.put(5, 4, new vazkii.psi.common.legacy.spell.PieceDocument(value));
        CompiledSpell compiled = compile(registry, doc);
        SpellContext first = compiled.execute(s -> {})
            .castContext()
            .slotContext();
        assertEquals(7, first.targetSlot);
        assertFalse(first.shiftTargetSlot);
        first.customTargetSlot = true;
        SpellContext second = compiled.execute(s -> {})
            .castContext()
            .slotContext();
        assertNotSame(first, second);
        assertFalse(second.customTargetSlot);
        assertEquals(1, SpellCastContext.EMPTY.slotContext().targetSlot);
        SpellContext owner = new SpellContext();
        owner.customTargetSlot = true;
        var cast = new SpellCastContext(null, null, 0, () -> null, owner);
        compiled.execute(cast, s -> {});
        assertEquals(7, owner.targetSlot);
        assertTrue(owner.customTargetSlot);
        owner.setSpell(doc);
        assertEquals(7, owner.targetSlot);
        doc.put(4, 4, piece("trick_switch_target_slot", "_position", 4, "_shift", 1));
        SpellCompilationException error = assertThrows(SpellCompilationException.class, () -> compile(registry, doc));
        assertEquals("psi.spellerror.exclusiveparams", error.getMessage());
        assertEquals(4, error.x());
        assertEquals(4, error.y());
    }

    @Test
    void placementContractsAndMetadataFollowSource() {
        PieceRegistry registry = BasicSpellPieces.registry();
        for (boolean sequence : new boolean[] { false, true }) {
            String id = sequence ? "trick_place_in_sequence" : "trick_place_block";
            PieceBehavior behavior = registry.resolve("psi:" + id);
            assertNotNull(behavior, id);
            assertEquals(PieceBehavior.Kind.TRICK, behavior.kind());
            assertEquals(Void.class, behavior.evaluationType());
            assertFalse(behavior instanceof IClientPredictable);
            String[] names = sequence ? new String[] { "position", "target", "max", "direction" }
                : new String[] { "position", "direction" };
            assertEquals(
                names.length,
                behavior.parameters()
                    .size());
            for (int i = 0; i < names.length; i++) {
                SpellParameter p = behavior.parameters()
                    .get(i);
                assertEquals("psi.spellparam." + names[i], p.name());
                assertEquals(sequence && i == 2 ? Number.class : Vector3.class, p.requiredType());
                assertEquals(names[i].equals("direction"), p.canDisable());
                assertEquals(names[i].equals("max"), p.requiresConstant());
                assertEquals(SpellParameter.Side.OFF, p.side(piece(id)));
            }
            for (Object[] row : new Object[][] { { null, 0, 0 }, { 0D, 0, 0 }, { -1D, 0, 0 }, { .25D, 2, 5 },
                { 1D, 8, 9 }, { 2.5D, 20, 18 }, { Double.NaN, 0, 0 },
                { Double.POSITIVE_INFINITY, Integer.MAX_VALUE, Integer.MAX_VALUE } }) {
                Double max = (Double) row[0];
                PieceBehavior.Evaluation input = new PieceBehavior.Evaluation() {

                    public Object parameter(String name) {
                        return max;
                    }

                    public Object withReentryFallback(Object fallback, java.util.function.Supplier<Object> body) {
                        return body.get();
                    }

                    public SpellCompilationException error(String key) {
                        return new SpellCompilationException(key, 4, 4);
                    }
                };
                SpellMetadata meta = new SpellMetadata();
                if (sequence && (max == null || max <= 0)) {
                    SpellCompilationException error = assertThrows(
                        SpellCompilationException.class,
                        () -> behavior.addToMetadata(null, meta, input));
                    assertEquals("psi.spellerror.nonpositivevalue", error.getMessage());
                } else {
                    behavior.addToMetadata(null, meta, input);
                    assertEquals(sequence ? row[1] : 8, meta.potency());
                    assertEquals(sequence ? row[2] : 8, meta.cost());
                    assertEquals(1, meta.complexity());
                    assertEquals(1, meta.projection());
                }
            }
        }
        PieceBehavior swap = registry.resolve("psi:trick_switch_target_slot");
        assertNotNull(swap);
        assertFalse(swap instanceof IClientPredictable);
        assertEquals(PieceBehavior.Kind.TRICK, swap.kind());
        assertEquals(Void.class, swap.evaluationType());
        assertEquals(
            2,
            swap.parameters()
                .size());
        for (int i = 0; i < 2; i++) {
            SpellParameter p = swap.parameters()
                .get(i);
            assertEquals(i == 0 ? "psi.spellparam.position" : "psi.spellparam.shift", p.name());
            assertEquals(Number.class, p.requiredType());
            assertTrue(p.canDisable());
            assertFalse(p.requiresConstant());
        }
        SpellMetadata meta = new SpellMetadata();
        swap.addToMetadata(piece("trick_switch_target_slot"), meta);
        assertEquals(1, meta.complexity());
        assertEquals(0, meta.projection());
        assertEquals(0, meta.potency());
        assertEquals(0, meta.cost());
        assertEquals(
            "psi.spellerror.exclusiveparams",
            assertThrows(
                SpellCompilationException.class,
                () -> swap
                    .addToMetadata(piece("trick_switch_target_slot", "_position", 4, "_shift", 1), new SpellMetadata()))
                        .getMessage());
    }
}
