package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

import vazkii.psi.common.spell.base.BasicSpellPieces;

class FlowControlExtraSpellPiecesTest {

    @Test
    void registersBreakLoopAndSpamlessDebug() {
        PieceRegistry registry = BasicSpellPieces.registry();
        PieceBehavior breakLoop = registry.resolve("psi:trick_break_loop");
        PieceBehavior debug = registry.resolve("psi:trick_debug_spamless");
        assertNotNull(breakLoop);
        assertNotNull(debug);
        assertEquals(PieceBehavior.Kind.TRICK, breakLoop.kind());
        assertEquals(PieceBehavior.Kind.TRICK, debug.kind());
        assertEquals(1, breakLoop.parameters().size());
        assertEquals(2, debug.parameters().size());
    }
}
