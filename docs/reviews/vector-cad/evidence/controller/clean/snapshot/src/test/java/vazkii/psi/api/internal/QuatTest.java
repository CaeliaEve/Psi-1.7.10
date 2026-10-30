package vazkii.psi.api.internal;

import static org.junit.jupiter.api.Assertions.*;
import static vazkii.psi.api.internal.Vector3Test.*;

import java.util.Locale;

import org.junit.jupiter.api.Test;

class QuatTest {

    // Detects swapped scalar/vector constructor arguments or an incorrect conjugate multiplication.
    @Test
    void directQuaternionRotatesAllComponents() {
        Vector3 vector = new Vector3(1, 2, 3);
        new Quat(2, 3, 4, 5).rotate(vector);
        assertVector(118, 100, 130, vector);
    }

    // Detects wrong angle units, half-angle, signs, or ignored axis coordinates.
    @Test
    void axisAngleFactoriesRotateInRadians() {
        Vector3 vector = new Vector3(1, 0, 0);
        Quat.aroundAxis(0, 0, 1, Math.PI / 2)
            .rotate(vector);
        assertVectorClose(0, 1, 0, vector, 1e-12);
        Vector3 axis = new Vector3(1, 0, 0);
        Vector3 second = new Vector3(0, 1, 0);
        Quat.aroundAxis(axis, Math.PI / 2)
            .rotate(second);
        assertVectorClose(0, 0, 1, second, 1e-12);
        assertVector(1, 0, 0, axis);
    }

    // Detects normalization added to Quat's factory, where the source expects caller normalization.
    @Test
    void factoryKeepsNonUnitAxisScaling() {
        Vector3 vector = new Vector3(1, 2, 3);
        Quat.aroundAxis(0, 0, 2, Math.PI)
            .rotate(vector);
        assertVectorClose(-4, -8, 12, vector, 1e-12);
    }

    // Detects treating zero axis as identity or failing to retain the scalar half-angle.
    @Test
    void zeroAxisKeepsScalarSquaredScaling() {
        Vector3 vector = new Vector3(2, 4, 6);
        Quat.aroundAxis(new Vector3(), Math.PI / 2)
            .rotate(vector);
        assertVectorClose(1, 2, 3, vector, 1e-12);
    }

    // Detects process-locale decimal formatting or wrong scalar/vector display order.
    @Test
    void stringUsesUsLocaleAndSourceComponentOrder() {
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.GERMANY);
            assertEquals("Quaternion:\n  < 2.000000 3.000000 4.000000 5.000000 >\n", new Quat(2, 3, 4, 5).toString());
        } finally {
            Locale.setDefault(previous);
        }
    }
}
