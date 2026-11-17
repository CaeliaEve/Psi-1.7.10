package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import org.junit.jupiter.api.Test;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.legacy.spell.PieceDocument;

class SelectorSpellPiecesTest {

    @Test
    void attackerAndBrokenBlockSelectorsReadCastState() {
        PieceRegistry registry = vazkii.psi.common.spell.base.BasicSpellPieces.registry();
        SpellContext state = new SpellContext();
        EntityPig attacker = new EntityPig(null);
        state.attackingEntity = attacker;
        state.positionBroken = new MovingObjectPosition(3, 4, 5, 4, Vec3.createVectorHelper(3.5, 4.5, 5.5));
        SpellCastContext cast = new SpellCastContext(null, null, 0, () -> null, state);

        assertSame(attacker, execute(registry.resolve("psi:selector_attacker"), cast));
        assertVector((Vector3) execute(registry.resolve("psi:selector_block_broken"), cast), 3, 4, 5);
        assertVector((Vector3) execute(registry.resolve("psi:selector_block_side_broken"), cast), -1, 0, 0);
    }

    @Test
    void brokenSelectorsRejectMissingCastState() {
        PieceRegistry registry = vazkii.psi.common.spell.base.BasicSpellPieces.registry();
        SpellContext state = new SpellContext();
        SpellCastContext cast = new SpellCastContext(null, null, 0, () -> null, state);
        for (String id : new String[] { "psi:selector_attacker", "psi:selector_block_broken",
            "psi:selector_block_side_broken" }) {
            SpellRuntimeException error = assertThrows(
                SpellRuntimeException.class,
                () -> execute(registry.resolve(id), cast));
            assertEquals(
                id.equals("psi:selector_attacker") ? SpellRuntimeException.NULL_TARGET
                    : SpellRuntimeException.NULL_VECTOR,
                error.getMessage());
        }
    }

    private static Object execute(PieceBehavior behavior, SpellCastContext cast) {
        return behavior.execute(
            new PieceDocument(new net.minecraft.nbt.NBTTagCompound()),
            new PieceBehavior.Execution() {
                public SpellCastContext castContext() {
                    return cast;
                }

                public Object parameter(String name) {
                    return null;
                }

                public void debug(String message) {}

                public void stop() {}
            });
    }

    private static void assertVector(Vector3 actual, double x, double y, double z) {
        assertEquals(x, actual.x);
        assertEquals(y, actual.y);
        assertEquals(z, actual.z);
    }
}
