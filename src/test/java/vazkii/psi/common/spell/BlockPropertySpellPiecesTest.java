package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class BlockPropertySpellPiecesTest {

    @Test
    void registersBlockPropertyOperatorsWithExpectedParameters() {
        PieceRegistry registry = BasicSpellPieces.registry();
        List<String> ids = Arrays.asList(
            "psi:operator_block_light",
            "psi:operator_block_hardness",
            "psi:operator_block_mining_level",
            "psi:operator_block_comparator_strength",
            "psi:operator_block_side_solidity");
        for (String id : ids) {
            PieceBehavior behavior = registry.resolve(id);
            assertNotNull(behavior, id);
            assertEquals(PieceBehavior.Kind.OPERATOR, behavior.kind());
            assertEquals(Double.class, behavior.evaluationType());
            assertEquals(Vector3.class, behavior.parameters().get(0).requiredType());
        }
        assertEquals(1, registry.resolve("psi:operator_block_light").parameters().size());
        assertEquals(1, registry.resolve("psi:operator_block_hardness").parameters().size());
        assertEquals(1, registry.resolve("psi:operator_block_mining_level").parameters().size());
        assertEquals(2, registry.resolve("psi:operator_block_comparator_strength").parameters().size());
        assertEquals(2, registry.resolve("psi:operator_block_side_solidity").parameters().size());
    }
}
