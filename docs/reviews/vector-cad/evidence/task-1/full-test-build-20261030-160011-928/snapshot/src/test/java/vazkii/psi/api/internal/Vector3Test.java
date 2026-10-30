package vazkii.psi.api.internal;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class Vector3Test {

    // Detects wrong component signs and cross-product writes that reuse already-mutated coordinates.
    @Test
    void arithmeticUsesAllThreeComponents() {
        Vector3 a = new Vector3(2, -3, 6);
        Vector3 b = new Vector3(-1, 4, 2);
        assertVector(
            1,
            1,
            8,
            a.copy()
                .add(b));
        assertVector(
            3,
            -7,
            4,
            a.copy()
                .subtract(b));
        assertVector(
            3,
            -7,
            4,
            a.copy()
                .sub(b));
        assertVector(
            -30,
            -10,
            5,
            a.copy()
                .crossProduct(b));
        assertEquals(-2D, a.dotProduct(b));
        assertEquals(7D, a.mag());
        assertEquals(49D, a.magSquared());
        assertVector(2, -3, 6, a);
        assertVector(-1, 4, 2, b);
    }

    // Detects dropped scalar/component mutations or replacing the receiver in chainable operations.
    @Test
    void mutatorsReturnTheirReceiver() {
        Vector3 vector = new Vector3();
        assertSame(vector, vector.set(2, -3, 6));
        assertSame(vector, vector.add(1, 2, -4));
        assertVector(3, -1, 2, vector);
        assertSame(vector, vector.multiply(2));
        assertVector(6, -2, 4, vector);
        assertSame(vector, vector.negate());
        assertVector(-6, 2, -4, vector);
        assertSame(vector, vector.add(new Vector3(1, 2, 3)));
        assertVector(-5, 4, -1, vector);
        assertSame(vector, vector.subtract(new Vector3(1, 2, 3)));
        assertVector(-6, 2, -4, vector);
        assertSame(vector, vector.sub(new Vector3(1, 2, 3)));
        assertVector(-7, 0, -7, vector);
        assertSame(vector, vector.crossProduct(new Vector3(0, 1, 0)));
        assertVector(7, 0, -7, vector);
        assertSame(vector, vector.set(new Vector3(0, 3, 0)));
        assertSame(vector, vector.normalize());
        assertVector(0, 1, 0, vector);
        assertSame(vector, vector.project(new Vector3(0, 2, 0)));
        assertVector(0, 1, 0, vector);
        assertSame(vector, vector.rotate(0, new Vector3(0, 0, 1)));
        assertVector(0, 1, 0, vector);
    }

    // Detects aliasing in copy, the copy constructor, or set(Vector3).
    @Test
    void copiesAndSetRemainIndependentAfterMutation() {
        Vector3 original = new Vector3(2, -3, 6);
        Vector3 copy = original.copy();
        Vector3 constructed = new Vector3(original);
        Vector3 assigned = new Vector3().set(original);
        assertNotSame(original, copy);
        original.set(7, 8, 9);
        assertVector(2, -3, 6, copy);
        assertVector(2, -3, 6, constructed);
        assertVector(2, -3, 6, assigned);
        copy.set(4, 5, 6);
        assigned.set(10, 11, 12);
        assertVector(7, 8, 9, original);
        assertVector(2, -3, 6, constructed);
    }

    // Detects divide-by-zero normalization or using squared magnitude instead of length.
    @Test
    void normalizePreservesZeroAndScalesByLength() {
        Vector3 zero = new Vector3();
        assertSame(zero, zero.normalize());
        assertVector(0, 0, 0, zero);
        assertVectorClose(0, 0.6, 0.8, new Vector3(0, 3, 4).normalize(), 1e-12);
        assertVector(0, 0, 0, Vector3.zero);
    }

    // Detects broad clamping that destroys non-unit dot products or inclusive endpoint clamps.
    @Test
    void dotProductClampsOnlyTheSourceOpenIntervals() {
        Vector3 unit = new Vector3(1, 0, 0);
        assertEquals(1D, unit.dotProduct(new Vector3(1.000005, 0, 0)));
        assertEquals(-1D, unit.dotProduct(new Vector3(-1.000005, 0, 0)));
        assertEquals(1.00001D, unit.dotProduct(new Vector3(1.00001, 0, 0)));
        assertEquals(-1.00001D, unit.dotProduct(new Vector3(-1.00001, 0, 0)));
        assertEquals(0.999995D, unit.dotProduct(new Vector3(0.999995, 0, 0)));
        assertEquals(-0.999995D, unit.dotProduct(new Vector3(-0.999995, 0, 0)));
        assertEquals(1D, unit.dotProduct(unit));
        assertEquals(-1D, unit.dotProduct(new Vector3(-1, 0, 0)));
        assertEquals(12D, new Vector3(2, 0, 0).dotProduct(new Vector3(6, 0, 0)));
    }

    // Detects projection onto zero producing NaN or forgetting to divide by axis magnitude squared.
    @Test
    void projectHandlesZeroAndNonUnitTargets() {
        assertVector(0, 0, 0, new Vector3(2, -3, 6).project(new Vector3()));
        Vector3 target = new Vector3(2, 0, 0);
        assertVector(2, 0, 0, new Vector3(2, -3, 6).project(target));
        assertVector(2, 0, 0, target);
        Vector3 self = new Vector3(2, -3, 6);
        assertSame(self, self.project(self));
        assertVector(2, -3, 6, self);
    }

    // Detects degree conversion, missing axis normalization, or mutating the caller's axis.
    @Test
    void rotateUsesRadiansAndAnIndependentNormalizedAxis() {
        Vector3 axis = new Vector3(0, 0, 2);
        assertVectorClose(0, 1, 0, new Vector3(1, 0, 0).rotate(Math.PI / 2, axis), 1e-12);
        assertVector(0, 0, 2, axis);
        Vector3 selfAxis = new Vector3(0, 0, 2);
        assertVectorClose(0, 0, 2, selfAxis.rotate(Math.PI / 2, selfAxis), 1e-12);
    }

    // Detects replacing the source's zero-axis quaternion calculation with identity.
    @Test
    void zeroRotationAxisRetainsSourceScaling() {
        assertVectorClose(1, 2, 3, new Vector3(2, 4, 6).rotate(Math.PI / 2, new Vector3()), 1e-12);
    }

    // Detects treating nonzero multi-axis vectors as axial or epsilon-sanitizing small components.
    @Test
    void predicatesUseExactComponentZeros() {
        assertTrue(new Vector3().isZero());
        assertTrue(new Vector3(-0D, 0, 0).isZero());
        assertFalse(new Vector3(0, 0, 1e-20).isZero());
        assertTrue(new Vector3().isAxial());
        assertTrue(new Vector3(2, 0, 0).isAxial());
        assertTrue(new Vector3(0, -3, 0).isAxial());
        assertTrue(new Vector3(0, 0, 6).isAxial());
        assertFalse(new Vector3(1, 1, 0).isAxial());
        assertFalse(new Vector3(1, 0, 1).isAxial());
        assertFalse(new Vector3(0, 1, 1).isAxial());
        assertFalse(new Vector3(1, 1, 1).isAxial());
    }

    // Detects replacing five significant digits/HALF_UP with fixed decimal places or default rounding.
    @Test
    void stringUsesFiveSignificantDigitsAndHalfUp() {
        assertEquals("Vector[1.2346, -9.8765, 12346]", new Vector3(1.23456, -9.87654, 12345.6).toString());
        assertEquals("Vector[1.2346, 0, 0]", new Vector3(1.23455, 0, 0).toString());
        assertThrows(NumberFormatException.class, () -> new Vector3(Double.NaN, 0, 0).toString());
    }

    // Detects identity-based equality, omitted components, or changing the source signed-zero behavior.
    @Test
    void equalityAndHashRetainSourceValueSemantics() {
        Vector3 vector = new Vector3(2, -3, 6);
        assertEquals(new Vector3(2, -3, 6), vector);
        assertNotEquals(new Vector3(3, -3, 6), vector);
        assertNotEquals(new Vector3(2, -2, 6), vector);
        assertNotEquals(new Vector3(2, -3, 5), vector);
        assertNotEquals(null, vector);
        assertNotEquals("Vector", vector);
        assertEquals(new Vector3(), new Vector3(-0D, 0, 0));
        assertEquals(29791, new Vector3().hashCode());
        assertEquals(-2147453857, new Vector3(-0D, 0, 0).hashCode());
        assertNotEquals(new Vector3(Double.NaN, 0, 0), new Vector3(Double.NaN, 0, 0));
    }

    static void assertVector(double x, double y, double z, Vector3 actual) {
        assertVectorClose(x, y, z, actual, 0);
    }

    static void assertVectorClose(double x, double y, double z, Vector3 actual, double tolerance) {
        assertNotNull(actual);
        assertAll(
            () -> assertEquals(x, actual.x, tolerance, "x"),
            () -> assertEquals(y, actual.y, tolerance, "y"),
            () -> assertEquals(z, actual.z, tolerance, "z"));
    }
}
