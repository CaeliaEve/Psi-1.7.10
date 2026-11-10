package vazkii.psi.client.render.tile;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.AxisAlignedBB;

import org.junit.jupiter.api.Test;

class ProgrammerRenderBoundsTest {

    @Test
    void worldBoundsIncludeLongNamesAndLabelsWithCurrentFontMetricsAndHeight() {
        // Catches missing world offsets, clipped long text, and reused old width/height metrics.
        assertBounds(ProgrammerRenderBounds.at(10, 64, -20, 30, 70, 9), 10, 64, -20, 11, 65.65, -19);
        assertBounds(ProgrammerRenderBounds.at(10, 64, -20, 30, 942, 9), 7.5, 64, -22.5, 13.5, 65.65, -16.5);
        assertBounds(ProgrammerRenderBounds.at(10, 64, -20, 980, 70, 9), 7.5, 64, -22.5, 13.5, 65.65, -16.5);
        assertBounds(ProgrammerRenderBounds.at(10, 64, -20, 30, 70, 309), 9, 63, -21, 12, 66.65, -18);
    }

    private static void assertBounds(AxisAlignedBB box, double minX, double minY, double minZ, double maxX, double maxY,
        double maxZ) {
        assertEquals(minX, box.minX, 1e-9, "minX");
        assertEquals(minY, box.minY, 1e-9, "minY");
        assertEquals(minZ, box.minZ, 1e-9, "minZ");
        assertEquals(maxX, box.maxX, 1e-9, "maxX");
        assertEquals(maxY, box.maxY, 1e-9, "maxY");
        assertEquals(maxZ, box.maxZ, 1e-9, "maxZ");
    }
}
