package vazkii.psi.common.spell.base;

import java.util.Collections;
import java.util.List;
import java.util.function.Function;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.SpellRuntimeException;

public final class EntitySpellPieces {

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
