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

    @Test
    void smeltingHasSourceContractsAndFixedMetadata() {
        PieceRegistry registry = BasicSpellPieces.registry();
        PieceBehavior smelt = registry.resolve("psi:trick_smelt_item");
        assertNotNull(smelt);
        assertEquals(PieceBehavior.Kind.TRICK, smelt.kind());
        assertEquals(Void.class, smelt.evaluationType());
        assertFalse(smelt instanceof IClientPredictable);
        assertEquals(
            1,
            smelt.parameters()
                .size());
        SpellParameter target = smelt.parameters()
            .get(0);
        assertEquals("psi.spellparam.target", target.name());
        assertEquals(Entity.class, target.requiredType());
        assertFalse(target.canDisable());
        assertFalse(target.requiresConstant());
        assertEquals(SpellParameter.Side.OFF, target.side(piece("trick_smelt_item")));
        SpellDocument doc = spell("smelting");
        doc.put(4, 4, piece("trick_smelt_item", "_target", 4));
        doc.put(5, 4, piece("operator_list_index", "_list", 4, "_number", 2));
        doc.put(6, 4, piece("selector_nearby_smeltables"));
        doc.put(5, 5, piece("constant_number"));
        SpellMetadata metadata = new SpellCompiler(registry).compile(doc)
            .metadata();
        assertEquals(80, metadata.potency());
        assertEquals(240, metadata.cost());
        assertEquals(1, metadata.projection());
        PieceBehavior nearby = registry.resolve("psi:selector_nearby_smeltables");
        assertEquals(PieceBehavior.Kind.SELECTOR, nearby.kind());
        assertEquals(EntityListWrapper.class, nearby.evaluationType());
        assertEquals(
            2,
            nearby.parameters()
                .size());
        for (int i = 0; i < 2; i++) {
            SpellParameter param = nearby.parameters()
                .get(i);
            assertEquals(i == 0 ? "psi.spellparam.position" : "psi.spellparam.radius", param.name());
            assertEquals(i == 0 ? Vector3.class : Number.class, param.requiredType());
            assertTrue(param.canDisable());
            assertEquals(i == 1, param.requiresConstant());
        }
        SpellMetadata selectorMetadata = new SpellMetadata();
        nearby.addToMetadata(null, selectorMetadata);
        assertEquals(1, selectorMetadata.complexity());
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
