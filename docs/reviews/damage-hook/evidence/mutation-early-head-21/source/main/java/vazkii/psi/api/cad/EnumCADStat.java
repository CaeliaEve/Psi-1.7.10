package vazkii.psi.api.cad;

public enum EnumCADStat {

    EFFICIENCY(EnumCADComponent.ASSEMBLY),
    POTENCY(EnumCADComponent.ASSEMBLY),
    COMPLEXITY(EnumCADComponent.CORE),
    PROJECTION(EnumCADComponent.CORE),
    BANDWIDTH(EnumCADComponent.SOCKET),
    SOCKETS(EnumCADComponent.SOCKET),
    SAVED_VECTORS(EnumCADComponent.SOCKET),
    OVERFLOW(EnumCADComponent.BATTERY);

    private final EnumCADComponent source;

    EnumCADStat(EnumCADComponent s) {
        source = s;
    }

    public EnumCADComponent getSourceType() {
        return source;
    }

    public String getSerializedName() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    public String getName() {
        return "psi.cadstat." + getSerializedName();
    }
}
