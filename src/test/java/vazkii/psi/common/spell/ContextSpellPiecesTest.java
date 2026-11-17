package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class ContextSpellPiecesTest {

    @Test
    void tickMetricSelectorsRemainNumericAndHaveSafeNoServerDefaults() {
        PieceRegistry registry = BasicSpellPieces.registry();
        PieceBehavior tickTime = registry.resolve("psi:selector_tick_time");
        PieceBehavior tps = registry.resolve("psi:selector_tps");
        assertNotNull(tickTime);
        assertNotNull(tps);
        assertEquals(Double.class, tickTime.evaluationType());
        assertEquals(Double.class, tps.evaluationType());

        PieceBehavior.Execution execution = new PieceBehavior.Execution() {

            public SpellCastContext castContext() {
                return SpellCastContext.EMPTY;
            }

            public Object parameter(String name) {
                return null;
            }

            public void debug(String message) {}

            public void stop() {}
        };
        PieceDocument piece = new PieceDocument(new NBTTagCompound());
        assertEquals(0D, tickTime.execute(piece, execution));
        assertEquals(20D, tps.execute(piece, execution));
    }
}
