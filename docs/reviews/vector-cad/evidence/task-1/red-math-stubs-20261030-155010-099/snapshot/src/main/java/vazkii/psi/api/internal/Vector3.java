package vazkii.psi.api.internal;

import net.minecraft.entity.Entity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.Vec3;
import net.minecraftforge.common.util.ForgeDirection;

public class Vector3 {
    public static final Vector3 zero = new Vector3();
    public double x;
    public double y;
    public double z;

    public Vector3() {}
    public Vector3(double x, double y, double z) {}
    public Vector3(Vector3 vector) {}
    public Vector3(Vec3 vector) {}
    public static Vector3 fromEntity(Entity entity) { return null; }
    public static Vector3 fromBlockPos(ChunkCoordinates position) { return null; }
    public static Vector3 fromVec3d(Vec3 vector) { return null; }
    public static Vector3 fromDirection(ForgeDirection direction) { return null; }
    public Vector3 copy() { return new Vector3(); }
    public Vector3 set(double x, double y, double z) { return this; }
    public Vector3 set(Vector3 vector) { return this; }
    public double dotProduct(Vector3 vector) { return 0; }
    public Vector3 crossProduct(Vector3 vector) { return this; }
    public Vector3 add(double x, double y, double z) { return this; }
    public Vector3 add(Vector3 vector) { return this; }
    public Vector3 sub(Vector3 vector) { return this; }
    public Vector3 subtract(Vector3 vector) { return this; }
    public Vector3 multiply(double scalar) { return this; }
    public double mag() { return 0; }
    public double magSquared() { return 0; }
    public Vector3 normalize() { return this; }
    public Vec3 toVec3D() { return null; }
    public ChunkCoordinates toVec3i() { return null; }
    public ChunkCoordinates toBlockPos() { return null; }
    public boolean isZero() { return false; }
    public boolean isAxial() { return false; }
    public Vector3 negate() { return this; }
    public Vector3 project(Vector3 vector) { return this; }
    public Vector3 rotate(double angle, Vector3 axis) { return this; }
    @Override public String toString() { return null; }
    @Override public boolean equals(Object other) { return false; }
    @Override public int hashCode() { return 0; }
}
