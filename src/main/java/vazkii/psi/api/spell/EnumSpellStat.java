package vazkii.psi.api.spell;

import java.util.Locale;

import vazkii.psi.api.cad.EnumCADStat;

public enum EnumSpellStat {

    COMPLEXITY(EnumCADStat.COMPLEXITY),
    POTENCY(EnumCADStat.POTENCY),
    COST(null),
    PROJECTION(EnumCADStat.PROJECTION),
    BANDWIDTH(EnumCADStat.BANDWIDTH);

    private final EnumCADStat target;

    EnumSpellStat(EnumCADStat target) {
        this.target = target;
    }

    public EnumCADStat getTarget() {
        return target;
    }

    public String getName() {
        return "psi.spellstat." + name().toLowerCase(Locale.ROOT);
    }

    public String getDesc() {
        return getName() + ".desc";
    }
}
