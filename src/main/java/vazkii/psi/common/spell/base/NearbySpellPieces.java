package vazkii.psi.common.spell.base;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityEnderEye;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityMinecartEmpty;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.IProjectile;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.wrapper.EntityListWrapper;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellCastContext;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.SpellRuntimeException;
import vazkii.psi.common.entity.EntitySpellProjectile;

public final class NearbySpellPieces {

    private static final String POSITION = "psi.spellparam.position";
    private static final String RADIUS = "psi.spellparam.radius";
    private static final List<SpellParameter> PARAMETERS = Collections.unmodifiableList(
        Arrays.asList(
            new SpellParameter(POSITION, Vector3.class, true, false),
            new SpellParameter(RADIUS, Number.class, true, true)));

    private NearbySpellPieces() {}

    private static Function<SpellCastContext, Predicate<Entity>> fixed(Predicate<Entity> type) {
        return cast -> type;
    }

    static void register(PieceRegistry registry) {
        registry.register("psi:selector_nearby_items", new Nearby(fixed(entity -> entity instanceof EntityItem)));
        registry.register(
            "psi:selector_nearby_smeltables",
            new Nearby(
                fixed(
                    entity -> entity instanceof EntityItem
                        && simulateSmelt(entity.worldObj, ((EntityItem) entity).getEntityItem()) != null)));
        registry.register("psi:selector_nearby_living", new Nearby(fixed(entity -> entity instanceof EntityLivingBase)));
        registry.register("psi:selector_nearby_players", new Nearby(fixed(entity -> entity instanceof EntityPlayer)));
        registry
            .register(
                "psi:selector_nearby_falling_blocks",
                new Nearby(fixed(entity -> entity instanceof EntityFallingBlock)));
        registry.register(
            "psi:selector_nearby_animals",
            new Nearby(
                fixed(
                    entity -> (entity instanceof EntityAnimal || entity instanceof EntityWaterMob)
                        && !(entity instanceof IMob))));
        registry.register("psi:selector_nearby_enemies", new Nearby(fixed(entity -> entity instanceof IMob)));
        registry.register(
            "psi:selector_nearby_vehicles",
            new Nearby(
                fixed(
                    entity -> entity instanceof EntityMinecartEmpty || entity instanceof EntityBoat
                        || (entity instanceof EntityHorse && ((EntityHorse) entity).isHorseSaddled())
                        || (entity instanceof EntityPig && ((EntityPig) entity).getSaddled()))));
        registry.register(
            "psi:selector_nearby_projectiles",
            new Nearby(
                fixed(
                    entity -> (entity instanceof IProjectile || entity instanceof EntityEnderEye)
                        && !(entity instanceof EntitySpellProjectile))));
        registry.register(
            "psi:selector_nearby_glowing",
            new Nearby(fixed(entity -> entity instanceof EntityEnderEye || entity.isBurning())));
        registry.register(
            "psi:selector_nearby_charges",
            new NearbyCount(cast -> entity -> isOwnedCharge(entity, cast.caster())));
    }

    // Route A uses the native global furnace registry; null represents an empty legacy stack.
    // Matching/order belong to FurnaceRecipes. The returned recipe result remains shared until spawning.
    static ItemStack simulateSmelt(World world, ItemStack input) {
        if (input == null || input.getItem() == null || input.stackSize <= 0) return null;
        ItemStack result = FurnaceRecipes.smelting()
            .getSmeltingResult(input);
        return result == null || result.getItem() == null || result.stackSize <= 0 ? null : result;
    }

    private static Object optional(PieceBehavior.Execution execution, String name, Object fallback) {
        try {
            Object value = execution.parameter(name);
            return value == null ? fallback : value;
        } catch (SpellRuntimeException error) {
            return fallback;
        }
    }

    private static double manhattan(Vector3 position, Entity entity) {
        // Route A keeps Source's world evaluation before the query and entity coordinates.
        World level = entity.worldObj;
        double x = position.x, y = position.y, z = position.z;
        double dx = x - entity.posX, dy = y - entity.posY, dz = z - entity.posZ;
        return Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
    }

    private static double squaredDistance(Vector3 position, Entity focal) {
        double x = position.x, y = position.y, z = position.z;
        // Each check reads the current focal world and raw position, rather than the default snapshot.
        World level = focal.worldObj;
        double dx = x - focal.posX, dy = y - focal.posY, dz = z - focal.posZ;
        return dx * dx + dy * dy + dz * dz;
    }

    private static class Nearby implements PieceBehavior {

        private final Function<SpellCastContext, Predicate<Entity>> type;

        private Nearby(Function<SpellCastContext, Predicate<Entity>> type) {
            this.type = type;
        }

        public Kind kind() {
            return Kind.SELECTOR;
        }

        public Class<?> evaluationType() {
            return EntityListWrapper.class;
        }

        public List<SpellParameter> parameters() {
            return PARAMETERS;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata, Evaluation evaluation) {
            addToMetadata(piece, metadata);
            Number value = (Number) evaluation.parameter(RADIUS);
            double radius = value == null ? 64 : value.doubleValue();
            if (radius <= 0) throw evaluation.error("psi.spellerror.nonpositivevalue");
        }

        public Object execute(PieceDocument piece, Execution execution) {
            SpellCastContext cast = execution.castContext();
            Entity focal = cast.focalPoint();
            Vector3 fallback = Vector3.fromEntity(focal);
            Vector3 position = (Vector3) optional(execution, POSITION, fallback);
            double radius = ((Number) optional(execution, RADIUS, 64D)).doubleValue();
            if (!(squaredDistance(position, focal) <= 1024))
                throw new SpellRuntimeException("psi.spellerror.outsideradius");
            double boxRadius = Math.min(radius, 64);
            AxisAlignedBB area = AxisAlignedBB.getBoundingBox(
                position.x - boxRadius,
                position.y - boxRadius,
                position.z - boxRadius,
                position.x + boxRadius,
                position.y + boxRadius,
                position.z + boxRadius);
            Predicate<Entity> matcher = type.apply(cast);
            return EntityListWrapper.make(
                cast.caster()
                    .getEntityWorld()
                    .selectEntitiesWithinAABB(
                        Entity.class,
                        area,
                        entity -> entity != null && matcher.test(entity)
                            && entity != cast.caster()
                            && entity != focal
                            && manhattan(position, entity) <= radius
                            && squaredDistance(Vector3.fromEntity(entity), focal) <= 1024));
        }
    }

    private static final class NearbyCount extends Nearby {

        private NearbyCount(Function<SpellCastContext, Predicate<Entity>> type) {
            super(type);
        }

        @Override
        public Class<?> evaluationType() {
            return Double.class;
        }

        @Override
        public Object execute(PieceDocument piece, Execution execution) {
            return (double) ((EntityListWrapper) super.execute(piece, execution)).size();
        }
    }

    private static boolean isOwnedCharge(Entity entity, EntityPlayer caster) {
        if (!"vazkii.psi.common.entity.EntitySpellCharge".equals(entity.getClass().getName())) return false;
        if (entity instanceof net.minecraft.entity.projectile.EntityThrowable) {
            net.minecraft.entity.EntityLivingBase owner = ((net.minecraft.entity.projectile.EntityThrowable) entity).getThrower();
            return owner != null && caster != null && caster.getUniqueID().equals(owner.getUniqueID());
        }
        return false;
    }
}
