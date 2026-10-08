# Review package: a7fd57b7b08d494a4f0f30bcb08c66762bc546cc..a114e68f07627d3e34b19e83939411c6c01dd17c

## Commits
a114e68 feat: isolate legacy Psi regeneration allocation

## Files changed
 .../psi/common/legacy/player/PsiRegeneration.java  | 183 ++++++++++++++++++
 .../common/legacy/player/PsiRegenerationTest.java  | 205 +++++++++++++++++++++
 2 files changed, 388 insertions(+)

## Diff
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PsiRegeneration.java b/src/main/java/vazkii/psi/common/legacy/player/PsiRegeneration.java
new file mode 100644
index 0000000..db3fae8
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/legacy/player/PsiRegeneration.java
@@ -0,0 +1,183 @@
+package vazkii.psi.common.legacy.player;
+
+/**
+ * Isolated numeric allocation from RegenPsiEvent. A game adapter owns event cancellation
+ * and applying these results to player and battery state.
+ */
+public final class PsiRegeneration {
+
+    private final int playerPsiCapacity;
+    private final int playerPsi;
+    private final int cadPsiCapacity;
+    private final int cadPsi;
+    private final boolean wasOverflowed;
+    private final int previousRegenCooldown;
+    private final int baseRegenRate;
+    private int regenRate;
+    private int cadRegenCost;
+    private boolean regenCadFirst = true;
+    private int maxPlayerRegen = -1;
+    private int maxCadRegen = -1;
+    private int playerRegen;
+    private int cadRegen;
+    private boolean healOverflow;
+    private int regenCooldown;
+
+    public PsiRegeneration(int playerCapacity, int playerPsi, int cadCapacity, int cadPsi, boolean wasOverflowed,
+        int previousCooldown, int baseRegenRate) {
+        this.playerPsiCapacity = playerCapacity;
+        this.playerPsi = playerPsi;
+        this.cadPsiCapacity = cadCapacity;
+        this.cadPsi = cadPsi;
+        this.wasOverflowed = wasOverflowed;
+        this.previousRegenCooldown = previousCooldown;
+        this.regenRate = this.baseRegenRate = baseRegenRate;
+        this.regenCooldown = Math.max(0, this.previousRegenCooldown - 1);
+        applyRegen();
+    }
+
+    public int getPlayerPsiCapacity() {
+        return playerPsiCapacity;
+    }
+
+    public int getPlayerPsi() {
+        return playerPsi;
+    }
+
+    public int getCadPsiCapacity() {
+        return cadPsiCapacity;
+    }
+
+    public int getCadPsi() {
+        return cadPsi;
+    }
+
+    public int getBaseRegenRate() {
+        return baseRegenRate;
+    }
+
+    public int getPreviousRegenCooldown() {
+        return previousRegenCooldown;
+    }
+
+    public boolean wasOverflowed() {
+        return wasOverflowed;
+    }
+
+    public int getRegenRate() {
+        return regenRate;
+    }
+
+    public int getRegenCooldown() {
+        return regenCooldown;
+    }
+
+    public int getPlayerRegen() {
+        return playerRegen;
+    }
+
+    public int getCadRegen() {
+        return cadRegen;
+    }
+
+    public int getCadRegenCost() {
+        return cadRegenCost;
+    }
+
+    public boolean willHealOverflow() {
+        return healOverflow;
+    }
+
+    public int getMaxPlayerRegen() {
+        return maxPlayerRegen;
+    }
+
+    public int getMaxCadRegen() {
+        return maxCadRegen;
+    }
+
+    public boolean willRegenCadFirst() {
+        return regenCadFirst;
+    }
+
+    public void setRegenCooldown(int regenCooldown) {
+        this.regenCooldown = regenCooldown;
+        applyRegen();
+    }
+
+    public void addRegen(int amount) {
+        regenRate += amount;
+        applyRegen();
+    }
+
+    public void removeRegen(int amount) {
+        regenRate -= amount;
+        applyRegen();
+    }
+
+    public void setMaxPlayerRegen(int maxPlayerRegen) {
+        this.maxPlayerRegen = maxPlayerRegen;
+        applyRegen();
+    }
+
+    public void setMaxCadRegen(int maxCadRegen) {
+        this.maxCadRegen = maxCadRegen;
+        applyRegen();
+    }
+
+    public void regenCadFirst(boolean regenCadFirst) {
+        this.regenCadFirst = regenCadFirst;
+        applyRegen();
+    }
+
+    private void applyRegen() {
+        // Preserve the source method-order behavior: cooldown changes retain prior results.
+        if (regenCooldown != 0) {
+            return;
+        }
+        cadRegenCost = 0;
+        cadRegen = 0;
+        playerRegen = 0;
+        int regenLeft = regenRate;
+        if (regenCadFirst) {
+            regenLeft = applyCadRegen(regenLeft);
+        }
+        regenLeft = applyPlayerRegen(regenLeft);
+        if (!regenCadFirst) {
+            applyCadRegen(regenLeft);
+        }
+    }
+
+    private int applyPlayerRegen(int regenLeft) {
+        int playerRegenTotal = Math.min(playerPsiCapacity - playerPsi, regenLeft);
+        if (maxPlayerRegen >= 0) {
+            playerRegenTotal = Math.min(maxPlayerRegen, playerRegenTotal);
+        }
+        if (regenLeft > 0 && playerRegenTotal > 0) {
+            playerRegen = playerRegenTotal;
+            regenLeft -= playerRegenTotal;
+        } else {
+            playerRegen = 0;
+        }
+        healOverflow = regenLeft > 0;
+        if (healOverflow && wasOverflowed) {
+            regenLeft--;
+        }
+        return regenLeft;
+    }
+
+    private int applyCadRegen(int regenLeft) {
+        int cadRegenTotal = cadPsiCapacity - cadPsi;
+        if (maxCadRegen >= 0) {
+            cadRegenTotal = Math.min(maxCadRegen, cadRegenTotal);
+        }
+        cadRegenCost = Math.min(regenLeft, cadRegenTotal * 2);
+        if (cadRegenCost > 0) {
+            cadRegen = Math.min(Math.max(1, cadRegenCost / 2), cadRegenTotal);
+            regenLeft -= cadRegenCost;
+        } else {
+            cadRegen = 0;
+        }
+        return regenLeft;
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/PsiRegenerationTest.java b/src/test/java/vazkii/psi/common/legacy/player/PsiRegenerationTest.java
new file mode 100644
index 0000000..b6805a1
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/PsiRegenerationTest.java
@@ -0,0 +1,205 @@
+package vazkii.psi.common.legacy.player;
+
+import static org.junit.jupiter.api.Assertions.*;
+
+import org.junit.jupiter.api.Test;
+
+class PsiRegenerationTest {
+
+    // Catches restoring pre-decrement cooldown gating instead of same-tick regeneration.
+    @Test
+    void cooldownOneRegeneratesInTheSameTick() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 100, 0, 0, false, 1, 25);
+        assertEquals(0, regen.getRegenCooldown());
+        assertEquals(25, regen.getPlayerRegen());
+        assertEquals(0, regen.getCadRegen());
+    }
+
+    @Test
+    void cooldownTwoPreventsRegenerationUntilExplicitlyReleased() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 100, 0, 0, true, 2, 25);
+        assertEquals(1, regen.getRegenCooldown());
+        assertEquals(0, regen.getPlayerRegen());
+        assertEquals(0, regen.getCadRegenCost());
+        assertFalse(regen.willHealOverflow());
+        regen.setRegenCooldown(0);
+        assertEquals(25, regen.getPlayerRegen());
+    }
+
+    @Test
+    void negativePreviousCooldownBecomesZero() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 100, 0, 0, false, -3, 25);
+        assertEquals(0, regen.getRegenCooldown());
+        assertEquals(25, regen.getPlayerRegen());
+    }
+
+    // Catches dropping the minimum one CAD point, wrong cost, or rounding up odd cost.
+    @Test
+    void cadFirstHandlesSingleOddAndExhaustedRegenPoints() {
+        PsiRegeneration one = new PsiRegeneration(5000, 100, 10, 9, false, 0, 1);
+        assertTrue(one.willRegenCadFirst());
+        assertEquals(1, one.getCadRegen());
+        assertEquals(1, one.getCadRegenCost());
+        assertEquals(0, one.getPlayerRegen());
+        PsiRegeneration three = new PsiRegeneration(5000, 100, 10, 9, false, 0, 3);
+        assertEquals(1, three.getCadRegen());
+        assertEquals(2, three.getCadRegenCost());
+        assertEquals(1, three.getPlayerRegen());
+        PsiRegeneration twentyFive = new PsiRegeneration(5000, 100, 100, 0, false, 0, 25);
+        assertEquals(12, twentyFive.getCadRegen());
+        assertEquals(25, twentyFive.getCadRegenCost());
+        assertEquals(0, twentyFive.getPlayerRegen());
+    }
+
+    @Test
+    void playerFirstUsesRemainingPointsForCad() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 4990, 100, 90, false, 0, 25);
+        regen.regenCadFirst(false);
+        assertFalse(regen.willRegenCadFirst());
+        assertEquals(10, regen.getPlayerRegen());
+        assertEquals(7, regen.getCadRegen());
+        assertEquals(15, regen.getCadRegenCost());
+    }
+
+    @Test
+    void playerLimitReallocatesFromTheOriginalSnapshot() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 4990, 100, 90, false, 0, 25);
+        regen.regenCadFirst(false);
+        assertEquals(-1, regen.getMaxPlayerRegen());
+        regen.setMaxPlayerRegen(3);
+        assertEquals(3, regen.getMaxPlayerRegen());
+        assertEquals(3, regen.getPlayerRegen());
+        assertEquals(10, regen.getCadRegen());
+        assertEquals(20, regen.getCadRegenCost());
+        regen.setMaxPlayerRegen(3);
+        assertEquals(3, regen.getPlayerRegen());
+        assertEquals(10, regen.getCadRegen());
+        regen.setMaxPlayerRegen(-1);
+        assertEquals(10, regen.getPlayerRegen());
+        assertEquals(7, regen.getCadRegen());
+    }
+
+    @Test
+    void cadLimitZeroDisablesBatteryAndRestoresPlayerAllocation() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 100, 100, 0, false, 0, 25);
+        assertEquals(-1, regen.getMaxCadRegen());
+        regen.setMaxCadRegen(3);
+        assertEquals(3, regen.getCadRegen());
+        assertEquals(6, regen.getCadRegenCost());
+        assertEquals(19, regen.getPlayerRegen());
+        regen.setMaxCadRegen(0);
+        assertEquals(0, regen.getMaxCadRegen());
+        assertEquals(0, regen.getCadRegen());
+        assertEquals(0, regen.getCadRegenCost());
+        assertEquals(25, regen.getPlayerRegen());
+        regen.setMaxCadRegen(-1);
+        assertEquals(12, regen.getCadRegen());
+        assertEquals(0, regen.getPlayerRegen());
+    }
+
+    @Test
+    void modifiersRecalculateInsteadOfAccumulatingPreviousResults() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 100, 10, 9, false, 0, 3);
+        regen.addRegen(2);
+        assertEquals(5, regen.getRegenRate());
+        assertEquals(3, regen.getPlayerRegen());
+        assertEquals(1, regen.getCadRegen());
+        regen.removeRegen(4);
+        assertEquals(1, regen.getRegenRate());
+        assertEquals(0, regen.getPlayerRegen());
+        assertEquals(1, regen.getCadRegen());
+        assertEquals(1, regen.getCadRegenCost());
+        regen.regenCadFirst(false);
+        assertEquals(1, regen.getPlayerRegen());
+        assertEquals(0, regen.getCadRegen());
+        regen.regenCadFirst(true);
+        assertEquals(0, regen.getPlayerRegen());
+        assertEquals(1, regen.getCadRegen());
+    }
+
+    @Test
+    void negativeRateProducesNoPositiveRegenAndRetainsSourceCost() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 100, 100, 0, true, 0, 25);
+        regen.removeRegen(30);
+        assertEquals(-5, regen.getRegenRate());
+        assertEquals(0, regen.getPlayerRegen());
+        assertEquals(0, regen.getCadRegen());
+        assertEquals(-5, regen.getCadRegenCost());
+        assertFalse(regen.willHealOverflow());
+        regen.addRegen(5);
+        assertEquals(0, regen.getRegenRate());
+        assertEquals(0, regen.getCadRegenCost());
+        assertFalse(regen.willHealOverflow());
+    }
+
+    @Test
+    void sparePointsHealOverflowEvenWhenNeitherReserveCanStoreMore() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 5000, 100, 100, true, 0, 25);
+        assertEquals(0, regen.getPlayerRegen());
+        assertEquals(0, regen.getCadRegen());
+        assertTrue(regen.willHealOverflow());
+        PsiRegeneration notOverflowed = new PsiRegeneration(5000, 5000, 100, 100, false, 0, 1);
+        assertTrue(notOverflowed.willHealOverflow());
+    }
+
+    @Test
+    void exactPlayerDeficitLeavesNoPointToHealOverflow() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 4975, 0, 0, true, 0, 25);
+        assertEquals(25, regen.getPlayerRegen());
+        assertFalse(regen.willHealOverflow());
+    }
+
+    @Test
+    void healingConsumesOnePointBeforePlayerFirstCadAllocation() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 4990, 100, 90, true, 0, 25);
+        regen.regenCadFirst(false);
+        assertEquals(10, regen.getPlayerRegen());
+        assertTrue(regen.willHealOverflow());
+        assertEquals(14, regen.getCadRegenCost());
+        assertEquals(7, regen.getCadRegen());
+    }
+
+    // Catches clearing results before the source cooldown early return.
+    @Test
+    void laterNonzeroCooldownRetainsAlreadyCalculatedResults() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 4990, 100, 90, true, 2, 25);
+        regen.setRegenCooldown(0);
+        assertEquals(5, regen.getPlayerRegen());
+        assertEquals(10, regen.getCadRegen());
+        assertEquals(20, regen.getCadRegenCost());
+        assertFalse(regen.willHealOverflow());
+        regen.setRegenCooldown(2);
+        regen.addRegen(100);
+        regen.setMaxPlayerRegen(0);
+        regen.setMaxCadRegen(0);
+        regen.regenCadFirst(false);
+        assertEquals(2, regen.getRegenCooldown());
+        assertEquals(125, regen.getRegenRate());
+        assertEquals(5, regen.getPlayerRegen());
+        assertEquals(10, regen.getCadRegen());
+        assertEquals(20, regen.getCadRegenCost());
+        regen.setRegenCooldown(0);
+        assertEquals(0, regen.getPlayerRegen());
+        assertEquals(0, regen.getCadRegen());
+        assertEquals(0, regen.getCadRegenCost());
+        assertTrue(regen.willHealOverflow());
+        regen.setRegenCooldown(-1);
+        regen.removeRegen(200);
+        assertTrue(regen.willHealOverflow());
+    }
+
+    @Test
+    void inputSnapshotRemainsUnchangedByModifiers() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 4990, 100, 90, true, 1, 25);
+        regen.addRegen(2);
+        regen.setRegenCooldown(0);
+        assertEquals(5000, regen.getPlayerPsiCapacity());
+        assertEquals(4990, regen.getPlayerPsi());
+        assertEquals(100, regen.getCadPsiCapacity());
+        assertEquals(90, regen.getCadPsi());
+        assertEquals(25, regen.getBaseRegenRate());
+        assertEquals(1, regen.getPreviousRegenCooldown());
+        assertTrue(regen.wasOverflowed());
+        assertEquals(27, regen.getRegenRate());
+    }
+}
