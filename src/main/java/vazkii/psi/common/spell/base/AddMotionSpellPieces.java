package vazkii.psi.common.spell.base;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.Entity;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.IClientPredictable;
import vazkii.psi.api.spell.wrapper.EntityListWrapper;
import vazkii.psi.common.core.handler.AdditiveMotionHandler;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.*;

/** Source single/group motion with shared fall-distance and prediction eligibility rules. */
public final class AddMotionSpellPieces {

    private static final String TARGET = "psi.spellparam.target";
    private static final String DIRECTION = "psi.spellparam.direction";
    private static final String SPEED = "psi.spellparam.speed";

    private AddMotionSpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:trick_add_motion", new Motion(false));
        registry.register("psi:trick_mass_add_motion", new Motion(true));
    }

    public static void addMotion(SpellCastContext context, Entity target, Vector3 direction, double speed) {
        addMotion(context, target, direction, speed, false);
    }

    private static void addMotion(SpellCastContext context, Entity target, Vector3 direction, double speed,
        boolean predicted) {
        context.verifyEntity(target);
        if (!context.isInRadius(target)) throw new SpellRuntimeException(SpellRuntimeException.OUTSIDE_RADIUS);
        Vector3 motion = direction.copy()
            .normalize()
            .multiply(0.3 * speed);
        if (Math.abs(motion.y) > 0.0001) {
            if (target.motionY + motion.y >= 0) {
                target.fallDistance = 0;
            } else if (motion.y > 0) {
                double m = 25d / 98d;
                double yvel = (target.motionY + motion.y) * m + 1;
                if (yvel > 0) {
                    float fall = (float) (-(49 / m) + (((49 * yvel) - (Math.log(yvel) / Math.log(4 * m))) / m));
                    target.fallDistance = Math.min(target.fallDistance, Math.max(0, fall));
                }
            }
        }
        boolean eligible = predicted && target == context.caster() && context.focalPoint() == context.caster();
        AdditiveMotionHandler.addMotion(target, motion.x, motion.y, motion.z, eligible);
    }

    private static final class Motion implements PieceBehavior, IClientPredictable {

        private final boolean mass;
        private final List<SpellParameter> parameters;

        Motion(boolean mass) {
            this.mass = mass;
            parameters = Collections.unmodifiableList(
                Arrays.asList(
                    new SpellParameter(TARGET, mass ? EntityListWrapper.class : Entity.class, false, false),
                    new SpellParameter(DIRECTION, Vector3.class, false, false),
                    new SpellParameter(SPEED, Number.class, false, true)));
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
            Double speed = (Double) evaluation.parameter(SPEED);
            if (speed == null) speed = 1D;
            double absolute = Math.abs(speed);
            int discount = 0;
            if (!mass && !metadata.getFlag("psi.addmotion")) {
                metadata.setFlag("psi.addmotion", true);
                discount = 3;
            }
            metadata.addPotency((int) (absolute * (mass ? 90 : 50)));
            metadata.addCost((int) Math.max(1, absolute * (mass ? 105 : 90) - discount));
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Object target = execution.parameter(TARGET);
            Vector3 direction = (Vector3) execution.parameter(DIRECTION);
            double speed = ((Number) execution.parameter(SPEED)).doubleValue();
            if (mass) {
                for (Entity entity : (EntityListWrapper) target)
                    addMotion(execution.castContext(), entity, direction, speed, true);
            } else {
                addMotion(execution.castContext(), (Entity) target, direction, speed, true);
            }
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
            Vector3 direction = (Vector3) execution.parameter(DIRECTION);
            double speed = ((Number) execution.parameter(SPEED)).doubleValue();
            addMotion(execution.castContext(), caster, direction, speed, true);
        }
    }
}
