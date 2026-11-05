package vazkii.psi.common.spell;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.item.ItemStack;

import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.api.spell.EnumSpellStat;
import vazkii.psi.common.legacy.spell.SpellDocument;

/** Checked raw integer stats with read-time scaling; graph reachability belongs to the compiler. */
public final class SpellMetadata {

    private final Map<EnumSpellStat, Integer> stats = new EnumMap<>(EnumSpellStat.class);
    private final Map<EnumSpellStat, Double> statMultipliers = new EnumMap<>(EnumSpellStat.class);
    private final Set<String> flags = new HashSet<>();

    public boolean errorsSuppressed;

    public SpellMetadata() {
        for (EnumSpellStat stat : EnumSpellStat.values()) {
            stats.put(stat, 0);
            statMultipliers.put(stat, 1.0);
        }
    }

    public void addStat(EnumSpellStat stat, int value) {
        setStat(stat, checkedAdd(stats.get(stat), value));
    }

    public void setStat(EnumSpellStat stat, int value) {
        stats.put(stat, value);
    }

    public int getStat(EnumSpellStat stat) {
        return (int) (stats.get(stat) * statMultipliers.get(stat));
    }

    public void compoundStatMultiplier(EnumSpellStat stat, double value) {
        setStatMultiplier(stat, getStatMultiplier(stat) * value);
    }

    public void addStatMultiplier(EnumSpellStat stat, double value) {
        setStatMultiplier(stat, getStatMultiplier(stat) + value);
    }

    public void setStatMultiplier(EnumSpellStat stat, double value) {
        statMultipliers.put(stat, value);
    }

    public double getStatMultiplier(EnumSpellStat stat) {
        return statMultipliers.get(stat);
    }

    public Set<EnumSpellStat> getStatSet() {
        return stats.keySet();
    }

    public void setFlag(String flag, boolean value) {
        if (value) flags.add(flag);
        else flags.remove(flag);
    }

    public boolean getFlag(String flag) {
        return flags.contains(flag);
    }

    public boolean evaluateAgainst(ItemStack cad) {
        if (cad == null || !(cad.getItem() instanceof ICAD)) return false;
        ICAD item = (ICAD) cad.getItem();
        for (EnumSpellStat stat : stats.keySet()) {
            EnumCADStat target = stat.getTarget();
            if (target == null) continue;
            int required = (int) Math.ceil(stats.get(stat) * statMultipliers.get(stat));
            int limit = item.getStatValue(cad, target);
            if (limit != -1 && limit < required) return false;
        }
        return true;
    }

    public int complexity() {
        return getStat(EnumSpellStat.COMPLEXITY);
    }

    public int potency() {
        return getStat(EnumSpellStat.POTENCY);
    }

    public int cost() {
        return getStat(EnumSpellStat.COST);
    }

    public int projection() {
        return getStat(EnumSpellStat.PROJECTION);
    }

    public int bandwidth() {
        return getStat(EnumSpellStat.BANDWIDTH);
    }

    public void addComplexity(int amount) {
        addStat(EnumSpellStat.COMPLEXITY, amount);
    }

    public void addPotency(int amount) {
        addStat(EnumSpellStat.POTENCY, amount);
    }

    public void addCost(int amount) {
        addStat(EnumSpellStat.COST, amount);
    }

    public void addProjection(int amount) {
        addStat(EnumSpellStat.PROJECTION, amount);
    }

    public void addBandwidth(int amount) {
        addStat(EnumSpellStat.BANDWIDTH, amount);
    }

    private static int checkedAdd(int current, int amount) {
        try {
            return Math.addExact(current, amount);
        } catch (ArithmeticException overflow) {
            throw new SpellCompilationException("psi.spellerror.statoverflow");
        }
    }

    /** Measures all occupied cells, including cells unused by the execution graph. */
    public void setBandwidth(SpellDocument grid) {
        int minX = SpellDocument.GRID_SIZE;
        int minY = minX;
        int maxX = -1;
        int maxY = -1;
        for (int x = 0; x < SpellDocument.GRID_SIZE; x++) {
            for (int y = 0; y < SpellDocument.GRID_SIZE; y++) {
                if (grid.get(x, y) != null) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        setStat(EnumSpellStat.BANDWIDTH, maxX < 0 ? 0 : Math.max(maxX - minX + 1, maxY - minY + 1));
    }
}
