package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;
import static vazkii.psi.common.spell.SpellFixtures.*;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.IClientPredictable;
import vazkii.psi.api.spell.wrapper.EntityListWrapper;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class EntityTrickSpellPiecesTest {

    @Test
    void exodusAndIgnitePreserveContractsAndMetadataArithmetic() {
        PieceRegistry registry = BasicSpellPieces.registry();
        for (boolean exodus : new boolean[] { true, false }) {
            String id = exodus ? "trick_mass_exodus" : "trick_ignite";
            PieceBehavior behavior = registry.resolve("psi:" + id);
            assertNotNull(behavior, id);
            assertEquals(PieceBehavior.Kind.TRICK, behavior.kind());
            assertEquals(Void.class, behavior.evaluationType());
            assertFalse(behavior instanceof IClientPredictable);
            String[] names = exodus ? new String[] { "target", "position", "speed" }
                : new String[] { "target", "time" };
            Class<?>[] types = exodus ? new Class<?>[] { EntityListWrapper.class, Vector3.class, Number.class }
                : new Class<?>[] { Entity.class, Number.class };
            assertEquals(
                names.length,
                behavior.parameters()
                    .size());
            for (int i = 0; i < names.length; i++) {
                SpellParameter parameter = behavior.parameters()
                    .get(i);
                assertEquals("psi.spellparam." + names[i], parameter.name());
                assertEquals(types[i], parameter.requiredType());
                assertFalse(parameter.canDisable());
                assertEquals(i == names.length - 1, parameter.requiresConstant());
                assertEquals(SpellParameter.Side.OFF, parameter.side(piece(id)));
            }
            Object[][] rows = exodus
                ? new Object[][] { { "1", 100, 100 }, { "-0.5", 50, 50 }, { "0", 0, 1 }, { "NaN", 0, 0 },
                    { "1e999", Integer.MAX_VALUE, Integer.MAX_VALUE } }
                : new Object[][] { { "1", 40, 65 }, { "3", 120, 195 }, { "1e9", 1345294336, 575490560 } };
            for (Object[] row : rows) {
                SpellMetadata metadata = new SpellCompiler(registry).compile(graph(exodus, (String) row[0]))
                    .metadata();
                assertEquals(row[1], metadata.potency());
                assertEquals(row[2], metadata.cost());
                assertEquals(1, metadata.projection());
                assertFalse(metadata.getFlag("psi.addmotion"));
            }
            SpellMetadata metadata = new SpellMetadata();
            PieceBehavior.Evaluation missing = new PieceBehavior.Evaluation() {

                public Object parameter(String name) {
                    return null;
                }

                public Object withReentryFallback(Object fallback, java.util.function.Supplier<Object> body) {
                    return body.get();
                }

                public SpellCompilationException error(String key) {
                    return new SpellCompilationException(key, 4, 4);
                }
            };
            if (exodus) {
                behavior.addToMetadata(null, metadata, missing);
                assertEquals(100, metadata.potency());
                assertEquals(100, metadata.cost());
            } else {
                assertEquals(
                    "psi.spellerror.nonpositiveinteger",
                    assertThrows(SpellCompilationException.class, () -> behavior.addToMetadata(null, metadata, missing))
                        .getMessage());
                for (String invalid : new String[] { "0", "-1", "0.5", "NaN", "1e999" }) {
                    SpellCompilationException error = assertThrows(
                        SpellCompilationException.class,
                        () -> new SpellCompiler(registry).compile(graph(false, invalid)));
                    assertEquals("psi.spellerror.nonpositiveinteger", error.getMessage());
                    assertEquals(4, error.x());
                    assertEquals(4, error.y());
                }
            }
        }
    }

    private static SpellDocument graph(boolean exodus, String value) {
        SpellDocument doc = spell("entity trick");
        doc.put(
            4,
            4,
            piece(
                exodus ? "trick_mass_exodus" : "trick_ignite",
                "_target",
                4,
                exodus ? "_speed" : "_time",
                2,
                "_position",
                1));
        doc.put(5, 4, piece(exodus ? "operator_list_add" : "selector_caster", "_target", 4));
        if (exodus) {
            doc.put(6, 4, piece("selector_caster"));
            doc.put(4, 3, piece("operator_vector_construct"));
        }
        NBTTagCompound number = piece("constant_number").data();
        number.setString("constantValue", value);
        doc.put(4, 5, new PieceDocument(number));
        return doc;
    }
}
