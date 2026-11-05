package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import vazkii.psi.api.spell.EnumSpellStat;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;

class SpellMetadataScalingTest {

    @Test
    void scaledStatsKeepRawAdditionAndCheckedOverflow() {
        SpellMetadata metadata = new SpellMetadata();
        metadata.addComplexity(3);
        metadata.setStatMultiplier(EnumSpellStat.COMPLEXITY, 0.5);
        assertEquals(1, metadata.getStat(EnumSpellStat.COMPLEXITY));
        metadata.addStat(EnumSpellStat.COMPLEXITY, 1);
        assertEquals(2, metadata.complexity());
        metadata.compoundStatMultiplier(EnumSpellStat.COMPLEXITY, 2);
        metadata.addStatMultiplier(EnumSpellStat.COMPLEXITY, 0.25);
        assertEquals(1.25, metadata.getStatMultiplier(EnumSpellStat.COMPLEXITY));
        assertEquals(5, metadata.getStat(EnumSpellStat.COMPLEXITY));

        SpellMetadata overflow = new SpellMetadata();
        overflow.setStat(EnumSpellStat.COST, Integer.MAX_VALUE);
        overflow.setStatMultiplier(EnumSpellStat.COST, 0.5);
        SpellCompilationException error = assertThrows(SpellCompilationException.class, () -> overflow.addCost(1));
        assertEquals("psi.spellerror.statoverflow", error.getMessage());
        overflow.setStatMultiplier(EnumSpellStat.COST, 1);
        assertEquals(Integer.MAX_VALUE, overflow.cost());
    }

    @Test
    void scaledBandwidthRetainsTheActualOccupiedGrid() {
        SpellDocument grid = new SpellDocument("discrete bounds", UUID.randomUUID());
        grid.put(2, 3, new PieceDocument(new NBTTagCompound()));
        grid.put(7, 4, new PieceDocument(new NBTTagCompound()));
        SpellMetadata metadata = new SpellMetadata();
        metadata.setStatMultiplier(EnumSpellStat.BANDWIDTH, 0.5);
        metadata.setBandwidth(grid);
        assertEquals(3, metadata.getStat(EnumSpellStat.BANDWIDTH));
        metadata.setStatMultiplier(EnumSpellStat.BANDWIDTH, 1);
        assertEquals(6, metadata.bandwidth());
        metadata.setBandwidth(new SpellDocument("empty", UUID.randomUUID()));
        assertEquals(0, metadata.bandwidth());
    }
}
