package vazkii.psi.api.internal;

public class Quat {
    public final double x = 0;
    public final double y = 0;
    public final double z = 0;
    public final double s = 0;

    public Quat(double scalar, double x, double y, double z) {}
    public static Quat aroundAxis(double x, double y, double z, double angle) { return new Quat(0, 0, 0, 0); }
    public static Quat aroundAxis(Vector3 axis, double angle) { return new Quat(0, 0, 0, 0); }
    public void rotate(Vector3 vector) {}
    @Override public String toString() { return null; }
}
