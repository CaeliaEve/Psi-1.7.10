package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;
import static vazkii.psi.common.spell.SpellFixtures.*;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import vazkii.psi.api.spell.wrapper.EntityListWrapper;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class BlinkSpellPiecesTest {

    @Test
    void bothBlinksPreserveDistanceMetadataAndNoMinimumCost() {
        PieceRegistry registry = BasicSpellPieces.registry();
        for (boolean mass : new boolean[] { false, true }) {
            String id = mass ? "trick_mass_blink" : "trick_blink";
            PieceBehavior behavior = registry.resolve("psi:" + id);
            assertNotNull(behavior, id);
            assertEquals(PieceBehavior.Kind.TRICK, behavior.kind());
            assertEquals(Void.class, behavior.evaluationType());
            assertEquals(
                2,
                behavior.parameters()
                    .size());
            for (int i = 0; i < 2; i++) {
                SpellParameter parameter = behavior.parameters()
                    .get(i);
                assertEquals("psi.spellparam." + (i == 0 ? "target" : "distance"), parameter.name());
                assertEquals(
                    i == 1 ? Number.class : mass ? EntityListWrapper.class : Entity.class,
                    parameter.requiredType());
                assertFalse(parameter.canDisable());
                assertEquals(i == 1, parameter.requiresConstant());
                assertEquals(SpellParameter.Side.OFF, parameter.side(piece(id)));
            }
            Object[][] cases = { { "1", mass ? 80 : 30, mass ? 100 : 40 }, { "-0.5", mass ? 40 : 15, mass ? 50 : 20 },
                { "0", 0, 0 }, { "NaN", 0, 0 }, { "1e999", Integer.MAX_VALUE, Integer.MAX_VALUE } };
            for (Object[] row : cases) {
                SpellMetadata metadata = new SpellCompiler(registry).compile(blink(mass, (String) row[0]))
                    .metadata();
                assertEquals(row[1], metadata.potency());
                assertEquals(row[2], metadata.cost());
                assertEquals(1, metadata.projection());
            }
            SpellDocument dynamic = blink(mass, "1");
            dynamic.put(4, 3, piece("selector_time"));
            assertThrows(
                SpellCompilationException.class,
                () -> new SpellCompiler(registry).compile(dynamic),
                "distance requires a constant");
            SpellMetadata metadata = new SpellMetadata();
            behavior.addToMetadata(null, metadata, new PieceBehavior.Evaluation() {

                public Object parameter(String name) {
                    assertEquals("psi.spellparam.distance", name);
                    return null;
                }

                public Object withReentryFallback(Object fallback, java.util.function.Supplier<Object> body) {
                    return body.get();
                }

                public SpellCompilationException error(String key) {
                    return new SpellCompilationException(key);
                }
            });
            assertEquals(mass ? 80 : 30, metadata.potency(), "null static evaluation defaults distance to one");
            assertEquals(mass ? 100 : 40, metadata.cost());
        }
    }

    private static SpellDocument blink(boolean mass, String distance) {
        SpellDocument document = spell("blink");
        document.put(4, 4, piece(mass ? "trick_mass_blink" : "trick_blink", "_target", 4, "_distance", 1));
        document.put(5, 4, piece(mass ? "operator_list_add" : "selector_caster", "_target", 4));
        if (mass) document.put(6, 4, piece("selector_caster"));
        NBTTagCompound value = piece("constant_number").data();
        value.setString("constantValue", distance);
        document.put(4, 3, new PieceDocument(value));
        return document;
    }
}
