package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;
import static vazkii.psi.common.spell.SpellFixtures.*;

import org.junit.jupiter.api.Test;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.IClientPredictable;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class BlockTrickSpellPiecesTest {

    @Test
    void overgrowAndTillExposePositionContractsAndFixedMetadata() {
        PieceRegistry registry = BasicSpellPieces.registry();
        for (String id : new String[] { "trick_overgrow", "trick_till" }) {
            PieceBehavior behavior = registry.resolve("psi:" + id);
            assertNotNull(behavior, id);
            assertEquals(PieceBehavior.Kind.TRICK, behavior.kind());
            assertEquals(Void.class, behavior.evaluationType());
            assertFalse(behavior instanceof IClientPredictable);
            assertEquals(
                1,
                behavior.parameters()
                    .size());
            SpellParameter position = behavior.parameters()
                .get(0);
            assertEquals("psi.spellparam.position", position.name());
            assertEquals(Vector3.class, position.requiredType());
            assertFalse(position.canDisable());
            assertFalse(position.requiresConstant());
            assertEquals(SpellParameter.Side.OFF, position.side(piece(id)));
            SpellDocument doc = spell("native tools");
            doc.put(4, 4, piece(id, "_position", 4));
            doc.put(5, 4, piece("operator_vector_construct"));
            SpellMetadata metadata = new SpellCompiler(registry).compile(doc)
                .metadata();
            assertEquals(id.equals("trick_overgrow") ? 100 : 10, metadata.potency());
            assertEquals(id.equals("trick_overgrow") ? 200 : 10, metadata.cost());
            assertEquals(1, metadata.projection());
            SpellMetadata pieceMetadata = new SpellMetadata();
            behavior.addToMetadata(null, pieceMetadata);
            assertEquals(1, pieceMetadata.complexity());
        }
    }
}
