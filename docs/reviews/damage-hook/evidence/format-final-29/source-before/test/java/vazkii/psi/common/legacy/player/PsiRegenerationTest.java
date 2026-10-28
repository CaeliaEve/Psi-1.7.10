package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PsiRegenerationTest {

    // Catches restoring pre-decrement cooldown gating instead of same-tick regeneration.
    @Test
    void cooldownOneRegeneratesInTheSameTick() {
        PsiRegeneration regen = new PsiRegeneration(5000, 100, 0, 0, false, 1, 25);
        assertEquals(0, regen.getRegenCooldown());
        assertEquals(25, regen.getPlayerRegen());
        assertEquals(0, regen.getCadRegen());
    }

    @Test
    void cooldownTwoPreventsRegenerationUntilExplicitlyReleased() {
        PsiRegeneration regen = new PsiRegeneration(5000, 100, 0, 0, true, 2, 25);
        assertEquals(1, regen.getRegenCooldown());
        assertEquals(0, regen.getPlayerRegen());
        assertEquals(0, regen.getCadRegenCost());
        assertFalse(regen.willHealOverflow());
        regen.setRegenCooldown(0);
        assertEquals(25, regen.getPlayerRegen());
    }

    @Test
    void negativePreviousCooldownBecomesZero() {
        PsiRegeneration regen = new PsiRegeneration(5000, 100, 0, 0, false, -3, 25);
        assertEquals(0, regen.getRegenCooldown());
        assertEquals(25, regen.getPlayerRegen());
    }

    // Catches dropping the minimum one CAD point, wrong cost, or rounding up odd cost.
    @Test
    void cadFirstHandlesSingleOddAndExhaustedRegenPoints() {
        PsiRegeneration one = new PsiRegeneration(5000, 100, 10, 9, false, 0, 1);
        assertTrue(one.willRegenCadFirst());
        assertEquals(1, one.getCadRegen());
        assertEquals(1, one.getCadRegenCost());
        assertEquals(0, one.getPlayerRegen());
        PsiRegeneration three = new PsiRegeneration(5000, 100, 10, 9, false, 0, 3);
        assertEquals(1, three.getCadRegen());
        assertEquals(2, three.getCadRegenCost());
        assertEquals(1, three.getPlayerRegen());
        PsiRegeneration twentyFive = new PsiRegeneration(5000, 100, 100, 0, false, 0, 25);
        assertEquals(12, twentyFive.getCadRegen());
        assertEquals(25, twentyFive.getCadRegenCost());
        assertEquals(0, twentyFive.getPlayerRegen());
    }

    @Test
    void playerFirstUsesRemainingPointsForCad() {
        PsiRegeneration regen = new PsiRegeneration(5000, 4990, 100, 90, false, 0, 25);
        regen.regenCadFirst(false);
        assertFalse(regen.willRegenCadFirst());
        assertEquals(10, regen.getPlayerRegen());
        assertEquals(7, regen.getCadRegen());
        assertEquals(15, regen.getCadRegenCost());
    }

    @Test
    void playerLimitReallocatesFromTheOriginalSnapshot() {
        PsiRegeneration regen = new PsiRegeneration(5000, 4990, 100, 90, false, 0, 25);
        regen.regenCadFirst(false);
        assertEquals(-1, regen.getMaxPlayerRegen());
        regen.setMaxPlayerRegen(3);
        assertEquals(3, regen.getMaxPlayerRegen());
        assertEquals(3, regen.getPlayerRegen());
        assertEquals(10, regen.getCadRegen());
        assertEquals(20, regen.getCadRegenCost());
        regen.setMaxPlayerRegen(3);
        assertEquals(3, regen.getPlayerRegen());
        assertEquals(10, regen.getCadRegen());
        regen.setMaxPlayerRegen(-1);
        assertEquals(10, regen.getPlayerRegen());
        assertEquals(7, regen.getCadRegen());
    }

    @Test
    void cadLimitZeroDisablesBatteryAndRestoresPlayerAllocation() {
        PsiRegeneration regen = new PsiRegeneration(5000, 100, 100, 0, false, 0, 25);
        assertEquals(-1, regen.getMaxCadRegen());
        regen.setMaxCadRegen(3);
        assertEquals(3, regen.getCadRegen());
        assertEquals(6, regen.getCadRegenCost());
        assertEquals(19, regen.getPlayerRegen());
        regen.setMaxCadRegen(0);
        assertEquals(0, regen.getMaxCadRegen());
        assertEquals(0, regen.getCadRegen());
        assertEquals(0, regen.getCadRegenCost());
        assertEquals(25, regen.getPlayerRegen());
        regen.setMaxCadRegen(-1);
        assertEquals(12, regen.getCadRegen());
        assertEquals(0, regen.getPlayerRegen());
    }

    @Test
    void modifiersRecalculateInsteadOfAccumulatingPreviousResults() {
        PsiRegeneration regen = new PsiRegeneration(5000, 100, 10, 9, false, 0, 3);
        regen.addRegen(2);
        assertEquals(5, regen.getRegenRate());
        assertEquals(3, regen.getPlayerRegen());
        assertEquals(1, regen.getCadRegen());
        regen.removeRegen(4);
        assertEquals(1, regen.getRegenRate());
        assertEquals(0, regen.getPlayerRegen());
        assertEquals(1, regen.getCadRegen());
        assertEquals(1, regen.getCadRegenCost());
        regen.regenCadFirst(false);
        assertEquals(1, regen.getPlayerRegen());
        assertEquals(0, regen.getCadRegen());
        regen.regenCadFirst(true);
        assertEquals(0, regen.getPlayerRegen());
        assertEquals(1, regen.getCadRegen());
    }

    @Test
    void negativeRateProducesNoPositiveRegenAndRetainsSourceCost() {
        PsiRegeneration regen = new PsiRegeneration(5000, 100, 100, 0, true, 0, 25);
        regen.removeRegen(30);
        assertEquals(-5, regen.getRegenRate());
        assertEquals(0, regen.getPlayerRegen());
        assertEquals(0, regen.getCadRegen());
        assertEquals(-5, regen.getCadRegenCost());
        assertFalse(regen.willHealOverflow());
        regen.addRegen(5);
        assertEquals(0, regen.getRegenRate());
        assertEquals(0, regen.getCadRegenCost());
        assertFalse(regen.willHealOverflow());
    }

    @Test
    void sparePointsHealOverflowEvenWhenNeitherReserveCanStoreMore() {
        PsiRegeneration regen = new PsiRegeneration(5000, 5000, 100, 100, true, 0, 25);
        assertEquals(0, regen.getPlayerRegen());
        assertEquals(0, regen.getCadRegen());
        assertTrue(regen.willHealOverflow());
        PsiRegeneration notOverflowed = new PsiRegeneration(5000, 5000, 100, 100, false, 0, 1);
        assertTrue(notOverflowed.willHealOverflow());
    }

    @Test
    void exactPlayerDeficitLeavesNoPointToHealOverflow() {
        PsiRegeneration regen = new PsiRegeneration(5000, 4975, 0, 0, true, 0, 25);
        assertEquals(25, regen.getPlayerRegen());
        assertFalse(regen.willHealOverflow());
    }

    @Test
    void healingConsumesOnePointBeforePlayerFirstCadAllocation() {
        PsiRegeneration regen = new PsiRegeneration(5000, 4990, 100, 90, true, 0, 25);
        regen.regenCadFirst(false);
        assertEquals(10, regen.getPlayerRegen());
        assertTrue(regen.willHealOverflow());
        assertEquals(14, regen.getCadRegenCost());
        assertEquals(7, regen.getCadRegen());
    }

    // Catches clearing results before the source cooldown early return.
    @Test
    void laterNonzeroCooldownRetainsAlreadyCalculatedResults() {
        PsiRegeneration regen = new PsiRegeneration(5000, 4990, 100, 90, true, 2, 25);
        regen.setRegenCooldown(0);
        assertEquals(5, regen.getPlayerRegen());
        assertEquals(10, regen.getCadRegen());
        assertEquals(20, regen.getCadRegenCost());
        assertFalse(regen.willHealOverflow());
        regen.setRegenCooldown(2);
        regen.addRegen(100);
        regen.setMaxPlayerRegen(0);
        regen.setMaxCadRegen(0);
        regen.regenCadFirst(false);
        assertEquals(2, regen.getRegenCooldown());
        assertEquals(125, regen.getRegenRate());
        assertEquals(5, regen.getPlayerRegen());
        assertEquals(10, regen.getCadRegen());
        assertEquals(20, regen.getCadRegenCost());
        regen.setRegenCooldown(0);
        assertEquals(0, regen.getPlayerRegen());
        assertEquals(0, regen.getCadRegen());
        assertEquals(0, regen.getCadRegenCost());
        assertTrue(regen.willHealOverflow());
        regen.setRegenCooldown(-1);
        regen.removeRegen(200);
        assertTrue(regen.willHealOverflow());
    }

    @Test
    void inputSnapshotRemainsUnchangedByModifiers() {
        PsiRegeneration regen = new PsiRegeneration(5000, 4990, 100, 90, true, 1, 25);
        regen.addRegen(2);
        regen.setRegenCooldown(0);
        assertEquals(5000, regen.getPlayerPsiCapacity());
        assertEquals(4990, regen.getPlayerPsi());
        assertEquals(100, regen.getCadPsiCapacity());
        assertEquals(90, regen.getCadPsi());
        assertEquals(25, regen.getBaseRegenRate());
        assertEquals(1, regen.getPreviousRegenCooldown());
        assertTrue(regen.wasOverflowed());
        assertEquals(27, regen.getRegenRate());
    }
}
