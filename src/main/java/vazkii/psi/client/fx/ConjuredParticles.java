package vazkii.psi.client.fx;

import java.util.Arrays;

import net.minecraft.client.Minecraft;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import vazkii.psi.api.cad.CADComponentLookup;
import vazkii.psi.common.block.BlockConjured;
import vazkii.psi.common.block.base.ModConjuredBlock;
import vazkii.psi.common.block.tile.TileConjured;

/** Original twelve-edge outline and light mote emission driven by native display ticks. */
public final class ConjuredParticles {

    private static final int[][] HIDDEN = { { 0, 1, 2, 3 }, { 4, 5, 6, 7 }, { 3, 7, 8, 11 }, { 1, 5, 9, 10 },
        { 0, 4, 8, 9 }, { 2, 6, 10, 11 } };
    private static final int[][] EDGES = { { 0, 0, 0, 0, 0, 1 }, { 0, 0, 1, 1, 0, 0 }, { 1, 0, 0, 0, 0, 1 },
        { 0, 0, 0, 1, 0, 0 }, { 0, 1, 0, 0, 0, 1 }, { 0, 1, 1, 1, 0, 0 }, { 1, 1, 0, 0, 0, 1 }, { 0, 1, 0, 1, 0, 0 },
        { 0, 0, 0, 0, 1, 0 }, { 0, 0, 1, 0, 1, 0 }, { 1, 0, 1, 0, 1, 0 }, { 1, 0, 0, 0, 1, 0 } };

    private ConjuredParticles() {}

    public static void emit(TileConjured tile) {
        World world = tile.getWorldObj();
        Minecraft mc = Minecraft.getMinecraft();
        if (world == null || !world.isRemote || mc.theWorld != world) return;
        int x = tile.xCoord, y = tile.yCoord, z = tile.zCoord;
        int color = CADComponentLookup.color(tile.colorizer);
        float r = (color >> 16 & 255) / 255F, g = (color >> 8 & 255) / 255F, b = (color & 255) / 255F;
        int mode = world.getBlockMetadata(x, y, z) & (BlockConjured.SOLID | BlockConjured.LIGHT);
        if (world.getBlock(x, y, z) == ModConjuredBlock.BLOCK && (mode & BlockConjured.SOLID) != 0) {
            boolean[] edges = new boolean[12];
            Arrays.fill(edges, true);
            for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
                int nx = x + direction.offsetX, ny = y + direction.offsetY, nz = z + direction.offsetZ;
                if (world.getBlock(nx, ny, nz) == ModConjuredBlock.BLOCK
                    && (world.getBlockMetadata(nx, ny, nz) & 3) == mode)
                    for (int edge : HIDDEN[direction.ordinal()]) edges[edge] = false;
            }
            for (int i = 0; i < 12; i++) if (edges[i]) {
                int[] edge = EDGES[i];
                mc.effectRenderer.addEffect(
                    new FXSparkle(
                        world,
                        x + edge[0],
                        y + edge[1],
                        z + edge[2],
                        2.75F,
                        r,
                        g,
                        b,
                        15,
                        edge[3] * .1F,
                        edge[4] * .1F,
                        edge[5] * .1F));
            }
        } else if (Math.random() < .5) {
            double px = x + .5 + (Math.random() - .5) * .15F, py = y + .25 + (Math.random() - .5) * .05F,
                pz = z + .5 + (Math.random() - .5) * .15F;
            float size = .2F + (float) Math.random() * .1F, motion = .01F + (float) Math.random() * .015F;
            mc.effectRenderer.addEffect(new FXWisp(world, px, py, pz, 0, motion, 0, size, r, g, b, 1));
        }
    }
}
