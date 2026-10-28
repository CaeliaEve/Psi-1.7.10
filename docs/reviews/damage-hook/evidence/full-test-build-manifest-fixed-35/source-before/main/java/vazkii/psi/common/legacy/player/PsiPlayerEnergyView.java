package vazkii.psi.common.legacy.player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/** Transient interpolation and deduction animations; never serialized with PlayerPsiState. */
public final class PsiPlayerEnergyView {

    private int lastAvailablePsi;
    private boolean deductTick;
    private final List<Deduction> deductions = new ArrayList<>();

    public int lastAvailablePsi() {
        return lastAvailablePsi;
    }

    public boolean deductTick() {
        return deductTick;
    }

    public List<Deduction> deductions() {
        return Collections.unmodifiableList(deductions);
    }

    public void capture(int available) {
        lastAvailablePsi = available;
    }

    public void deducted(int previous, int amount, boolean shatter) {
        deductTick = true;
        if (amount > previous) amount = previous;
        if (amount < 0) amount = 0;
        if (amount != 0) deductions.add(new Deduction(previous, amount, shatter));
    }

    void beginTick(int available) {
        if (deductTick) deductTick = false;
        else lastAvailablePsi = available;
    }

    void endTick() {
        for (Iterator<Deduction> iterator = deductions.iterator(); iterator.hasNext();) {
            Deduction deduction = iterator.next();
            if (deduction.invalid) iterator.remove();
            else deduction.tick();
        }
    }

    public static final class Deduction {

        public final int current, deduct, cd = 20;
        public final boolean shatter;
        public int elapsed;
        public boolean invalid;

        private Deduction(int current, int deduct, boolean shatter) {
            this.current = current;
            this.deduct = deduct;
            this.shatter = shatter;
        }

        private void tick() {
            elapsed++;
            if (elapsed >= cd) invalid = true;
        }

        public float getPercentile(float partialTicks) {
            return 1F - Math.min(1F, (elapsed + partialTicks) / cd);
        }
    }
}
