package vazkii.psi.common.legacy.player;

import java.util.function.IntUnaryOperator;

/** Pure player-energy deduction, with battery consumption supplied by the adapter. */
public final class PsiEnergyDeduction {

    private PsiEnergyDeduction() {}

    public static Result deduct(PlayerPsiState state, int amount, int cooldown, int cadStoredPsi,
        IntUnaryOperator consumeBattery, boolean loopcasting, boolean shatter) {
        Result result = prepare(state, amount, cooldown, cadStoredPsi, consumeBattery, loopcasting, shatter);
        if (result.becameOverflowed()) {
            state.overflowed(true);
        }
        return result;
    }

    /** Applies payment before hurt listeners run, preserving the original overflow flag. */
    static Result prepare(PlayerPsiState state, int amount, int cooldown, int cadStoredPsi,
        IntUnaryOperator consumeBattery, boolean loopcasting, boolean shatter) {
        int previousPsi = state.availablePsi();
        if (consumeBattery != null && cadStoredPsi == -1) {
            return new Result(previousPsi, previousPsi, state.regenCooldown(), 0, 0, 0F, false, true);
        }

        state.availablePsi(previousPsi - amount);
        if (state.regenCooldown() < cooldown) {
            state.regenCooldown(cooldown);
        }

        int batteryRequested = 0;
        int overflow = 0;
        float damage = 0F;
        boolean becameOverflowed = false;
        if (state.availablePsi() < 0) {
            overflow = -state.availablePsi();
            state.availablePsi(0);
            if (consumeBattery != null) {
                batteryRequested = overflow;
                overflow = consumeBattery.applyAsInt(overflow);
            }
            if (!shatter && overflow > 0) {
                damage = (float) overflow / (loopcasting ? 50 : 125);
                becameOverflowed = true;
            }
        }
        return new Result(
            previousPsi,
            state.availablePsi(),
            state.regenCooldown(),
            batteryRequested,
            overflow,
            damage,
            becameOverflowed,
            false);
    }

    public static int damageDeduction(int totalPsi, int availablePsi, float damage) {
        int deduction = (int) (totalPsi * 0.02 * damage);
        return deduction > 0 && availablePsi > 0 ? Math.min(deduction, availablePsi) : 0;
    }

    public static final class Result {

        private final int previousPsi;
        private final int availablePsi;
        private final int regenCooldown;
        private final int batteryRequested;
        private final int overflowRemaining;
        private final float overflowDamage;
        private final boolean becameOverflowed;
        private final boolean skipped;

        private Result(int previousPsi, int availablePsi, int regenCooldown, int batteryRequested,
            int overflowRemaining, float overflowDamage, boolean becameOverflowed, boolean skipped) {
            this.previousPsi = previousPsi;
            this.availablePsi = availablePsi;
            this.regenCooldown = regenCooldown;
            this.batteryRequested = batteryRequested;
            this.overflowRemaining = overflowRemaining;
            this.overflowDamage = overflowDamage;
            this.becameOverflowed = becameOverflowed;
            this.skipped = skipped;
        }

        public int previousPsi() {
            return previousPsi;
        }

        public int availablePsi() {
            return availablePsi;
        }

        public int regenCooldown() {
            return regenCooldown;
        }

        public int batteryRequested() {
            return batteryRequested;
        }

        public int overflowRemaining() {
            return overflowRemaining;
        }

        public float overflowDamage() {
            return overflowDamage;
        }

        public boolean becameOverflowed() {
            return becameOverflowed;
        }

        public boolean skipped() {
            return skipped;
        }
    }
}
