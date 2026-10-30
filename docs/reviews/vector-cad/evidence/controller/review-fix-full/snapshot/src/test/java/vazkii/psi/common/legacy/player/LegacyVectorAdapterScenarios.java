package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import vazkii.psi.api.internal.Vector3;

public final class LegacyVectorAdapterScenarios {

    // Detects truncation toward zero, native/vector aliasing, swapped native fields, or wrong direction offsets.
    public static void run(File directory) {
        World world = LegacyPlayerFixture.world(directory);
        EntityPlayer player = LegacyPlayerFixture.player(world, "vector");
        player.setPosition(12.25, -8.5, 9.75);
        Vector3 captured = Vector3.fromEntity(player);
        assertVector(12.25, -8.5, 9.75, captured);
        player.setPosition(-1, 2, -3);
        assertVector(12.25, -8.5, 9.75, captured);
        captured.add(1, 2, 3);
        assertEquals(-1D, player.posX);
        assertEquals(2D, player.posY);
        assertEquals(-3D, player.posZ);

        Vector3 position = new Vector3(-0.25, 2.75, -3.01);
        ChunkCoordinates block = position.toBlockPos();
        assertNotNull(block);
        assertEquals(-1, block.posX);
        assertEquals(2, block.posY);
        assertEquals(-4, block.posZ);
        ChunkCoordinates integers = position.toVec3i();
        assertNotNull(integers);
        assertNotSame(block, integers);
        assertEquals(-1, integers.posX);
        assertEquals(2, integers.posY);
        assertEquals(-4, integers.posZ);
        Vector3 restored = Vector3.fromBlockPos(block);
        assertVector(0, 4, -1, restored.add(1, 2, 3));
        block.posX = 99;
        integers.posY = 99;
        position.set(7, 8, 9);
        assertVector(0, 4, -1, restored);
        assertEquals(2, block.posY);
        assertEquals(-1, integers.posX);

        Vec3 nativeVector = Vec3.createVectorHelper(-0.25, 2.75, -3.01);
        Vector3 constructed = new Vector3(nativeVector);
        Vector3 factory = Vector3.fromVec3d(nativeVector);
        nativeVector.xCoord = 40;
        assertVector(0.75, 4.75, -0.01, constructed.add(1, 2, 3), 1e-12);
        assertVector(-0.25, 2.75, -3.01, factory);
        Vec3 converted = factory.toVec3D();
        assertNotNull(converted);
        assertNotSame(nativeVector, converted);
        factory.set(10, 11, 12);
        assertEquals(-0.25D, converted.xCoord);
        assertEquals(2.75D, converted.yCoord);
        assertEquals(-3.01D, converted.zCoord);
        converted.yCoord = 41;
        assertVector(10, 11, 12, factory);

        assertVector(3, 1, 4, new Vector3(3, 2, 4).add(Vector3.fromDirection(ForgeDirection.DOWN)));
        assertVector(3, 3, 4, new Vector3(3, 2, 4).add(Vector3.fromDirection(ForgeDirection.UP)));
        assertVector(3, 2, 3, new Vector3(3, 2, 4).add(Vector3.fromDirection(ForgeDirection.NORTH)));
        assertVector(3, 2, 5, new Vector3(3, 2, 4).add(Vector3.fromDirection(ForgeDirection.SOUTH)));
        assertVector(2, 2, 4, new Vector3(3, 2, 4).add(Vector3.fromDirection(ForgeDirection.WEST)));
        assertVector(4, 2, 4, new Vector3(3, 2, 4).add(Vector3.fromDirection(ForgeDirection.EAST)));
        assertVector(3, 2, 4, new Vector3(3, 2, 4).add(Vector3.fromDirection(ForgeDirection.UNKNOWN)));
    }

    private static void assertVector(double x, double y, double z, Vector3 vector) {
        assertVector(x, y, z, vector, 0);
    }

    private static void assertVector(double x, double y, double z, Vector3 vector, double tolerance) {
        assertNotNull(vector);
        assertEquals(x, vector.x, tolerance, "x");
        assertEquals(y, vector.y, tolerance, "y");
        assertEquals(z, vector.z, tolerance, "z");
    }
}
