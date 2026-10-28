package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.util.function.IntUnaryOperator;

import org.junit.jupiter.api.Test;

class PsiEnergyDeductionTest {

    // Catches setting overflow before damage listeners can observe the original flag.
    @Test
    void prepareAppliesEnergyAndBatteryBeforeHurtWithoutSettingOverflow() {
        PlayerPsiState state = state(20, 0, false);
        Battery battery = new Battery(10, state, 7);
        PsiEnergyDeduction.Result result = PsiEnergyDeduction.prepare(state, 100, 7, 10, battery, false, false);
        assertResult(result, 20, 0, 7, 80, 70, 0.56F, true, false);
        assertState(state, 0, 7, false);
        assertEquals(0, battery.balance);
        assertEquals(80, battery.requested);
    }

    // Catches resetting an existing flag or suppressing a repeated overflow branch.
    @Test
    void prepareRetainsExistingOverflow() {
        PlayerPsiState state = state(20, 0, true);
        PsiEnergyDeduction.Result result = PsiEnergyDeduction.prepare(state, 100, 7, 10, n -> n - 10, false, false);
        assertResult(result, 20, 0, 7, 80, 70, 0.56F, true, false);
        assertState(state, 0, 7, true);
    }

    // Catches bypassing battery consumption in shatter or creating overload damage/flag.
    @Test
    void prepareShatterConsumesWithoutDamageOrNewOverflow() {
        PlayerPsiState state = state(20, 0, false);
        PsiEnergyDeduction.Result result = PsiEnergyDeduction.prepare(state, 100, 7, 10, n -> n - 10, false, true);
        assertResult(result, 20, 0, 7, 80, 70, 0F, false, false);
        assertState(state, 0, 7, false);
    }

    // Catches breaking the public adapter's previously accepted overflow mutation.
    @Test
    void publicDeductStillSetsOverflowWithThePreHurtFixture() {
        PlayerPsiState state = state(20, 0, false);
        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 100, 7, 10, n -> n - 10, false, false);
        assertResult(result, 20, 0, 7, 80, 70, 0.56F, true, false);
        assertState(state, 0, 7, true);
    }

    // Catches missing player deduction, wrong battery request, or reversed mutation order.
    @Test
    void normalOverflowConsumesPlayerThenBatteryAndRaisesCooldown() {
        PlayerPsiState state = state(100, 5, false);
        Battery battery = new Battery(20, state, 20);
        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, 20, battery, false, false);
        assertResult(result, 100, 0, 20, 50, 30, 0.24F, true, false);
        assertState(state, 0, 20, true);
        assertEquals(0, battery.balance);
        assertEquals(50, battery.requested);
    }

    // Catches using the normal damage denominator for looping, or lowering existing cooldown.
    @Test
    void loopingOverflowKeepsLongerCooldownAndUsesLoopDamage() {
        PlayerPsiState state = state(100, 35, false);
        Battery battery = new Battery(20, state, 35);
        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, 20, battery, true, false);
        assertResult(result, 100, 0, 35, 50, 30, 0.6F, true, false);
        assertState(state, 0, 35, true);
        assertEquals(0, battery.balance);
    }

    // Catches returning false merely because the previous state was already overflowed.
    @Test
    void repeatedOverflowStillReportsTheOverflowBranch() {
        PlayerPsiState state = state(100, 5, true);
        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, 0, null, false, false);
        assertResult(result, 100, 0, 20, 0, 50, 0.4F, true, false);
        assertState(state, 0, 20, true);
    }

    // Catches skipping consumption for shatter or creating shatter damage/overflow state.
    @Test
    void shatterConsumesBatteryWithoutCreatingOverflow() {
        PlayerPsiState state = state(100, 5, false);
        Battery battery = new Battery(20, state, 20);
        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, 20, battery, true, true);
        assertResult(result, 100, 0, 20, 50, 30, 0F, false, false);
        assertState(state, 0, 20, false);
        assertEquals(0, battery.balance);
    }

    // Catches clearing existing overflow during a shatter deduction.
    @Test
    void shatterRetainsExistingOverflow() {
        PlayerPsiState state = state(100, 5, true);
        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, 0, null, false, true);
        assertResult(result, 100, 0, 20, 0, 50, 0F, false, false);
        assertState(state, 0, 20, true);
    }

    // Catches over-consuming a battery or treating fully satisfied overflow as damage.
    @Test
    void sufficientBatteryLeavesItsRemainderAndPreservesExistingOverflow() {
        PlayerPsiState state = state(100, 5, true);
        Battery battery = new Battery(80, state, 20);
        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, 80, battery, false, false);
        assertResult(result, 100, 0, 20, 50, 0, 0F, false, false);
        assertState(state, 0, 20, true);
        assertEquals(30, battery.balance);
    }

    // Catches querying/consuming a battery when the player can pay, including exact payment.
    @Test
    void sufficientPlayerDoesNotConsumeBattery() {
        for (int amount : new int[] { 40, 100 }) {
            PlayerPsiState state = state(100, 5, true);
            Battery battery = new Battery(80, state, 20);
            PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, amount, 20, 80, battery, false, false);
            assertResult(result, 100, amount == 40 ? 60 : 0, 20, 0, 0, 0F, false, false);
            assertState(state, amount == 40 ? 60 : 0, 20, true);
            assertEquals(80, battery.balance);
            assertEquals(-1, battery.requested);
        }
    }

    // Catches applying any mutation or battery request before the infinite-CAD guard.
    @Test
    void infiniteStoredBatteryShortCircuitsEveryMutation() {
        PlayerPsiState state = state(100, 5, true);
        Battery battery = new Battery(80, state, 20);
        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, -1, battery, false, false);
        assertResult(result, 100, 100, 5, 0, 0, 0F, false, true);
        assertState(state, 100, 5, true);
        assertEquals(80, battery.balance);
        assertEquals(-1, battery.requested);
    }

    // Catches confusing empty storage with an absent CAD and suppressing its consumption query.
    @Test
    void emptyButPresentCadStillReceivesTheBatteryRequest() {
        PlayerPsiState state = state(100, 5, false);
        Battery battery = new Battery(0, state, 20);
        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, 0, battery, false, false);
        assertResult(result, 100, 0, 20, 50, 50, 0.4F, true, false);
        assertState(state, 0, 20, true);
        assertEquals(0, battery.balance);
        assertEquals(50, battery.requested);
    }

    // Catches calling an absent battery or applying the -1 guard without a real CAD.
    @Test
    void absentCadLeavesTheWholeDeficitForOverflow() {
        PlayerPsiState state = state(100, 5, false);
        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, -1, null, false, false);
        assertResult(result, 100, 0, 20, 0, 50, 0.4F, true, false);
        assertState(state, 0, 20, true);
    }

    // Catches adding an unauthorized nonnegative clamp to the source subtraction/cooldown.
    @Test
    void zeroAndNegativeDeductionRetainSourceArithmetic() {
        PlayerPsiState state = state(100, -5, false);
        PsiEnergyDeduction.Result zero = PsiEnergyDeduction.deduct(state, 0, -8, 0, null, false, false);
        assertResult(zero, 100, 100, -5, 0, 0, 0F, false, false);
        PsiEnergyDeduction.Result negative = PsiEnergyDeduction.deduct(state, -20, -3, 0, null, false, false);
        assertResult(negative, 100, 120, -3, 0, 0, 0F, false, false);
        assertState(state, 120, -3, false);
    }

    // Catches replacing the source double literal with float, which rounds this fixture to 7.
    @Test
    void damageDeductionPreservesDoubleLiteralPromotion() {
        assertEquals(6, PsiEnergyDeduction.damageDeduction(500, 500, 0.7F));
    }

    // Catches rounding up fractional deductions or missing the available-energy cap.
    @Test
    void damageDeductionTruncatesSourceFormulaAndCapsAtAvailableEnergy() {
        assertEquals(150, PsiEnergyDeduction.damageDeduction(5000, 5000, 1.5F));
        assertEquals(40, PsiEnergyDeduction.damageDeduction(5000, 40, 1.5F));
        assertEquals(1, PsiEnergyDeduction.damageDeduction(75, 100, 1F));
    }

    // Catches negative results or deductions when damage/player energy is not positive.
    @Test
    void damageDeductionNeverReturnsNegativeEnergy() {
        assertEquals(0, PsiEnergyDeduction.damageDeduction(5000, 100, -1F));
        assertEquals(0, PsiEnergyDeduction.damageDeduction(5000, 100, 0F));
        assertEquals(0, PsiEnergyDeduction.damageDeduction(5000, 0, 1F));
        assertEquals(0, PsiEnergyDeduction.damageDeduction(5000, -10, 1F));
        assertEquals(0, PsiEnergyDeduction.damageDeduction(-5000, 100, 1F));
        assertEquals(0, PsiEnergyDeduction.damageDeduction(10, 100, 1F));
    }

    private static PlayerPsiState state(int psi, int cooldown, boolean overflowed) {
        PlayerPsiState state = new PlayerPsiState();
        state.availablePsi(psi);
        state.regenCooldown(cooldown);
        state.overflowed(overflowed);
        return state;
    }

    private static void assertState(PlayerPsiState state, int psi, int cooldown, boolean overflowed) {
        assertAll(
            () -> assertEquals(psi, state.availablePsi()),
            () -> assertEquals(cooldown, state.regenCooldown()),
            () -> assertEquals(overflowed, state.overflowed()));
    }

    private static void assertResult(PsiEnergyDeduction.Result result, int previousPsi, int psi, int cooldown,
        int requested, int remaining, float damage, boolean becameOverflowed, boolean skipped) {
        assertAll(
            () -> assertEquals(previousPsi, result.previousPsi()),
            () -> assertEquals(psi, result.availablePsi()),
            () -> assertEquals(cooldown, result.regenCooldown()),
            () -> assertEquals(requested, result.batteryRequested()),
            () -> assertEquals(remaining, result.overflowRemaining()),
            () -> assertEquals(damage, result.overflowDamage(), 0.000001F),
            () -> assertEquals(becameOverflowed, result.becameOverflowed()),
            () -> assertEquals(skipped, result.skipped()));
    }

    private static final class Battery implements IntUnaryOperator {

        private int balance;
        private int requested = -1;
        private final PlayerPsiState state;
        private final int expectedCooldown;

        private Battery(int balance, PlayerPsiState state, int expectedCooldown) {
            this.balance = balance;
            this.state = state;
            this.expectedCooldown = expectedCooldown;
        }

        @Override
        public int applyAsInt(int requested) {
            assertEquals(0, state.availablePsi(), "Player must be drained before consuming battery");
            assertEquals(expectedCooldown, state.regenCooldown(), "Cooldown must be applied before battery query");
            this.requested = requested;
            int consumed = Math.min(balance, requested);
            balance -= consumed;
            return requested - consumed;
        }
    }
}
