package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;
import static vazkii.psi.common.spell.SpellFixtures.*;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class AddMotionSpellPiecesTest {

    @Test
    void motionMetadataPreservesSignedSpeedAndSingleDiscount() {
        PieceRegistry registry = BasicSpellPieces.registry();
        for (String id : new String[] { "trick_add_motion", "trick_mass_add_motion" }) {
            PieceBehavior behavior = registry.resolve("psi:" + id);
            assertNotNull(behavior, id);
            assertEquals(PieceBehavior.Kind.TRICK, behavior.kind());
            assertEquals(Void.class, behavior.evaluationType());
            assertEquals(
                3,
                behavior.parameters()
                    .size());
            for (SpellParameter parameter : behavior.parameters()) {
                assertFalse(parameter.canDisable());
                assertEquals(
                    parameter.name()
                        .endsWith("speed"),
                    parameter.requiresConstant());
                assertEquals(SpellParameter.Side.OFF, parameter.side(piece(id)));
            }
        }
        Object[][] cases = { { "1", 50, 87 }, { "-1", 50, 87 }, { "0", 0, 1 }, { "0.5", 25, 42 }, { "NaN", 0, 0 },
            { "1e999", Integer.MAX_VALUE, Integer.MAX_VALUE } };
        for (Object[] row : cases) {
            SpellMetadata m = new SpellCompiler(registry).compile(motion((String) row[0]))
                .metadata();
            assertEquals(row[1], m.potency());
            assertEquals(row[2], m.cost());
            assertTrue(m.getFlag("psi.addmotion"));
            assertEquals(1, m.projection());
        }
        SpellMetadata m = new SpellMetadata();
        PieceBehavior.Evaluation evaluation = new PieceBehavior.Evaluation() {

            public Object parameter(String name) {
                assertEquals("psi.spellparam.speed", name);
                return null;
            }

            public Object withReentryFallback(Object fallback, java.util.function.Supplier<Object> body) {
                return body.get();
            }

            public SpellCompilationException error(String key) {
                return new SpellCompilationException(key);
            }
        };
        PieceBehavior single = registry.resolve("psi:trick_add_motion");
        single.addToMetadata(null, m, evaluation);
        single.addToMetadata(null, m, evaluation);
        assertEquals(100, m.potency());
        assertEquals(177, m.cost());
        SpellMetadata mass = new SpellMetadata();
        registry.resolve("psi:trick_mass_add_motion")
            .addToMetadata(null, mass, evaluation);
        assertEquals(90, mass.potency());
        assertEquals(105, mass.cost());
        assertFalse(mass.getFlag("psi.addmotion"));
    }

    private static SpellDocument motion(String speed) {
        SpellDocument document = spell("motion");
        document.put(4, 4, piece("trick_add_motion", "_target", 4, "_direction", 1, "_speed", 2));
        document.put(5, 4, piece("selector_caster"));
        document.put(4, 3, piece("operator_vector_construct", "_y", 1));
        NBTTagCompound axis = piece("constant_number").data();
        axis.setString("constantValue", "1");
        document.put(4, 2, new PieceDocument(axis));
        NBTTagCompound value = piece("constant_number").data();
        value.setString("constantValue", speed);
        document.put(4, 5, new PieceDocument(value));
        return document;
    }
}
