package vazkii.psi.common.spell.base;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.entity.EntitySpellCircle;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellCastContext;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.SpellRuntimeException;

/** Miscellaneous trick pieces that operate on CAD sockets or spell circles. */
public final class MiscTrickSpellPieces {

    private static final String NUMBER = "psi.spellparam.number";
    private static final String POSITION = "psi.spellparam.position";
    private static final String DIRECTION = "psi.spellparam.direction";
    private static final String TIME = "psi.spellparam.time";
    private static final String RADIUS = "psi.spellparam.radius";

    private MiscTrickSpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:trick_spin_chamber", new SpinChamber());
        registry.register("psi:trick_russian_roulette", new RussianRoulette());
        registry.register("psi:trick_conjure_circle", new ConjureCircle());
    }

    private static ItemStack socketable(SpellCastContext cast) {
        EntityPlayer player = cast.caster();
        return player == null ? null : PsiAPI.getPlayerCAD(player);
    }

    private static final class SpinChamber implements PieceBehavior {

        private final List<SpellParameter> parameters = Collections
            .singletonList(new SpellParameter(NUMBER, Number.class, false, false));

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
            metadata.addStat(vazkii.psi.api.spell.EnumSpellStat.POTENCY, 2);
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata, Evaluation evaluation) {
            addToMetadata(piece, metadata);
            if (evaluation.parameter(NUMBER) == null) throw evaluation.error("psi.spellerror.nullparam");
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Number value = (Number) execution.parameter(NUMBER);
            if (value == null) return null;
            if (value.doubleValue() == 0D) return null;
            ItemStack stack = socketable(execution.castContext());
            if (!ISocketable.isSocketable(stack)) return null;
            ISocketable magazine = ISocketable.socketable(stack);
            int current = magazine.getSelectedSlot();
            int last = magazine.getLastSlot();
            if (last < 0) return null;
            int target;
            if (value.doubleValue() > 0D) {
                target = magazine.isSocketSlotAvailable(current + 1) ? current + 1 : 0;
            } else {
                target = magazine.isSocketSlotAvailable(current - 1) ? current - 1 : last;
            }
            if (magazine.isSocketSlotAvailable(target)) magazine.setSelectedSlot(target);
            return null;
        }
    }

    private static final class RussianRoulette implements PieceBehavior {

        public Kind kind() {
            return Kind.TRICK;
        }

        public Class<?> evaluationType() {
            return Void.class;
        }

        public List<SpellParameter> parameters() {
            return Collections.emptyList();
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
            metadata.addProjection(1);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            ItemStack stack = socketable(execution.castContext());
            if (!ISocketable.isSocketable(stack)) return null;
            ISocketable magazine = ISocketable.socketable(stack);
            int last = magazine.getLastSlot();
            if (last >= 0) magazine.setSelectedSlot((int) (Math.random() * (last + 1)));
            return null;
        }
    }

    private static final class ConjureCircle implements PieceBehavior {

        private final List<SpellParameter> parameters = Collections.unmodifiableList(
            Arrays.asList(
                new SpellParameter(POSITION, Vector3.class, false, false),
                new SpellParameter(DIRECTION, Vector3.class, true, false),
                new SpellParameter(TIME, Number.class, true, true),
                new SpellParameter(RADIUS, Number.class, true, true)));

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
            Number scale = (Number) evaluation.parameter(RADIUS);
            Number time = (Number) evaluation.parameter(TIME);
            double scl = scale == null ? 1D : scale.doubleValue();
            double tim = time == null ? 100D : time.doubleValue();
            if (scl <= 0D || scl > 4D || tim <= 0D)
                throw evaluation.error("psi.spellerror.nonpositivevalue");
            metadata.addStat(vazkii.psi.api.spell.EnumSpellStat.POTENCY, (int) (scl * tim / 100D));
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Vector3 position = (Vector3) execution.parameter(POSITION);
            if (position == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
            SpellCastContext cast = execution.castContext();
            if (cast.focalPoint() == null || !cast.isPositionInRadius(position))
                throw new SpellRuntimeException(SpellRuntimeException.OUTSIDE_RADIUS);

            Vector3 direction = (Vector3) execution.parameter(DIRECTION);
            if (direction == null || direction.isZero()) direction = new Vector3(0, 1, 0);
            else direction = direction.copy().normalize();
            Number timeValue = (Number) execution.parameter(TIME);
            Number scaleValue = (Number) execution.parameter(RADIUS);
            int lifetime = timeValue == null ? 100 : Math.max(1, timeValue.intValue());
            float scale = (float) (scaleValue == null ? 1D : scaleValue.doubleValue());

            EntityPlayer player = cast.caster();
            ItemStack cad = PsiAPI.getPlayerCAD(player);
            ItemStack colorizer = null;
            if (cad != null && cad.getItem() instanceof ICAD)
                colorizer = ((ICAD) cad.getItem()).getComponentInSlot(cad, EnumCADComponent.DYE);

            World world = cast.focalPoint().worldObj;
            EntitySpellCircle circle = new EntitySpellCircle(world)
                .setInfo(player, colorizer, null);
            circle.setPosition(position.x, position.y, position.z);
            circle.setLifetime(lifetime);
            circle.setDirection(direction);
            circle.setLookAngle(direction);
            circle.setScale(scale);
            if (!world.isRemote) world.spawnEntityInWorld(circle);
            return null;
        }
    }
}
