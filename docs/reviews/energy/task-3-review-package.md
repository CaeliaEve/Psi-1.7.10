# Review package: 266b2c06b62799d8b64c8d48282738128b56b8cc..9ecde1e17dec9b50f74a3f674022052918c50577

## Commits
9ecde1e feat: isolate legacy player energy deduction and overflow results

## Files changed
 .../common/legacy/player/PsiEnergyDeduction.java   | 110 +++++++++++
 .../legacy/player/PsiEnergyDeductionTest.java      | 202 +++++++++++++++++++++
 2 files changed, 312 insertions(+)

## Diff
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java b/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java
new file mode 100644
index 0000000..23724e4
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java
@@ -0,0 +1,110 @@
+package vazkii.psi.common.legacy.player;
+
+import java.util.function.IntUnaryOperator;
+
+/** Pure player-energy deduction, with battery consumption supplied by the adapter. */
+public final class PsiEnergyDeduction {
+
+    private PsiEnergyDeduction() {}
+
+    public static Result deduct(PlayerPsiState state, int amount, int cooldown, int cadStoredPsi,
+        IntUnaryOperator consumeBattery, boolean loopcasting, boolean shatter) {
+        int previousPsi = state.availablePsi();
+        if (consumeBattery != null && cadStoredPsi == -1) {
+            return new Result(previousPsi, previousPsi, state.regenCooldown(), 0, 0, 0F, false, true);
+        }
+
+        state.availablePsi(previousPsi - amount);
+        if (state.regenCooldown() < cooldown) {
+            state.regenCooldown(cooldown);
+        }
+
+        int batteryRequested = 0;
+        int overflow = 0;
+        float damage = 0F;
+        boolean becameOverflowed = false;
+        if (state.availablePsi() < 0) {
+            overflow = -state.availablePsi();
+            state.availablePsi(0);
+            if (consumeBattery != null) {
+                batteryRequested = overflow;
+                overflow = consumeBattery.applyAsInt(overflow);
+            }
+            if (!shatter && overflow > 0) {
+                damage = (float) overflow / (loopcasting ? 50 : 125);
+                state.overflowed(true);
+                becameOverflowed = true;
+            }
+        }
+        return new Result(
+            previousPsi,
+            state.availablePsi(),
+            state.regenCooldown(),
+            batteryRequested,
+            overflow,
+            damage,
+            becameOverflowed,
+            false);
+    }
+
+    public static int damageDeduction(int totalPsi, int availablePsi, float damage) {
+        int deduction = (int) (totalPsi * 0.02 * damage);
+        return deduction > 0 && availablePsi > 0 ? Math.min(deduction, availablePsi) : 0;
+    }
+
+    public static final class Result {
+
+        private final int previousPsi;
+        private final int availablePsi;
+        private final int regenCooldown;
+        private final int batteryRequested;
+        private final int overflowRemaining;
+        private final float overflowDamage;
+        private final boolean becameOverflowed;
+        private final boolean skipped;
+
+        private Result(int previousPsi, int availablePsi, int regenCooldown, int batteryRequested,
+            int overflowRemaining, float overflowDamage, boolean becameOverflowed, boolean skipped) {
+            this.previousPsi = previousPsi;
+            this.availablePsi = availablePsi;
+            this.regenCooldown = regenCooldown;
+            this.batteryRequested = batteryRequested;
+            this.overflowRemaining = overflowRemaining;
+            this.overflowDamage = overflowDamage;
+            this.becameOverflowed = becameOverflowed;
+            this.skipped = skipped;
+        }
+
+        public int previousPsi() {
+            return previousPsi;
+        }
+
+        public int availablePsi() {
+            return availablePsi;
+        }
+
+        public int regenCooldown() {
+            return regenCooldown;
+        }
+
+        public int batteryRequested() {
+            return batteryRequested;
+        }
+
+        public int overflowRemaining() {
+            return overflowRemaining;
+        }
+
+        public float overflowDamage() {
+            return overflowDamage;
+        }
+
+        public boolean becameOverflowed() {
+            return becameOverflowed;
+        }
+
+        public boolean skipped() {
+            return skipped;
+        }
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java b/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java
new file mode 100644
index 0000000..e174dac
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java
@@ -0,0 +1,202 @@
+package vazkii.psi.common.legacy.player;
+
+import static org.junit.jupiter.api.Assertions.*;
+
+import java.util.function.IntUnaryOperator;
+
+import org.junit.jupiter.api.Test;
+
+class PsiEnergyDeductionTest {
+
+    // Catches missing player deduction, wrong battery request, or reversed mutation order.
+    @Test
+    void normalOverflowConsumesPlayerThenBatteryAndRaisesCooldown() {
+        PlayerPsiState state = state(100, 5, false);
+        Battery battery = new Battery(20, state, 20);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, 20, battery, false, false);
+        assertResult(result, 100, 0, 20, 50, 30, 0.24F, true, false);
+        assertState(state, 0, 20, true);
+        assertEquals(0, battery.balance);
+        assertEquals(50, battery.requested);
+    }
+
+    // Catches using the normal damage denominator for looping, or lowering existing cooldown.
+    @Test
+    void loopingOverflowKeepsLongerCooldownAndUsesLoopDamage() {
+        PlayerPsiState state = state(100, 35, false);
+        Battery battery = new Battery(20, state, 35);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, 20, battery, true, false);
+        assertResult(result, 100, 0, 35, 50, 30, 0.6F, true, false);
+        assertState(state, 0, 35, true);
+        assertEquals(0, battery.balance);
+    }
+
+    // Catches returning false merely because the previous state was already overflowed.
+    @Test
+    void repeatedOverflowStillReportsTheOverflowBranch() {
+        PlayerPsiState state = state(100, 5, true);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, 0, null, false, false);
+        assertResult(result, 100, 0, 20, 0, 50, 0.4F, true, false);
+        assertState(state, 0, 20, true);
+    }
+
+    // Catches skipping consumption for shatter or creating shatter damage/overflow state.
+    @Test
+    void shatterConsumesBatteryWithoutCreatingOverflow() {
+        PlayerPsiState state = state(100, 5, false);
+        Battery battery = new Battery(20, state, 20);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, 20, battery, true, true);
+        assertResult(result, 100, 0, 20, 50, 30, 0F, false, false);
+        assertState(state, 0, 20, false);
+        assertEquals(0, battery.balance);
+    }
+
+    // Catches clearing existing overflow during a shatter deduction.
+    @Test
+    void shatterRetainsExistingOverflow() {
+        PlayerPsiState state = state(100, 5, true);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, 0, null, false, true);
+        assertResult(result, 100, 0, 20, 0, 50, 0F, false, false);
+        assertState(state, 0, 20, true);
+    }
+
+    // Catches over-consuming a battery or treating fully satisfied overflow as damage.
+    @Test
+    void sufficientBatteryLeavesItsRemainderAndPreservesExistingOverflow() {
+        PlayerPsiState state = state(100, 5, true);
+        Battery battery = new Battery(80, state, 20);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, 80, battery, false, false);
+        assertResult(result, 100, 0, 20, 50, 0, 0F, false, false);
+        assertState(state, 0, 20, true);
+        assertEquals(30, battery.balance);
+    }
+
+    // Catches querying/consuming a battery when the player can pay, including exact payment.
+    @Test
+    void sufficientPlayerDoesNotConsumeBattery() {
+        for (int amount : new int[] { 40, 100 }) {
+            PlayerPsiState state = state(100, 5, true);
+            Battery battery = new Battery(80, state, 20);
+            PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, amount, 20, 80, battery, false, false);
+            assertResult(result, 100, amount == 40 ? 60 : 0, 20, 0, 0, 0F, false, false);
+            assertState(state, amount == 40 ? 60 : 0, 20, true);
+            assertEquals(80, battery.balance);
+            assertEquals(-1, battery.requested);
+        }
+    }
+
+    // Catches applying any mutation or battery request before the infinite-CAD guard.
+    @Test
+    void infiniteStoredBatteryShortCircuitsEveryMutation() {
+        PlayerPsiState state = state(100, 5, true);
+        Battery battery = new Battery(80, state, 20);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, -1, battery, false, false);
+        assertResult(result, 100, 100, 5, 0, 0, 0F, false, true);
+        assertState(state, 100, 5, true);
+        assertEquals(80, battery.balance);
+        assertEquals(-1, battery.requested);
+    }
+
+    // Catches confusing empty storage with an absent CAD and suppressing its consumption query.
+    @Test
+    void emptyButPresentCadStillReceivesTheBatteryRequest() {
+        PlayerPsiState state = state(100, 5, false);
+        Battery battery = new Battery(0, state, 20);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, 0, battery, false, false);
+        assertResult(result, 100, 0, 20, 50, 50, 0.4F, true, false);
+        assertState(state, 0, 20, true);
+        assertEquals(0, battery.balance);
+        assertEquals(50, battery.requested);
+    }
+
+    // Catches calling an absent battery or applying the -1 guard without a real CAD.
+    @Test
+    void absentCadLeavesTheWholeDeficitForOverflow() {
+        PlayerPsiState state = state(100, 5, false);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, -1, null, false, false);
+        assertResult(result, 100, 0, 20, 0, 50, 0.4F, true, false);
+        assertState(state, 0, 20, true);
+    }
+
+    // Catches adding an unauthorized nonnegative clamp to the source subtraction/cooldown.
+    @Test
+    void zeroAndNegativeDeductionRetainSourceArithmetic() {
+        PlayerPsiState state = state(100, -5, false);
+        PsiEnergyDeduction.Result zero = PsiEnergyDeduction.deduct(state, 0, -8, 0, null, false, false);
+        assertResult(zero, 100, 100, -5, 0, 0, 0F, false, false);
+        PsiEnergyDeduction.Result negative = PsiEnergyDeduction.deduct(state, -20, -3, 0, null, false, false);
+        assertResult(negative, 100, 120, -3, 0, 0, 0F, false, false);
+        assertState(state, 120, -3, false);
+    }
+
+    // Catches changed floating-point promotion, rounding up, or missing available-energy cap.
+    @Test
+    void damageDeductionTruncatesSourceFormulaAndCapsAtAvailableEnergy() {
+        assertEquals(150, PsiEnergyDeduction.damageDeduction(5000, 5000, 1.5F));
+        assertEquals(40, PsiEnergyDeduction.damageDeduction(5000, 40, 1.5F));
+        assertEquals(1, PsiEnergyDeduction.damageDeduction(75, 100, 1F));
+    }
+
+    // Catches negative results or deductions when damage/player energy is not positive.
+    @Test
+    void damageDeductionNeverReturnsNegativeEnergy() {
+        assertEquals(0, PsiEnergyDeduction.damageDeduction(5000, 100, -1F));
+        assertEquals(0, PsiEnergyDeduction.damageDeduction(5000, 100, 0F));
+        assertEquals(0, PsiEnergyDeduction.damageDeduction(5000, 0, 1F));
+        assertEquals(0, PsiEnergyDeduction.damageDeduction(5000, -10, 1F));
+        assertEquals(0, PsiEnergyDeduction.damageDeduction(-5000, 100, 1F));
+        assertEquals(0, PsiEnergyDeduction.damageDeduction(10, 100, 1F));
+    }
+
+    private static PlayerPsiState state(int psi, int cooldown, boolean overflowed) {
+        PlayerPsiState state = new PlayerPsiState();
+        state.availablePsi(psi);
+        state.regenCooldown(cooldown);
+        state.overflowed(overflowed);
+        return state;
+    }
+
+    private static void assertState(PlayerPsiState state, int psi, int cooldown, boolean overflowed) {
+        assertAll(
+            () -> assertEquals(psi, state.availablePsi()),
+            () -> assertEquals(cooldown, state.regenCooldown()),
+            () -> assertEquals(overflowed, state.overflowed()));
+    }
+
+    private static void assertResult(PsiEnergyDeduction.Result result, int previousPsi, int psi, int cooldown,
+        int requested, int remaining, float damage, boolean becameOverflowed, boolean skipped) {
+        assertAll(
+            () -> assertEquals(previousPsi, result.previousPsi()),
+            () -> assertEquals(psi, result.availablePsi()),
+            () -> assertEquals(cooldown, result.regenCooldown()),
+            () -> assertEquals(requested, result.batteryRequested()),
+            () -> assertEquals(remaining, result.overflowRemaining()),
+            () -> assertEquals(damage, result.overflowDamage(), 0.000001F),
+            () -> assertEquals(becameOverflowed, result.becameOverflowed()),
+            () -> assertEquals(skipped, result.skipped()));
+    }
+
+    private static final class Battery implements IntUnaryOperator {
+
+        private int balance;
+        private int requested = -1;
+        private final PlayerPsiState state;
+        private final int expectedCooldown;
+
+        private Battery(int balance, PlayerPsiState state, int expectedCooldown) {
+            this.balance = balance;
+            this.state = state;
+            this.expectedCooldown = expectedCooldown;
+        }
+
+        @Override
+        public int applyAsInt(int requested) {
+            assertEquals(0, state.availablePsi(), "Player must be drained before consuming battery");
+            assertEquals(expectedCooldown, state.regenCooldown(), "Cooldown must be applied before battery query");
+            this.requested = requested;
+            int consumed = Math.min(balance, requested);
+            balance -= consumed;
+            return requested - consumed;
+        }
+    }
+}
