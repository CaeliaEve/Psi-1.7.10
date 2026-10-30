/*
 * This class is distributed as part of the Psi Mod.
 * Get the Source Code in GitHub:
 * https://github.com/Vazkii/Psi
 * Psi is Open Source and distributed under the
 * Psi License: https://psi.vazkii.net/license.php
 */
package vazkii.psi.api.internal;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

import net.minecraft.entity.Entity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraftforge.common.util.ForgeDirection;

/**
 * Mutable source-compatible vector math. Legacy adapters use {@link ChunkCoordinates} for both modern
 * Vec3i and BlockPos, {@link ForgeDirection} for Direction, and the 1.7 Vec3 coordinate fields/factory.
 * Modern Codec and StreamCodec serialization APIs are not available on this platform.
 *
 * <p>
 * Source compatibility preserves equality and hashing that do not satisfy the Java value-object
 * contract: signed zeros compare equal but can produce different hashes, and a vector containing NaN
 * does not even compare equal to itself. Do not use vectors as hash-map keys or hash-set elements.
 *
 * <p>
 * Instances, including {@link #zero}, are mutable and must not be treated as immutable constants.
 * Consumers must copy component values when they need an independent snapshot and must not depend on
 * signed-zero or NaN equality/hash semantics for lookup or deduplication.
 */
public class Vector3 {

    public static final Vector3 zero = new Vector3();
    public double x;
    public double y;
    public double z;

    public Vector3() {}

    public Vector3(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public Vector3(Vector3 vector) {
        x = vector.x;
        y = vector.y;
        z = vector.z;
    }

    public Vector3(Vec3 vector) {
        x = vector.xCoord;
        y = vector.yCoord;
        z = vector.zCoord;
    }

    public static Vector3 fromEntity(Entity entity) {
        return new Vector3(entity.posX, entity.posY, entity.posZ);
    }

    public static Vector3 fromBlockPos(ChunkCoordinates position) {
        return new Vector3(position.posX, position.posY, position.posZ);
    }

    public static Vector3 fromVec3d(Vec3 vector) {
        return new Vector3(vector.xCoord, vector.yCoord, vector.zCoord);
    }

    public static Vector3 fromDirection(ForgeDirection direction) {
        return new Vector3(direction.offsetX, direction.offsetY, direction.offsetZ);
    }

    public Vector3 copy() {
        return new Vector3(this);
    }

    public Vector3 set(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
        return this;
    }

    public Vector3 set(Vector3 vector) {
        x = vector.x;
        y = vector.y;
        z = vector.z;
        return this;
    }

    public double dotProduct(Vector3 vector) {
        double dot = vector.x * x + vector.y * y + vector.z * z;
        if (dot > 1 && dot < 1.00001) {
            dot = 1;
        } else if (dot < -1 && dot > -1.00001) {
            dot = -1;
        }
        return dot;
    }

    public Vector3 crossProduct(Vector3 vector) {
        double crossX = y * vector.z - z * vector.y;
        double crossY = z * vector.x - x * vector.z;
        double crossZ = x * vector.y - y * vector.x;
        x = crossX;
        y = crossY;
        z = crossZ;
        return this;
    }

    public Vector3 add(double x, double y, double z) {
        this.x += x;
        this.y += y;
        this.z += z;
        return this;
    }

    public Vector3 add(Vector3 vector) {
        x += vector.x;
        y += vector.y;
        z += vector.z;
        return this;
    }

    public Vector3 sub(Vector3 vector) {
        return subtract(vector);
    }

    public Vector3 subtract(Vector3 vector) {
        x -= vector.x;
        y -= vector.y;
        z -= vector.z;
        return this;
    }

    public Vector3 multiply(double scalar) {
        x *= scalar;
        y *= scalar;
        z *= scalar;
        return this;
    }

    public double mag() {
        return Math.sqrt(x * x + y * y + z * z);
    }

    public double magSquared() {
        return x * x + y * y + z * z;
    }

    public Vector3 normalize() {
        double length = mag();
        if (length != 0) {
            multiply(1 / length);
        }
        return this;
    }

    @Override
    public String toString() {
        MathContext context = new MathContext(5, RoundingMode.HALF_UP);
        return "Vector[" + new BigDecimal(x, context)
            + ", "
            + new BigDecimal(y, context)
            + ", "
            + new BigDecimal(z, context)
            + "]";
    }

    public Vec3 toVec3D() {
        return Vec3.createVectorHelper(x, y, z);
    }

    public ChunkCoordinates toVec3i() {
        return new ChunkCoordinates(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z));
    }

    public ChunkCoordinates toBlockPos() {
        return new ChunkCoordinates(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z));
    }

    public boolean isZero() {
        return x == 0 && y == 0 && z == 0;
    }

    public boolean isAxial() {
        return x == 0 ? y == 0 || z == 0 : y == 0 && z == 0;
    }

    public Vector3 negate() {
        x = -x;
        y = -y;
        z = -z;
        return this;
    }

    public Vector3 project(Vector3 vector) {
        double lengthSquared = vector.magSquared();
        if (lengthSquared == 0) {
            set(0, 0, 0);
            return this;
        }
        double scale = dotProduct(vector) / lengthSquared;
        set(vector).multiply(scale);
        return this;
    }

    public Vector3 rotate(double angle, Vector3 axis) {
        Quat.aroundAxis(
            axis.copy()
                .normalize(),
            angle)
            .rotate(this);
        return this;
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof Vector3)) {
            return false;
        }
        Vector3 vector = (Vector3) other;
        return x == vector.x && y == vector.y && z == vector.z;
    }

    @Override
    public int hashCode() {
        return 31 * (31 * (31 + Double.hashCode(x)) + Double.hashCode(y)) + Double.hashCode(z);
    }
}
