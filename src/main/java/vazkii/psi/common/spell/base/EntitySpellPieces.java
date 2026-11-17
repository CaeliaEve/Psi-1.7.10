package vazkii.psi.common.spell.base;

import java.util.Collections;
import java.util.List;
import java.util.function.Function;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.item.EntityFireworkRocket;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.util.MathHelper;
import net.minecraftforge.common.util.ForgeDirection;

import vazkii.psi.Psi;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.SpellRuntimeException;

public final class EntitySpellPieces {

    private static final ForgeDirection[] VIEW_AXES = { ForgeDirection.DOWN, ForgeDirection.UP, ForgeDirection.NORTH,
        ForgeDirection.SOUTH, ForgeDirection.WEST, ForgeDirection.EAST };

    private static final String TARGET = "psi.spellparam.target";
    private static final List<SpellParameter> PARAMETERS = Collections
        .singletonList(new SpellParameter(TARGET, Entity.class, false, false));

    private EntitySpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:operator_entity_position", new Operator(Vector3.class, target -> {
            Vector3 result = Vector3.fromEntity(target);
            if (target instanceof EntityPlayer) result.add(0D, target.getEyeHeight(), 0D);
            return result;
        }));
        registry.register("psi:operator_entity_height", new Operator(Double.class, target -> target.height));
        registry.register("psi:operator_entity_health", new Operator(Double.class, target -> {
            if (!(target instanceof EntityLivingBase))
                throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
            EntityLivingBase living = (EntityLivingBase) target;
            return living.getHealth() / living.getMaxHealth();
        }));
        registry.register("psi:operator_entity_motion", new Operator(Vector3.class, target -> {
            if (target instanceof EntityPlayer) {
                Vector3 previous = PsiPlayerProperties.get((EntityPlayer) target)
                    .penultimateMotionPosition();
                if (previous != null) {
                    Vector3 motion = Vector3.fromEntity(target)
                        .sub(previous)
                        .multiply(1.0 / 0.3);
                    if (motion.mag() < 10) return motion;
                }
            }
            return new Vector3(target.motionX, target.motionY, target.motionZ).multiply(1.0 / 0.3);
        }));
        registry.register("psi:operator_entity_look", new Operator(Vector3.class, target -> {
            // 1.7.10 has no common Projectile base; these are the corresponding vanilla families.
            if (target instanceof EntityArrow || target instanceof EntityThrowable
                || target instanceof EntityFireball
                || target instanceof EntityFishHook
                || target instanceof EntityFireworkRocket
                || target instanceof EntityFallingBlock)
                return new Vector3(target.motionX, target.motionY, target.motionZ);
            return viewVector(target);
        }));
        registry.register("psi:operator_entity_axial_look", new Operator(Vector3.class, target -> {
            Vector3 look = viewVector(target);
            float x = (float) look.x;
            float y = (float) look.y;
            float z = (float) look.z;
            ForgeDirection facing = ForgeDirection.NORTH;
            float best = Float.MIN_VALUE;
            // Source order and strict comparison preserve ties and the zero-vector fallback.
            for (ForgeDirection axis : VIEW_AXES) {
                float dot = x * axis.offsetX + y * axis.offsetY + z * axis.offsetZ;
                if (dot > best) {
                    best = dot;
                    facing = axis;
                }
            }
            return new Vector3(facing.offsetX, facing.offsetY, facing.offsetZ);
        }));
        registry.register("psi:selector_attack_target", new AttackTarget());
    }

    private static Vector3 viewVector(Entity target) {
        // Match modern getViewVector(1F): float table trig before widening the components.
        float pitch = target.rotationPitch * (float) (Math.PI / 180.0);
        float yaw = -Psi.proxy.entityViewYaw(target) * (float) (Math.PI / 180.0);
        float cosYaw = MathHelper.cos(yaw);
        float sinYaw = MathHelper.sin(yaw);
        float cosPitch = MathHelper.cos(pitch);
        float sinPitch = MathHelper.sin(pitch);
        return new Vector3(sinYaw * cosPitch, -sinPitch, cosYaw * cosPitch);
    }

    private static final class AttackTarget implements PieceBehavior {

        public Kind kind() {
            return Kind.SELECTOR;
        }

        public Class<?> evaluationType() {
            return EntityLivingBase.class;
        }

        public List<SpellParameter> parameters() {
            return Collections.emptyList();
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            EntityLivingBase target = execution.castContext()
                .slotContext().attackedEntity;
            if (target == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
            return target;
        }
    }

    private static final class Operator implements PieceBehavior {

        private final Class<?> type;
        private final Function<Entity, Object> operation;

        private Operator(Class<?> type, Function<Entity, Object> operation) {
            this.type = type;
            this.operation = operation;
        }

        public Kind kind() {
            return Kind.OPERATOR;
        }

        public Class<?> evaluationType() {
            return type;
        }

        public List<SpellParameter> parameters() {
            return PARAMETERS;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Entity target = (Entity) execution.parameter(TARGET);
            if (target == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
            return operation.apply(target);
        }
    }
}
