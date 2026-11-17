package vazkii.psi.common.spell.base;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.EnumSpellStat;
import vazkii.psi.api.spell.detonator.IDetonationHandler;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.network.PsiNetwork;
import vazkii.psi.common.network.message.MessageParticleTrail;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellCastContext;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.SpellRuntimeException;

/** Remaining self-contained source spell pieces that bridge legacy items and effects. */
public final class AdvancedSpellPieces {

    private static final String POSITION = "psi.spellparam.position";
    private static final String RAY = "psi.spellparam.ray";
    private static final String DISTANCE = "psi.spellparam.distance";
    private static final String TIME = "psi.spellparam.time";
    private static final String RADIUS = "psi.spellparam.radius";

    private AdvancedSpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:trick_detonate", new Detonate());
        registry.register("psi:selector_ruler_vector", new RulerVector());
        registry.register("psi:trick_particle_trail", new ParticleTrail());
    }

    private static final class Detonate implements PieceBehavior {

        private final List<SpellParameter> parameters = Collections
            .singletonList(new SpellParameter(RADIUS, Number.class, false, true));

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
            Number value = (Number) evaluation.parameter(RADIUS);
            if (value == null || value.doubleValue() < 0) throw evaluation.error("psi.spellerror.nonnegativevalue");
            double radius = Math.min(32D, value.doubleValue());
            metadata.addStat(EnumSpellStat.POTENCY, (int) Math.min(radius, 5D));
            metadata.addStat(EnumSpellStat.COST, (int) Math.ceil(radius * 5D));
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Number value = (Number) execution.parameter(RADIUS);
            if (value == null || value.doubleValue() < 0) {
                throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
            }
            SpellCastContext cast = execution.castContext();
            Entity center = value.doubleValue() == 0D ? cast.caster() : cast.focalPoint();
            if (center == null) return null;
            double radius = Math.min(32D, value.doubleValue());
            World world = center.worldObj;
            double limit = radius * radius;
            for (Object candidate : world.loadedEntityList) {
                if (!(candidate instanceof Entity)) continue;
                Entity entity = (Entity) candidate;
                if (radius == 0D && entity != center) continue;
                if (!(entity instanceof IDetonationHandler)) continue;
                IDetonationHandler handler = (IDetonationHandler) entity;
                Vector3 locus = handler.objectLocus();
                if (locus == null) locus = Vector3.fromEntity(entity);
                double dx = locus.x - center.posX, dy = locus.y - center.posY, dz = locus.z - center.posZ;
                if (dx * dx + dy * dy + dz * dz <= limit) handler.detonate();
            }
            return null;
        }
    }

    private static final class RulerVector implements PieceBehavior {

        public Kind kind() {
            return Kind.SELECTOR;
        }

        public Class<?> evaluationType() {
            return Vector3.class;
        }

        public List<SpellParameter> parameters() {
            return Collections.emptyList();
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {}

        public Object execute(PieceDocument piece, Execution execution) {
            SpellCastContext cast = execution.castContext();
            return readRulerVector(cast.caster());
        }
    }

    private static Vector3 readRulerVector(EntityPlayer player) {
        if (player == null) return new Vector3();
        for (int slot = 0; slot < player.inventory.getSizeInventory(); slot++) {
            ItemStack stack = player.inventory.getStackInSlot(slot);
            if (stack == null || stack.stackSize <= 0 || stack.getItem() == null) continue;
            String id = (String) Item.itemRegistry.getNameForObject(stack.getItem());
            String name = stack.getItem().getUnlocalizedName();
            if ((id == null || !id.endsWith("vector_ruler"))
                && (name == null || name.indexOf("vector_ruler") < 0)) continue;
            return rulerVector(stack);
        }
        return new Vector3();
    }

    private static Vector3 rulerVector(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) return new Vector3();
        if (tag.hasKey("src", 10)) {
            NBTTagCompound src = tag.getCompoundTag("src");
            double sx = src.getDouble("x"), sy = src.getDouble("y"), sz = src.getDouble("z");
            if (tag.hasKey("dst", 10)) {
                NBTTagCompound dst = tag.getCompoundTag("dst");
                return new Vector3(dst.getDouble("x") - sx, dst.getDouble("y") - sy, dst.getDouble("z") - sz);
            }
            return new Vector3(sx, sy, sz);
        }
        if (!tag.hasKey("srcX") || !tag.hasKey("srcY") || !tag.hasKey("srcZ")) return new Vector3();
        double sx = tag.getDouble("srcX"), sy = tag.getDouble("srcY"), sz = tag.getDouble("srcZ");
        if (tag.hasKey("dstX") && tag.hasKey("dstY") && tag.hasKey("dstZ")) {
            return new Vector3(tag.getDouble("dstX") - sx, tag.getDouble("dstY") - sy, tag.getDouble("dstZ") - sz);
        }
        return new Vector3(sx, sy, sz);
    }

    private static final class ParticleTrail implements PieceBehavior {

        private final List<SpellParameter> parameters = Collections.unmodifiableList(
            Arrays.asList(
                new SpellParameter(POSITION, Vector3.class, false, false),
                new SpellParameter(RAY, Vector3.class, false, false),
                new SpellParameter(DISTANCE, Number.class, false, true),
                new SpellParameter(TIME, Number.class, true, true)));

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
            Number distance = (Number) evaluation.parameter(DISTANCE);
            if (distance == null || distance.doubleValue() <= 0) throw evaluation.error("psi.spellerror.positivevalue");
            metadata.addStat(EnumSpellStat.POTENCY, Math.max(0, distance.intValue()) * 10);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Vector3 position = (Vector3) execution.parameter(POSITION);
            Vector3 direction = (Vector3) execution.parameter(RAY);
            Number distanceNumber = (Number) execution.parameter(DISTANCE);
            Number timeNumber = (Number) execution.parameter(TIME);
            if (position == null || direction == null || direction.isZero())
                throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
            if (distanceNumber == null || distanceNumber.doubleValue() <= 0)
                throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
            int time = timeNumber == null ? 20 : Math.min(timeNumber.intValue(), 1200);
            if (time <= 0) throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
            SpellCastContext cast = execution.castContext();
            Vector3 endpoint = position.copy()
                .add(direction.copy().normalize().multiply(distanceNumber.doubleValue()));
            if (!cast.isPositionInRadius(endpoint)) throw new SpellRuntimeException(SpellRuntimeException.OUTSIDE_RADIUS);
            ItemStack cad = cast.caster() == null ? null : PsiAPI.getPlayerCAD(cast.caster());
            if (cast.focalPoint() != null && !cast.focalPoint().worldObj.isRemote) {
                PsiNetwork.channel()
                    .sendToDimension(
                        new MessageParticleTrail(
                            position,
                            direction,
                            distanceNumber.doubleValue(),
                            time / 6,
                            cad),
                        cast.focalPoint().dimension);
            }
            return null;
        }
    }
}
