package vazkii.psi.client.render.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RenderSpellCircleTest {

    @Test
    void alignsTheQuadWithFloorsCeilingsAndWalls() {
        assertOrientation(0, 1, 0, 90, -1, 0);
        assertOrientation(0, -1, 0, 90, 1, 0);
        assertOrientation(1, 0, 0, 90, 0, 1);
        assertOrientation(0, 0, 1, 0, 1, 0);
        assertOrientation(0, 0, -1, 180, 1, 0);
    }

    @Test
    void normalizesDirectionsAndUsesTheFloorForAnInvalidDirection() {
        assertOrientation(0, 2, 2, 45, -1, 0);
        assertOrientation(0, 0, 0, 90, -1, 0);
    }

    private static void assertOrientation(double x, double y, double z, float angle, float axisX, float axisY) {
        RenderSpellCircle.Orientation rotation = RenderSpellCircle.orientation(x, y, z);
        assertEquals(angle, rotation.angle, 1E-5F);
        assertEquals(axisX, rotation.axisX, 1E-5F);
        assertEquals(axisY, rotation.axisY, 1E-5F);
        assertEquals(0F, rotation.axisZ, 1E-5F);
    }
}
