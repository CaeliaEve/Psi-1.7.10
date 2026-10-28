package vazkii.psi.common.spell;

import vazkii.psi.common.legacy.spell.SpellDocument;

/** Checked integer stats; graph reachability is the compiler's responsibility. */
public final class SpellMetadata {

    private int complexity;
    private int potency;
    private int cost;
    private int projection;
    private int bandwidth;

    public int complexity() {
        return complexity;
    }

    public int potency() {
        return potency;
    }

    public int cost() {
        return cost;
    }

    public int projection() {
        return projection;
    }

    public int bandwidth() {
        return bandwidth;
    }

    public void addComplexity(int amount) {
        complexity = checkedAdd(complexity, amount);
    }

    public void addPotency(int amount) {
        potency = checkedAdd(potency, amount);
    }

    public void addCost(int amount) {
        cost = checkedAdd(cost, amount);
    }

    public void addProjection(int amount) {
        projection = checkedAdd(projection, amount);
    }

    public void addBandwidth(int amount) {
        bandwidth = checkedAdd(bandwidth, amount);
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
        bandwidth = maxX < 0 ? 0 : Math.max(maxX - minX + 1, maxY - minY + 1);
    }
}
