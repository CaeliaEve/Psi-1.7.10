package vazkii.psi.common.spell.base;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.wrapper.EntityListWrapper;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.*;

/** Entity effects using the existing motion path and native legacy item/burning rules. */
public final class EntityTrickSpellPieces {

    private static final String TARGET = "psi.spellparam.target";
    private static final String POSITION = "psi.spellparam.position";
    private static final String SPEED = "psi.spellparam.speed";
    private static final String TIME = "psi.spellparam.time";

    private EntityTrickSpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:trick_mass_exodus", new Exodus());
        registry.register("psi:trick_ignite", new Ignite());
        registry.register("psi:trick_smelt_item", new SmeltItem());
    }

    private abstract static class Trick implements PieceBehavior {

        public Kind kind() {
            return Kind.TRICK;
        }

        public Class<?> evaluationType() {
            return Void.class;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
            metadata.addProjection(1);
        }
    }

    private static final class Exodus extends Trick {

        private final List<SpellParameter> parameters = Collections.unmodifiableList(
            Arrays.asList(
                new SpellParameter(TARGET, EntityListWrapper.class, false, false),
                new SpellParameter(POSITION, Vector3.class, false, false),
                new SpellParameter(SPEED, Number.class, false, true)));

        public List<SpellParameter> parameters() {
            return parameters;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata, Evaluation evaluation) {
            addToMetadata(piece, metadata);
            Double speed = (Double) evaluation.parameter(SPEED);
            if (speed == null) speed = 1D;
            double absolute = Math.abs(speed);
            metadata.addPotency((int) (absolute * 100));
            metadata.addCost((int) Math.max(1, absolute * 100));
        }

        public Object execute(PieceDocument piece, Execution execution) {
            EntityListWrapper targets = (EntityListWrapper) execution.parameter(TARGET);
            Vector3 position = (Vector3) execution.parameter(POSITION);
            double speed = ((Number) execution.parameter(SPEED)).doubleValue();
            for (Entity target : targets) {
                Vector3 direction = position.copy()
                    .subtract(Vector3.fromEntity(target));
                AddMotionSpellPieces.addMotion(execution.castContext(), target, direction, speed);
            }
            return null;
        }
    }

    private static final class SmeltItem extends Trick {

        public List<SpellParameter> parameters() {
            return Collections.singletonList(new SpellParameter(TARGET, Entity.class, false, false));
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            super.addToMetadata(piece, metadata);
            metadata.addPotency(80);
            metadata.addCost(240);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Entity target = (Entity) execution.parameter(TARGET);
            if (!(target instanceof EntityItem) || !target.isEntityAlive())
                throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
            EntityItem item = (EntityItem) target;
            ItemStack stack = item.getEntityItem();
            ItemStack result = NearbySpellPieces.simulateSmelt(item.worldObj, stack);
            if (result != null) {
                stack.stackSize--;
                item.setEntityItemStack(stack);
                if (stack.stackSize == 0) item.setDead();
                EntityItem output = new EntityItem(
                    execution.castContext()
                        .focalPoint().worldObj,
                    item.posX,
                    item.posY,
                    item.posZ,
                    result.copy());
                // Native spawn failure deliberately keeps Source's already-consumed input.
                execution.castContext()
                    .focalPoint().worldObj.spawnEntityInWorld(output);
            }
            return null;
        }
    }

    private static final class Ignite extends Trick {

        private final List<SpellParameter> parameters = Collections.unmodifiableList(
            Arrays.asList(
                new SpellParameter(TARGET, Entity.class, false, false),
                new SpellParameter(TIME, Number.class, false, true)));

        public List<SpellParameter> parameters() {
            return parameters;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata, Evaluation evaluation) {
            addToMetadata(piece, metadata);
            Double time = (Double) evaluation.parameter(TIME);
            if (time == null || time <= 0 || time != time.intValue())
                throw evaluation.error("psi.spellerror.nonpositiveinteger");
            metadata.addPotency(time.intValue() * 40);
            metadata.addCost(time.intValue() * 65);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Entity target = (Entity) execution.parameter(TARGET);
            int time = ((Number) execution.parameter(TIME)).intValue();
            execution.castContext()
                .verifyEntity(target);
            // Route A delegates burn duration, Fire Protection and synchronization to the legacy engine.
            target.setFire(time);
            return null;
        }
    }
}
