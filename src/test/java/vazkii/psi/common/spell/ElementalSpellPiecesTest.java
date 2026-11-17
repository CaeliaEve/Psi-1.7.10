package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class ElementalSpellPiecesTest {

    @Test
    void registersSourceElementalTricks() {
        PieceRegistry registry = BasicSpellPieces.registry();
        for (String id : Arrays.asList("psi:trick_smite", "psi:trick_blaze", "psi:trick_torrent")) {
            PieceBehavior behavior = registry.resolve(id);
            assertNotNull(behavior, id);
            assertEquals(PieceBehavior.Kind.TRICK, behavior.kind());
            assertEquals(Void.class, behavior.evaluationType());
            assertEquals(1, behavior.parameters().size());
            assertEquals(Vector3.class, behavior.parameters().get(0).requiredType());
        }
    }
}
