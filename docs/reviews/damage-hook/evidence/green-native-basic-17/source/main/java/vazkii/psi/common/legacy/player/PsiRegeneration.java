package vazkii.psi.common.legacy.player;

/**
 * Isolated numeric allocation from RegenPsiEvent. A game adapter owns event cancellation
 * and applying these results to player and battery state.
 */
public final class PsiRegeneration {

    private final int playerPsiCapacity;
    private final int playerPsi;
    private final int cadPsiCapacity;
    private final int cadPsi;
    private final boolean wasOverflowed;
    private final int previousRegenCooldown;
    private final int baseRegenRate;
    private int regenRate;
    private int cadRegenCost;
    private boolean regenCadFirst = true;
    private int maxPlayerRegen = -1;
    private int maxCadRegen = -1;
    private int playerRegen;
    private int cadRegen;
    private boolean healOverflow;
    private int regenCooldown;

    public PsiRegeneration(int playerCapacity, int playerPsi, int cadCapacity, int cadPsi, boolean wasOverflowed,
        int previousCooldown, int baseRegenRate) {
        this.playerPsiCapacity = playerCapacity;
        this.playerPsi = playerPsi;
        this.cadPsiCapacity = cadCapacity;
        this.cadPsi = cadPsi;
        this.wasOverflowed = wasOverflowed;
        this.previousRegenCooldown = previousCooldown;
        this.regenRate = this.baseRegenRate = baseRegenRate;
        this.regenCooldown = Math.max(0, this.previousRegenCooldown - 1);
        applyRegen();
    }

    public int getPlayerPsiCapacity() {
        return playerPsiCapacity;
    }

    public int getPlayerPsi() {
        return playerPsi;
    }

    public int getCadPsiCapacity() {
        return cadPsiCapacity;
    }

    public int getCadPsi() {
        return cadPsi;
    }

    public int getBaseRegenRate() {
        return baseRegenRate;
    }

    public int getPreviousRegenCooldown() {
        return previousRegenCooldown;
    }

    public boolean wasOverflowed() {
        return wasOverflowed;
    }

    public int getRegenRate() {
        return regenRate;
    }

    public int getRegenCooldown() {
        return regenCooldown;
    }

    public int getPlayerRegen() {
        return playerRegen;
    }

    public int getCadRegen() {
        return cadRegen;
    }

    public int getCadRegenCost() {
        return cadRegenCost;
    }

    public boolean willHealOverflow() {
        return healOverflow;
    }

    public int getMaxPlayerRegen() {
        return maxPlayerRegen;
    }

    public int getMaxCadRegen() {
        return maxCadRegen;
    }

    public boolean willRegenCadFirst() {
        return regenCadFirst;
    }

    public void setRegenCooldown(int regenCooldown) {
        this.regenCooldown = regenCooldown;
        applyRegen();
    }

    public void addRegen(int amount) {
        regenRate += amount;
        applyRegen();
    }

    public void removeRegen(int amount) {
        regenRate -= amount;
        applyRegen();
    }

    public void setMaxPlayerRegen(int maxPlayerRegen) {
        this.maxPlayerRegen = maxPlayerRegen;
        applyRegen();
    }

    public void setMaxCadRegen(int maxCadRegen) {
        this.maxCadRegen = maxCadRegen;
        applyRegen();
    }

    public void regenCadFirst(boolean regenCadFirst) {
        this.regenCadFirst = regenCadFirst;
        applyRegen();
    }

    private void applyRegen() {
        // Preserve the source method-order behavior: cooldown changes retain prior results.
        if (regenCooldown != 0) {
            return;
        }
        cadRegenCost = 0;
        cadRegen = 0;
        playerRegen = 0;
        int regenLeft = regenRate;
        if (regenCadFirst) {
            regenLeft = applyCadRegen(regenLeft);
        }
        regenLeft = applyPlayerRegen(regenLeft);
        if (!regenCadFirst) {
            applyCadRegen(regenLeft);
        }
    }

    private int applyPlayerRegen(int regenLeft) {
        int playerRegenTotal = Math.min(playerPsiCapacity - playerPsi, regenLeft);
        if (maxPlayerRegen >= 0) {
            playerRegenTotal = Math.min(maxPlayerRegen, playerRegenTotal);
        }
        if (regenLeft > 0 && playerRegenTotal > 0) {
            playerRegen = playerRegenTotal;
            regenLeft -= playerRegenTotal;
        } else {
            playerRegen = 0;
        }
        healOverflow = regenLeft > 0;
        if (healOverflow && wasOverflowed) {
            regenLeft--;
        }
        return regenLeft;
    }

    private int applyCadRegen(int regenLeft) {
        int cadRegenTotal = cadPsiCapacity - cadPsi;
        if (maxCadRegen >= 0) {
            cadRegenTotal = Math.min(maxCadRegen, cadRegenTotal);
        }
        cadRegenCost = Math.min(regenLeft, cadRegenTotal * 2);
        if (cadRegenCost > 0) {
            cadRegen = Math.min(Math.max(1, cadRegenCost / 2), cadRegenTotal);
            regenLeft -= cadRegenCost;
        } else {
            cadRegen = 0;
        }
        return regenLeft;
    }
}
