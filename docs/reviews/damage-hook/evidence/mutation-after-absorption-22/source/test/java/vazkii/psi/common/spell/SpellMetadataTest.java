package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

import org.junit.jupiter.api.Test;

class SpellMetadataTest {

    @Test
    void complexityOverflow() {
        SpellMetadata s = new SpellMetadata();
        checkOverflow(s::addComplexity, s::complexity);
    }

    @Test
    void potencyOverflow() {
        SpellMetadata s = new SpellMetadata();
        checkOverflow(s::addPotency, s::potency);
    }

    @Test
    void costOverflow() {
        SpellMetadata s = new SpellMetadata();
        checkOverflow(s::addCost, s::cost);
    }

    @Test
    void projectionOverflow() {
        SpellMetadata s = new SpellMetadata();
        checkOverflow(s::addProjection, s::projection);
    }

    @Test
    void bandwidthOverflow() {
        SpellMetadata s = new SpellMetadata();
        checkOverflow(s::addBandwidth, s::bandwidth);
    }

    @Test
    void bandwidthMeasuresAllOccupiedCellsAndResetsForEmptyGrid() throws Exception {
        vazkii.psi.common.legacy.spell.SpellDocument grid = new vazkii.psi.common.legacy.spell.SpellDocument(
            "bounds",
            java.util.UUID.randomUUID());
        SpellMetadata stats = new SpellMetadata();
        stats.setBandwidth(grid);
        assertEquals(0, stats.bandwidth());
        grid.put(2, 3, new vazkii.psi.common.legacy.spell.PieceDocument(new net.minecraft.nbt.NBTTagCompound()));
        grid.put(7, 4, new vazkii.psi.common.legacy.spell.PieceDocument(new net.minecraft.nbt.NBTTagCompound()));
        stats.setBandwidth(grid);
        assertEquals(6, stats.bandwidth());
        grid.put(2, 8, new vazkii.psi.common.legacy.spell.PieceDocument(new net.minecraft.nbt.NBTTagCompound()));
        stats.setBandwidth(grid);
        assertEquals(6, stats.bandwidth());
        grid.put(7, 4, null);
        stats.setBandwidth(grid);
        assertEquals(6, stats.bandwidth());
        grid.put(2, 3, null);
        stats.setBandwidth(grid);
        assertEquals(1, stats.bandwidth());
        grid.put(2, 8, null);
        stats.setBandwidth(grid);
        assertEquals(0, stats.bandwidth());
    }

    private void checkOverflow(IntConsumer add, IntSupplier value) {
        add.accept(Integer.MAX_VALUE);
        SpellCompilationException error = assertThrows(SpellCompilationException.class, () -> add.accept(1));
        assertEquals("psi.spellerror.statoverflow", error.getMessage());
        assertEquals(-1, error.x());
        assertEquals(-1, error.y());
        assertEquals(Integer.MAX_VALUE, value.getAsInt());
    }
}
