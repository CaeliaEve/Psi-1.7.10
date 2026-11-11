package vazkii.psi.common.spell.base;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.MathHelper;

import vazkii.psi.Psi;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.IClientPredictable;
import vazkii.psi.api.spell.wrapper.EntityListWrapper;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.network.PsiNetwork;
import vazkii.psi.common.network.message.MessageBlink;
import vazkii.psi.common.spell.*;

/** Immediate relative teleportation with Source's separate vertical and prediction rules. */
public final class BlinkSpellPieces {

    private static final String TARGET = "psi.spellparam.target";
    private static final String DISTANCE = "psi.spellparam.distance";

    private BlinkSpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:trick_blink", new Blink(false));
        registry.register("psi:trick_mass_blink", new Blink(true));
    }

    public static void blink(SpellCastContext context, Entity target, double distance) {
        context.verifyEntity(target);
        if (!context.isInRadius(target)) throw new SpellRuntimeException(SpellRuntimeException.OUTSIDE_RADIUS);
        // getLookAngle uses body yaw, unlike the head-aware Entity Look operator.
        float pitch = target.rotationPitch * (float) (Math.PI / 180.0);
        float yaw = -target.rotationYaw * (float) (Math.PI / 180.0);
        float cosYaw = MathHelper.cos(yaw), sinYaw = MathHelper.sin(yaw);
        float cosPitch = MathHelper.cos(pitch), sinPitch = MathHelper.sin(pitch);
        Vector3 look = new Vector3(sinYaw * cosPitch, -sinPitch, cosYaw * cosPitch);
        double x = look.x * distance;
        double y = target.equals(context.caster()) ? look.y * distance : Math.max(0, look.y * distance);
        double z = look.z * distance;
        target.setPosition(target.posX + x, target.posY + y, target.posZ + z);
        boolean eligible = target == context.caster() && context.focalPoint() == context.caster();
        if (target.worldObj.isRemote && eligible) {
            Psi.proxy.recordPredictedBlink(x, y, z);
        } else if (target instanceof EntityPlayerMP) {
            PsiNetwork.channel()
                .sendTo(new MessageBlink(x, y, z, eligible), (EntityPlayerMP) target);
        }
    }

    private static final class Blink implements PieceBehavior, IClientPredictable {

        private final boolean mass;
        private final List<SpellParameter> parameters;

        Blink(boolean mass) {
            this.mass = mass;
            parameters = Collections.unmodifiableList(
                Arrays.asList(
                    new SpellParameter(TARGET, mass ? EntityListWrapper.class : Entity.class, false, false),
                    new SpellParameter(DISTANCE, Number.class, false, true)));
        }

        public Kind kind() {
            return Kind.TRICK;
        }

        public Class<?> evaluationType() {
            return Void.class;
        }

        public List<SpellParameter> parameters() {
            return parameters;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
            metadata.addProjection(1);
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata, Evaluation evaluation) {
            addToMetadata(piece, metadata);
            Double distance = (Double) evaluation.parameter(DISTANCE);
            if (distance == null) distance = 1D;
            double absolute = Math.abs(distance);
            metadata.addPotency((int) (absolute * (mass ? 80 : 30)));
            metadata.addCost((int) (absolute * (mass ? 100 : 40)));
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Object target = execution.parameter(TARGET);
            double distance = ((Number) execution.parameter(DISTANCE)).doubleValue();
            if (mass) {
                for (Entity entity : (EntityListWrapper) target) blink(execution.castContext(), entity, distance);
            } else blink(execution.castContext(), (Entity) target, distance);
            return null;
        }

        public Object executePrediction(PieceDocument piece, Execution execution) {
            Object target = execution.parameter(TARGET);
            Entity caster = execution.castContext()
                .caster();
            if (mass) {
                for (Entity entity : (EntityListWrapper) target) {
                    if (entity == caster) {
                        predict(execution, caster);
                        break;
                    }
                }
            } else if (target == caster) predict(execution, caster);
            return null;
        }

        private void predict(Execution execution, Entity caster) {
            double distance = ((Number) execution.parameter(DISTANCE)).doubleValue();
            blink(execution.castContext(), caster, distance);
        }
    }
}
