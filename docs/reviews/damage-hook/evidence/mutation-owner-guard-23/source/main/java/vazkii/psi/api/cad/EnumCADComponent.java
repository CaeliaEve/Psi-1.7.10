package vazkii.psi.api.cad;

public enum EnumCADComponent {

    ASSEMBLY,
    CORE,
    SOCKET,
    BATTERY,
    DYE;

    public String getSerializedName() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    public String getName() {
        return "psi.component." + getSerializedName();
    }
}
