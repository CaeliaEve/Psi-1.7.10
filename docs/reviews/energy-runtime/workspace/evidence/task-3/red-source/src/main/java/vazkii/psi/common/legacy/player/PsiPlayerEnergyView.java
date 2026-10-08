package vazkii.psi.common.legacy.player;

import java.util.List;
import java.util.Collections;

public final class PsiPlayerEnergyView {
    public int lastAvailablePsi() { return 0; }
    public boolean deductTick() { return false; }
    public List<Deduction> deductions() { return Collections.emptyList(); }
    public static final class Deduction {
        public int current, deduct, cd, elapsed;
        public boolean shatter, invalid;
    }
}
