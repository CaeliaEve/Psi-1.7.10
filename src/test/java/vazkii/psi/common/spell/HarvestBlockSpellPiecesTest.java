package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;
import static vazkii.psi.common.spell.SpellFixtures.*;

import org.junit.jupiter.api.Test;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.IClientPredictable;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class HarvestBlockSpellPiecesTest {

    @Test
    void harvestContractsAndMetadataFollowSource() {
        PieceRegistry registry = BasicSpellPieces.registry();
        for (boolean sequence : new boolean[] { false, true }) {
            String id = sequence ? "trick_break_in_sequence" : "trick_break_block";
            PieceBehavior behavior = registry.resolve("psi:" + id);
            assertNotNull(behavior, id);
            assertEquals(PieceBehavior.Kind.TRICK, behavior.kind());
            assertEquals(Void.class, behavior.evaluationType());
            assertFalse(behavior instanceof IClientPredictable);
            String[] names = sequence ? new String[] { "position", "target", "max" } : new String[] { "position" };
            assertEquals(
                names.length,
                behavior.parameters()
                    .size());
            for (int i = 0; i < names.length; i++) {
                SpellParameter param = behavior.parameters()
                    .get(i);
                assertEquals("psi.spellparam." + names[i], param.name());
                assertEquals(i == 2 ? Number.class : Vector3.class, param.requiredType());
                assertFalse(param.canDisable());
                assertEquals(i == 2, param.requiresConstant());
                assertEquals(SpellParameter.Side.OFF, param.side(piece(id)));
            }
            for (Object[] row : new Object[][] { { null, 0, 0 }, { -1D, 0, 0 }, { 0D, 0, 0 }, { 0.25D, 5, 33 },
                { 1D, 20, 60 }, { 2.5D, 50, 112 }, { Double.NaN, 0, 0 },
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
                SpellMetadata meta = new SpellMetadata();
                if (sequence && (value == null || value <= 0)) {
                    SpellCompilationException error = assertThrows(
                        SpellCompilationException.class,
                        () -> behavior.addToMetadata(null, meta, input));
                    assertEquals("psi.spellerror.nonpositivevalue", error.getMessage());
                    assertEquals(4, error.x());
                    assertEquals(4, error.y());
                } else {
                    behavior.addToMetadata(null, meta, input);
                    assertEquals(sequence ? row[1] : 20, meta.potency());
                    assertEquals(sequence ? row[2] : 50, meta.cost());
                    assertEquals(1, meta.complexity());
                    assertEquals(1, meta.projection());
                }
            }
        }
    }

    @Test
    void rayTraversalPreservesTruncationSignedZeroAndTieOrder() {
        assertTrue(
            vazkii.psi.api.internal.MathHelper.getBlocksAlongRay((Vector3) null, null, 0)
                .isEmpty());
        assertEquals(
            java.util.Arrays.asList(new net.minecraft.util.ChunkCoordinates(0, 2, 0)),
            ray(new Vector3(-0.25, 2.5, 0.25), new Vector3(-0.25, 2.5, 0.25), 3));
        assertEquals(
            java.util.Arrays.asList(new net.minecraft.util.ChunkCoordinates(-1, 0, 0)),
            ray(new Vector3(-0.25, -0D, 0), new Vector3(-0.25, 0D, 0), 2));
        assertEquals(
            java.util.Arrays.asList(new net.minecraft.util.ChunkCoordinates(0, 0, 0)),
            ray(new Vector3(Double.NaN, -0.25, 0.25), new Vector3(Double.NaN, -0.25, 0.25), 2));
        assertEquals(
            java.util.Arrays.asList(
                new net.minecraft.util.ChunkCoordinates(0, 0, 0),
                new net.minecraft.util.ChunkCoordinates(0, 0, 1),
                new net.minecraft.util.ChunkCoordinates(0, 1, 1),
                new net.minecraft.util.ChunkCoordinates(1, 1, 1)),
            ray(new Vector3(.5, .5, .5), new Vector3(3, 3, 3), 4));
        assertEquals(
            java.util.Arrays.asList(
                new net.minecraft.util.ChunkCoordinates(-1, 0, 0),
                new net.minecraft.util.ChunkCoordinates(-2, 0, 0)),
            ray(new Vector3(-.25, 0, 0), new Vector3(-3, 0, 0), 2));
        assertEquals(5F, vazkii.psi.api.internal.MathHelper.pointDistancePlane(0, 0, 3, 4));
        assertEquals(3D, vazkii.psi.api.internal.MathHelper.pointDistanceSpace(0, 0, 0, 1, 2, 2));
    }

    private static java.util.List<net.minecraft.util.ChunkCoordinates> ray(Vector3 start, Vector3 end, int max) {
        return new java.util.ArrayList<>(vazkii.psi.api.internal.MathHelper.getBlocksAlongRay(start, end, max));
    }
}
