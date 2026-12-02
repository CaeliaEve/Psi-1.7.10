package vazkii.psi.common.spell.base;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.ISpellImmune;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.SpellRuntimeException;

/** Block and entity raycasts adapted to the 1.7.10 world and hit-result APIs. */
public final class RaycastSpellPieces {

    private static final String POSITION = "psi.spellparam.position";
    private static final String RAY = "psi.spellparam.ray";
    private static final String MAX = "psi.spellparam.max";
    private static final String TARGET = "psi.spellparam.target";
    private static final double MAX_DISTANCE = 32D;

    private RaycastSpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:operator_vector_raycast", new VectorRaycast(false));
        registry.register("psi:operator_vector_raycast_axis", new VectorRaycast(true));
        registry.register("psi:operator_entity_raycast", new EntityRaycast());
        registry.register("psi:operator_focused_entity", new FocusedEntity());
    }

    private abstract static class RaycastPiece implements PieceBehavior {

        final List<SpellParameter> vectorParameters = Collections.unmodifiableList(
            Arrays.asList(
                new SpellParameter(POSITION, Vector3.class, false, false),
                new SpellParameter(RAY, Vector3.class, false, false),
                new SpellParameter(MAX, Number.class, true, false)));

        public Kind kind() {
            return Kind.OPERATOR;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
        }

        static double max(PieceBehavior.Execution execution) {
            Number value = (Number) execution.parameter(MAX);
            if (value == null) return MAX_DISTANCE;
            return Math.min(MAX_DISTANCE, Math.max(-MAX_DISTANCE, value.doubleValue()));
        }

        static Vector3 requiredVector(PieceBehavior.Execution execution, String name) {
            Vector3 value = (Vector3) execution.parameter(name);
            if (value == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
            return value;
        }

        static World world(PieceBehavior.Execution execution) {
            Entity focal = execution.castContext().focalPoint();
            if (focal == null || focal.worldObj == null)
                throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
            return focal.worldObj;
        }
    }

    private static final class VectorRaycast extends RaycastPiece {

        private final boolean axis;

        VectorRaycast(boolean axis) {
            this.axis = axis;
        }

        public Class<?> evaluationType() {
            return Vector3.class;
        }

        public List<SpellParameter> parameters() {
            return vectorParameters;
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Vector3 origin = requiredVector(execution, POSITION);
            Vector3 ray = requiredVector(execution, RAY);
            double distance = max(execution);
            Vector3 end = origin.copy().add(ray.copy().normalize().multiply(distance));
            MovingObjectPosition hit = world(execution).rayTraceBlocks(
                origin.toVec3D(), end.toVec3D(), false);
            if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK)
                throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
            if (axis) {
                if (hit.sideHit < 0 || hit.sideHit >= 6)
                    throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
                net.minecraftforge.common.util.ForgeDirection side =
                    net.minecraftforge.common.util.ForgeDirection.getOrientation(hit.sideHit);
                return new Vector3(side.offsetX, side.offsetY, side.offsetZ);
            }
            return new Vector3(hit.blockX, hit.blockY, hit.blockZ);
        }
    }

    private static final class EntityRaycast extends RaycastPiece {

        public Class<?> evaluationType() {
            return Entity.class;
        }

        public List<SpellParameter> parameters() {
            return vectorParameters;
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Vector3 origin = requiredVector(execution, POSITION);
            Vector3 ray = requiredVector(execution, RAY);
            double distance = max(execution);
            if (distance < 0D) throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
            World world = world(execution);
            Vec3 start = origin.toVec3D();
            double rayLength = ray.mag();
            double scale = rayLength > 1D ? distance / rayLength : distance;
            Vec3 end = start.addVector(ray.x * scale, ray.y * scale, ray.z * scale);
            AxisAlignedBB area = AxisAlignedBB.getBoundingBox(
                Math.min(start.xCoord, end.xCoord),
                Math.min(start.yCoord, end.yCoord),
                Math.min(start.zCoord, end.zCoord),
                Math.max(start.xCoord, end.xCoord),
                Math.max(start.yCoord, end.yCoord),
                Math.max(start.zCoord, end.zCoord)).expand(1D, 1D, 1D);
            Entity best = null;
            double bestDistance = Double.POSITIVE_INFINITY;
            for (Object value : world.getEntitiesWithinAABBExcludingEntity(null, area)) {
                Entity entity = (Entity) value;
                if (!pickable(entity)) continue;
                AxisAlignedBB box = entity.boundingBox;
                if (box == null) continue;
                MovingObjectPosition intercept = box.isVecInside(start)
                    ? null
                    : box.calculateIntercept(start, end);
                double hitDistance = intercept == null
                    ? (box.isVecInside(start) ? 0D : Double.POSITIVE_INFINITY)
                    : distanceSquared(start, intercept.hitVec);
                if (hitDistance < bestDistance) {
                    bestDistance = hitDistance;
                    best = entity;
                }
            }
            if (best == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
            return best;
        }
    }

    private static final class FocusedEntity extends RaycastPiece {

        private final List<SpellParameter> parameters = Collections
            .singletonList(new SpellParameter(TARGET, Entity.class, false, false));

        public Class<?> evaluationType() {
            return Entity.class;
        }

        public List<SpellParameter> parameters() {
            return parameters;
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Entity target = (Entity) execution.parameter(TARGET);
            if (target == null || target.worldObj == null)
                throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
            Vector3 origin = Vector3.fromEntity(target);
            if (target instanceof net.minecraft.entity.player.EntityPlayer)
                origin.add(0D, target.getEyeHeight(), 0D);
            Vector3 look = lookVector(target);
            double distance = MAX_DISTANCE;
            Vec3 start = origin.toVec3D();
            Vec3 end = start.addVector(look.x * distance, look.y * distance, look.z * distance);
            // The legacy block raycast mutates its start vector as it steps through blocks.
            MovingObjectPosition block = target.worldObj.rayTraceBlocks(
                Vec3.createVectorHelper(start.xCoord, start.yCoord, start.zCoord),
                Vec3.createVectorHelper(end.xCoord, end.yCoord, end.zCoord),
                false);
            double blockDistance = block == null || block.hitVec == null
                ? distance * distance
                : distanceSquared(start, block.hitVec);
            AxisAlignedBB area = AxisAlignedBB.getBoundingBox(
                Math.min(start.xCoord, end.xCoord),
                Math.min(start.yCoord, end.yCoord),
                Math.min(start.zCoord, end.zCoord),
                Math.max(start.xCoord, end.xCoord),
                Math.max(start.yCoord, end.yCoord),
                Math.max(start.zCoord, end.zCoord)).expand(1D, 1D, 1D);
            Entity best = null;
            double bestDistance = blockDistance;
            for (Object value : target.worldObj.getEntitiesWithinAABBExcludingEntity(target, area)) {
                Entity entity = (Entity) value;
                if (!pickable(entity)) continue;
                AxisAlignedBB box = entity.boundingBox;
                if (box == null) continue;
                MovingObjectPosition intercept = box.isVecInside(start)
                    ? null
                    : box.calculateIntercept(start, end);
                double hitDistance = intercept == null
                    ? (box.isVecInside(start) ? 0D : Double.POSITIVE_INFINITY)
                    : distanceSquared(start, intercept.hitVec);
                if (hitDistance <= bestDistance) {
                    bestDistance = hitDistance;
                    best = entity;
                }
            }
            if (best == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
            return best;
        }
    }

    private static boolean pickable(Entity entity) {
        return entity != null && !entity.isDead && entity.isEntityAlive() && entity.canBeCollidedWith()
            && !ISpellImmune.isImmune(entity);
    }

    private static Vector3 lookVector(Entity entity) {
        float pitch = entity.rotationPitch * (float) (Math.PI / 180D);
        float yaw = -entity.rotationYaw * (float) (Math.PI / 180D);
        float cosYaw = net.minecraft.util.MathHelper.cos(yaw);
        float sinYaw = net.minecraft.util.MathHelper.sin(yaw);
        float cosPitch = net.minecraft.util.MathHelper.cos(pitch);
        float sinPitch = net.minecraft.util.MathHelper.sin(pitch);
        return new Vector3(sinYaw * cosPitch, -sinPitch, cosYaw * cosPitch);
    }

    private static double distanceSquared(Vec3 first, Vec3 second) {
        double dx = first.xCoord - second.xCoord;
        double dy = first.yCoord - second.yCoord;
        double dz = first.zCoord - second.zCoord;
        return dx * dx + dy * dy + dz * dz;
    }
}







