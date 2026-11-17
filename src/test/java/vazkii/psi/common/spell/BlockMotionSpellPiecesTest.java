package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import net.minecraft.nbt.NBTTagCompound;
import org.junit.jupiter.api.Test;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.EnumSpellStat;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class BlockMotionSpellPiecesTest {

    @Test
    void registersAllBlockMotionBehaviorsWithSourceParameters() {
        PieceRegistry registry = BasicSpellPieces.registry();
        assertShape(registry, "psi:trick_move_block", 2);
        assertShape(registry, "psi:trick_collapse_block", 1);
        assertShape(registry, "psi:trick_move_block_sequence", 4);
        assertShape(registry, "psi:trick_collapse_block_sequence", 3);
    }

    @Test
    void preservesSourceFixedAndSequenceStats() {
        PieceRegistry registry = BasicSpellPieces.registry();
        assertStats(registry.resolve("psi:trick_move_block"), 10, 15);
        assertStats(registry.resolve("psi:trick_collapse_block"), 80, 125);

        PieceBehavior.Evaluation maxTwo = new PieceBehavior.Evaluation() {

            public Object parameter(String name) {
                return "psi.spellparam.max".equals(name) ? 2D : null;
            }

            public Object withReentryFallback(Object fallback, java.util.function.Supplier<Object> body) {
                return body.get();
            }

            public SpellCompilationException error(String fullKey) {
                return new SpellCompilationException(fullKey);
            }
        };
        SpellMetadata move = new SpellMetadata();
        registry.resolve("psi:trick_move_block_sequence")
            .addToMetadata(new PieceDocument(new NBTTagCompound()), move, maxTwo);
        assertEquals(20, move.potency());
        assertEquals(28, move.cost());

        SpellMetadata collapse = new SpellMetadata();
        registry.resolve("psi:trick_collapse_block_sequence")
            .addToMetadata(new PieceDocument(new NBTTagCompound()), collapse, maxTwo);
        assertEquals(40, collapse.potency());
        assertEquals(250, collapse.cost());
    }

    @Test
    void rejectsNonPositiveSequenceMaximum() {
        PieceRegistry registry = BasicSpellPieces.registry();
        PieceBehavior.Evaluation zero = new PieceBehavior.Evaluation() {

            public Object parameter(String name) {
                return "psi.spellparam.max".equals(name) ? 0D : null;
            }

            public Object withReentryFallback(Object fallback, java.util.function.Supplier<Object> body) {
                return body.get();
            }

            public SpellCompilationException error(String fullKey) {
                return new SpellCompilationException(fullKey);
            }
        };
        assertThrows(
            SpellCompilationException.class,
            () -> registry.resolve("psi:trick_move_block_sequence")
                .addToMetadata(new PieceDocument(new NBTTagCompound()), new SpellMetadata(), zero));
    }

    private static void assertShape(PieceRegistry registry, String id, int count) {
        PieceBehavior behavior = registry.resolve(id);
        assertNotNull(behavior, id);
        assertEquals(PieceBehavior.Kind.TRICK, behavior.kind());
        assertEquals(Void.class, behavior.evaluationType());
        assertEquals(count, behavior.parameters().size());
        assertEquals(Vector3.class, behavior.parameters().get(0).requiredType());
        for (SpellParameter parameter : behavior.parameters()) {
            assertEquals(SpellParameter.Side.OFF, parameter.side(new PieceDocument(new NBTTagCompound())));
        }
    }

    private static void assertStats(PieceBehavior behavior, int potency, int cost) {
        SpellMetadata metadata = new SpellMetadata();
        behavior.addToMetadata(new PieceDocument(new NBTTagCompound()), metadata);
        assertEquals(potency, metadata.getStat(EnumSpellStat.POTENCY));
        assertEquals(cost, metadata.getStat(EnumSpellStat.COST));
    }
}
