/*
 * This class is distributed as part of the Psi Mod.
 * Get the Source Code in GitHub:
 * https://github.com/Vazkii/Psi
 * Psi is Open Source and distributed under the
 * Psi License: https://psi.vazkii.net/license.php
 */
package vazkii.psi.api.internal;

import java.util.Formatter;
import java.util.Locale;

public class Quat {

    public final double x;
    public final double y;
    public final double z;
    public final double s;

    public Quat(double scalar, double x, double y, double z) {
        s = scalar;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public static Quat aroundAxis(double x, double y, double z, double angle) {
        angle *= 0.5D;
        double sine = Math.sin(angle);
        return new Quat(Math.cos(angle), x * sine, y * sine, z * sine);
    }

    public static Quat aroundAxis(Vector3 axis, double angle) {
        return aroundAxis(axis.x, axis.y, axis.z, angle);
    }

    public void rotate(Vector3 vector) {
        double scalar = -x * vector.x - y * vector.y - z * vector.z;
        double productX = s * vector.x + y * vector.z - z * vector.y;
        double productY = s * vector.y - x * vector.z + z * vector.x;
        double productZ = s * vector.z + x * vector.y - y * vector.x;
        vector.x = productX * s - scalar * x - productY * z + productZ * y;
        vector.y = productY * s - scalar * y + productX * z - productZ * x;
        vector.z = productZ * s - scalar * z - productX * y + productY * x;
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        Formatter formatter = new Formatter(builder, Locale.US);
        formatter.format("Quaternion:\n");
        formatter.format("  < %f %f %f %f >\n", s, x, y, z);
        formatter.close();
        return builder.toString();
    }
}
