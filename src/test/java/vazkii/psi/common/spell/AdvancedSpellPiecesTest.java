package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class AdvancedSpellPiecesTest {

    @Test
    void registersDetonateRulerAndParticleTrailWithSourceShapes() {
        PieceRegistry registry = BasicSpellPieces.registry();

        PieceBehavior detonate = registry.resolve("psi:trick_detonate");
        assertNotNull(detonate);
        assertEquals(PieceBehavior.Kind.TRICK, detonate.kind());
        assertEquals(Void.class, detonate.evaluationType());
        assertEquals(1, detonate.parameters().size());
        assertEquals(Number.class, detonate.parameters().get(0).requiredType());

        PieceBehavior ruler = registry.resolve("psi:selector_ruler_vector");
        assertNotNull(ruler);
        assertEquals(PieceBehavior.Kind.SELECTOR, ruler.kind());
        assertEquals(Vector3.class, ruler.evaluationType());
        assertEquals(0, ruler.parameters().size());

        PieceBehavior trail = registry.resolve("psi:trick_particle_trail");
        assertNotNull(trail);
        assertEquals(PieceBehavior.Kind.TRICK, trail.kind());
        assertEquals(Void.class, trail.evaluationType());
        assertEquals(4, trail.parameters().size());
        assertEquals(Vector3.class, trail.parameters().get(0).requiredType());
        assertEquals(Vector3.class, trail.parameters().get(1).requiredType());
        assertEquals(Number.class, trail.parameters().get(2).requiredType());
        assertEquals(Number.class, trail.parameters().get(3).requiredType());
        for (SpellParameter parameter : trail.parameters()) {
            assertEquals(SpellParameter.Side.OFF, parameter.side(new PieceDocument(new NBTTagCompound())));
        }
    }
}
