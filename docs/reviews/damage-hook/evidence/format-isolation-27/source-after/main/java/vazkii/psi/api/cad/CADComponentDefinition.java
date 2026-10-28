package vazkii.psi.api.cad;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/** Immutable static component data; independent of modern codecs and registries. */
public final class CADComponentDefinition {

    private final EnumCADComponent type;
    private final Map<EnumCADStat, Integer> stats;
    private final Integer color;
    private final String model;

    public CADComponentDefinition(EnumCADComponent type, Map<EnumCADStat, Integer> stats, Integer color, String model) {
        if (type == null || stats == null) throw new IllegalArgumentException("Component type and stats are required");
        EnumMap<EnumCADStat, Integer> copy = new EnumMap<>(EnumCADStat.class);
        for (Map.Entry<EnumCADStat, Integer> entry : stats.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null
                || entry.getKey()
                    .getSourceType() != type)
                throw new IllegalArgumentException("Stat does not belong to component type");
            copy.put(entry.getKey(), entry.getValue());
        }
        if (type == EnumCADComponent.DYE && color == null) throw new IllegalArgumentException("Dye color is required");
        if (type != EnumCADComponent.DYE && color != null)
            throw new IllegalArgumentException("Only dyes define colors");
        if (type != EnumCADComponent.ASSEMBLY && model != null)
            throw new IllegalArgumentException("Only assemblies define models");
        this.type = type;
        this.stats = Collections.unmodifiableMap(copy);
        this.color = color == null ? null : Integer.valueOf(color | 0xFF000000);
        this.model = model;
    }

    public EnumCADComponent type() {
        return type;
    }

    public int stat(EnumCADStat stat) {
        Integer value = stats.get(stat);
        return value == null ? 0 : value;
    }

    public Map<EnumCADStat, Integer> stats() {
        return stats;
    }

    public Integer color() {
        return color;
    }

    public String model() {
        return model;
    }
}
