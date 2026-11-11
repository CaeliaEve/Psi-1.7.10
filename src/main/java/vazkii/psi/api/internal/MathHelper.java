/*
 * This class is distributed as part of the Psi Mod.
 * Get the Source Code in GitHub:
 * https://github.com/Vazkii/Psi
 * Psi is Open Source and distributed under the
 * Psi License: https://psi.vazkii.net/license.php
 */
package vazkii.psi.api.internal;

import java.util.LinkedHashSet;

import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.Vec3;

public final class MathHelper {

    private MathHelper() {}

    public static LinkedHashSet<ChunkCoordinates> getBlocksAlongRay(Vec3 origin, Vec3 end, int maxBlocks) {
        if (maxBlocks == 0) return new LinkedHashSet<>();
        return getBlocksAlongRay(new Vector3(origin), new Vector3(end), maxBlocks);
    }

    private static int sign(double value) {
        return value == 0 ? 0 : value > 0 ? 1 : -1;
    }

    private static double frac(double value) {
        long truncated = (long) value;
        long floor = value < truncated ? truncated - 1 : truncated;
        return value - floor;
    }

    public static float pointDistancePlane(double x1, double y1, double x2, double y2) {
        return (float) Math.hypot(x1 - x2, y1 - y2);
    }

    public static double pointDistanceSpace(double x1, double y1, double z1, double x2, double y2, double z2) {
        return Math.sqrt(Math.pow(x1 - x2, 2) + Math.pow(y1 - y2, 2) + Math.pow(z1 - z2, 2));
    }

    /**
     * [VanillaCopy] of {//@link net.minecraft.world.IWorldReader#doRayTrace(RayTraceContext, BiFunction, Function)}
     * but without the extra processing and endpoint bumping
     */
    // Raw coordinates preserve modern signed-zero/NaN equality before the legacy Vec3 constructor.
    public static LinkedHashSet<ChunkCoordinates> getBlocksAlongRay(Vector3 origin, Vector3 end, int maxBlocks) {
        LinkedHashSet<ChunkCoordinates> positions = new LinkedHashSet<>();
        if (maxBlocks == 0) {
            return positions;
        }
        if (Double.compare(origin.x, end.x) == 0 && Double.compare(origin.y, end.y) == 0
            && Double.compare(origin.z, end.z) == 0) {
            positions.add(new ChunkCoordinates((int) origin.x, (int) origin.y, (int) origin.z));
        } else {
            double endX = end.x;
            double endY = end.y;
            double endZ = end.z;
            double originX = origin.x;
            double originY = origin.y;
            double originZ = origin.z;
            int blockX = net.minecraft.util.MathHelper.floor_double(originX);
            int blockY = net.minecraft.util.MathHelper.floor_double(originY);
            int blockZ = net.minecraft.util.MathHelper.floor_double(originZ);
            positions.add(new ChunkCoordinates(blockX, blockY, blockZ));
            double lengthX = endX - originX;
            double lengthY = endY - originY;
            double lengthZ = endZ - originZ;
            int signumX = sign(lengthX);
            int signumY = sign(lengthY);
            int signumZ = sign(lengthZ);
            double stepSizeX = signumX == 0 ? Double.MAX_VALUE : (double) signumX / lengthX;
            double stepSizeY = signumY == 0 ? Double.MAX_VALUE : (double) signumY / lengthY;
            double stepSizeZ = signumZ == 0 ? Double.MAX_VALUE : (double) signumZ / lengthZ;
            double totalStepsX = stepSizeX * (signumX > 0 ? 1.0D - frac(originX) : frac(originX));
            double totalStepsY = stepSizeY * (signumY > 0 ? 1.0D - frac(originY) : frac(originY));
            double totalStepsZ = stepSizeZ * (signumZ > 0 ? 1.0D - frac(originZ) : frac(originZ));

            while ((totalStepsX <= 1.0D || totalStepsY <= 1.0D || totalStepsZ <= 1.0D)
                && positions.size() != maxBlocks) {
                if (totalStepsX < totalStepsY) {
                    if (totalStepsX < totalStepsZ) {
                        blockX += signumX;
                        totalStepsX += stepSizeX;
                    } else {
                        blockZ += signumZ;
                        totalStepsZ += stepSizeZ;
                    }
                } else if (totalStepsY < totalStepsZ) {
                    blockY += signumY;
                    totalStepsY += stepSizeY;
                } else {
                    blockZ += signumZ;
                    totalStepsZ += stepSizeZ;
                }
                positions.add(new ChunkCoordinates(blockX, blockY, blockZ));
            }
        }
        return positions;
    }

}
