package vazkii.psi.client.render.tile;

import net.minecraft.util.AxisAlignedBB;

/** Conservative world bounds from the current Programmer text metrics. */
public final class ProgrammerRenderBounds {

    private ProgrammerRenderBounds() {}

    public static AxisAlignedBB at(int x, int y, int z, double labelExtent, double nameExtent, int fontHeight) {
        double maxU = Math.max(167D, Math.max(labelExtent, 38D + nameExtent));
        double radius = Math.max(0.5D, Math.abs(maxU - 80D) / 300D);
        double growth = Math.max(0D, (double) fontHeight - 9D) / 300D;
        return AxisAlignedBB.getBoundingBox(
            x + .5D - radius - growth,
            y - growth,
            z + .5D - radius - growth,
            x + .5D + radius + growth,
            y + 1.65D + growth,
            z + .5D + radius + growth);
    }
}
