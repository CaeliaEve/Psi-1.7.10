package vazkii.psi.common.spell.base;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BlockEvent;

import vazkii.psi.api.internal.MathHelper;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.*;

/** Block effects delegated to native item use, explosions and furnace recipes. */
public final class BlockTrickSpellPieces {

    private static final String POWER = "psi.spellparam.power";
    private static final String TARGET = "psi.spellparam.target", MAX = "psi.spellparam.max";
    private static final String POSITION = "psi.spellparam.position";
    private static final List<SpellParameter> PARAMETERS = Collections
        .singletonList(new SpellParameter(POSITION, Vector3.class, false, false));

    private BlockTrickSpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:trick_overgrow", new UseItem(true));
        registry.register("psi:trick_till", new UseItem(false));
        registry.register("psi:trick_explode", new Explode());
        registry.register("psi:trick_smelt_block", new SmeltBlock());
        registry.register("psi:trick_smelt_block_sequence", new BlockSequence(true));
        registry.register("psi:trick_till_sequence", new BlockSequence(false));
    }

    private static SpellCastContext checkPosition(Vector3 position, PieceBehavior.Execution execution) {
        if (position == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
        SpellCastContext cast = execution.castContext();
        double x = position.x, y = position.y, z = position.z;
        Entity focal = cast.focalPoint();
        // Route A uses ordinary legacy coordinates in place of SpatialHelper transforms.
        World radiusWorld = focal.worldObj;
        double dx = x - focal.posX, dy = y - focal.posY, dz = z - focal.posZ;
        if (!(dx * dx + dy * dy + dz * dz <= 1024))
            throw new SpellRuntimeException(SpellRuntimeException.OUTSIDE_RADIUS);
        return cast;
    }

    private static final class Explode implements PieceBehavior {

        private final List<SpellParameter> parameters = Collections.unmodifiableList(
            Arrays.asList(
                new SpellParameter(POSITION, Vector3.class, false, false),
                new SpellParameter(POWER, Number.class, false, true)));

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
            Double power = (Double) evaluation.parameter(POWER);
            if (power == null || power <= 0) throw evaluation.error("psi.spellerror.nonpositivevalue");
            double billedPower = Math.max(0.5, power);
            metadata.addPotency((int) (billedPower * 70));
            metadata.addCost((int) (billedPower * 210));
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Vector3 position = (Vector3) execution.parameter(POSITION);
            double power = ((Number) execution.parameter(POWER)).doubleValue();
            SpellCastContext cast = checkPosition(position, execution);
            ChunkCoordinates pos = position.toBlockPos();
            World world = cast.focalPoint().worldObj;
            Block block = world.getBlock(pos.posX, pos.posY, pos.posZ);
            int meta = world.getBlockMetadata(pos.posX, pos.posY, pos.posZ);
            // Only the default vanilla liquid states suppress block destruction, not flowing levels or mod fluids.
            boolean liquid = meta == 0 && (block == Blocks.water || block == Blocks.flowing_water
                || block == Blocks.lava
                || block == Blocks.flowing_lava);
            cast.focalPoint().worldObj
                .newExplosion(cast.focalPoint(), position.x, position.y, position.z, (float) power, false, !liquid);
            return null;
        }
    }

    /** False means a permission/event denial that must end a sequence. */
    private static boolean smeltBlock(SpellCastContext cast, ChunkCoordinates pos) {
        if (!cast.focalPoint().worldObj.canMineBlock(cast.caster(), pos.posX, pos.posY, pos.posZ)) return false;
        World stateWorld = cast.focalPoint().worldObj;
        Block block = stateWorld.getBlock(pos.posX, pos.posY, pos.posZ);
        int meta = stateWorld.getBlockMetadata(pos.posX, pos.posY, pos.posZ);
        ItemStack input = new ItemStack(block);
        // Match the direct platform BreakEvent; ForgeHooks would add pre-cancellation and fake-air packets.
        if (MinecraftForge.EVENT_BUS.post(
            new BlockEvent.BreakEvent(
                pos.posX,
                pos.posY,
                pos.posZ,
                cast.focalPoint().worldObj,
                block,
                meta,
                cast.caster())))
            return false;
        ItemStack result = NearbySpellPieces.simulateSmelt(cast.focalPoint().worldObj, input);
        if (result != null) {
            Block output = Block.getBlockFromItem(result.getItem());
            if (output != Blocks.air) {
                cast.focalPoint().worldObj.setBlock(pos.posX, pos.posY, pos.posZ, output, 0, 3);
                cast.focalPoint().worldObj.playAuxSFX(2001, pos.posX, pos.posY, pos.posZ, Block.getIdFromBlock(output));
            }
        }
        return true;
    }

    private static final class SmeltBlock implements PieceBehavior {

        public Kind kind() {
            return Kind.TRICK;
        }

        public Class<?> evaluationType() {
            return Void.class;
        }

        public List<SpellParameter> parameters() {
            return PARAMETERS;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
            metadata.addProjection(1);
            metadata.addPotency(20);
            metadata.addCost(80);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Vector3 position = (Vector3) execution.parameter(POSITION);
            SpellCastContext cast = checkPosition(position, execution);
            smeltBlock(cast, position.toBlockPos());
            return null;
        }
    }

    private static boolean useItem(SpellCastContext cast, ChunkCoordinates pos, boolean bonemeal) {
        World world = cast.focalPoint().worldObj;
        EntityPlayer player = cast.caster();
        if (!world.getChunkProvider()
            .chunkExists(pos.posX >> 4, pos.posZ >> 4) || !world.canMineBlock(player, pos.posX, pos.posY, pos.posZ))
            return false;
        ItemStack tool = bonemeal ? new ItemStack(Items.dye, 1, 15) : new ItemStack(Items.iron_hoe);
        // The actual held CAD stays equipped. The player-bound item context supplies the tool world.
        return tool.getItem()
            .onItemUse(tool, player, player.worldObj, pos.posX, pos.posY, pos.posZ, 1, 0F, 0F, 0F);
    }

    private static final class UseItem implements PieceBehavior {

        private final boolean bonemeal;

        private UseItem(boolean bonemeal) {
            this.bonemeal = bonemeal;
        }

        public Kind kind() {
            return Kind.TRICK;
        }

        public Class<?> evaluationType() {
            return Void.class;
        }

        public List<SpellParameter> parameters() {
            return PARAMETERS;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
            metadata.addProjection(1);
            if (bonemeal) {
                metadata.addPotency(100);
                metadata.addCost(200);
            } else {
                metadata.addCost(10);
                metadata.addPotency(10);
            }
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Vector3 position = (Vector3) execution.parameter(POSITION);
            if (position == null || position.isZero())
                throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
            SpellCastContext cast = execution.castContext();
            double x = position.x, y = position.y, z = position.z;
            Entity focal = cast.focalPoint();
            // Route A retains the world read but uses native coordinates in place of SpatialHelper transforms.
            World radiusWorld = focal.worldObj;
            double dx = x - focal.posX, dy = y - focal.posY, dz = z - focal.posZ;
            if (!(dx * dx + dy * dy + dz * dz <= 1024))
                throw new SpellRuntimeException(SpellRuntimeException.OUTSIDE_RADIUS);
            return useItem(cast, position.toBlockPos(), bonemeal);
        }
    }

    private static final class BlockSequence implements PieceBehavior {

        private final boolean smelt;
        private final List<SpellParameter> parameters = Collections.unmodifiableList(
            Arrays.asList(
                new SpellParameter(POSITION, Vector3.class, false, false),
                new SpellParameter(TARGET, Vector3.class, false, false),
                new SpellParameter(MAX, Number.class, false, true)));

        BlockSequence(boolean smelt) {
            this.smelt = smelt;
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
            double max;
            if (smelt) {
                Double value = (Double) evaluation.parameter(MAX);
                if (value == null || value <= 0) throw evaluation.error("psi.spellerror.nonpositivevalue");
                max = value;
            } else {
                Number value = (Number) evaluation.parameter(MAX);
                if (value == null) throw evaluation.error("psi.spellerror.nullparam");
                max = value.doubleValue();
                if (max <= 0) throw evaluation.error("psi.spellerror.nonpositivevalue");
            }
            metadata.addPotency((int) (max * (smelt ? 20 : 10)));
            metadata.addCost((int) (smelt ? 96 + (max - 1) * 64 : 12 + (max - 1) * 7));
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Vector3 position = (Vector3) execution.parameter(POSITION);
            Vector3 target;
            int max;
            SpellCastContext cast;
            if (smelt) {
                target = (Vector3) execution.parameter(TARGET);
                max = ((Number) execution.parameter(MAX)).intValue();
                if (position == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
                cast = execution.castContext();
            } else {
                if (position == null || position.isZero())
                    throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
                cast = checkPosition(position, execution);
                target = (Vector3) execution.parameter(TARGET);
                if (target == null || target.isZero())
                    throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
                max = ((Number) execution.parameter(MAX)).intValue();
            }
            Vector3 direction = target.copy()
                .normalize();
            Vector3 end = position.copy()
                .add(
                    direction.copy()
                        .multiply(max));
            for (ChunkCoordinates pos : MathHelper.getBlocksAlongRay(position, end, max)) {
                if (smelt) {
                    if (!cast.isPositionInRadius(Vector3.fromBlockPos(pos)))
                        throw new SpellRuntimeException(SpellRuntimeException.OUTSIDE_RADIUS);
                    if (!smeltBlock(cast, pos)) return null;
                } else if (cast.isPositionInRadius(new Vector3(pos.posX + .5, pos.posY + .5, pos.posZ + .5))) {
                    useItem(cast, pos, false);
                }
            }
            return null;
        }
    }

}
