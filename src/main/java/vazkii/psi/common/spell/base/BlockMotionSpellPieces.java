package vazkii.psi.common.spell.base;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import vazkii.psi.api.internal.MathHelper;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.core.handler.PsiConfig;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellCastContext;
import vazkii.psi.common.spell.SpellCompilationException;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.SpellRuntimeException;

/** Native 1.7.10 implementation of Psi's movable and falling block tricks. */
public final class BlockMotionSpellPieces {

    private static final String POSITION = "psi.spellparam.position";
    private static final String TARGET = "psi.spellparam.target";
    private static final String MAX = "psi.spellparam.max";
    private static final String DIRECTION = "psi.spellparam.direction";

    private BlockMotionSpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:trick_move_block", new MoveBlock());
        registry.register("psi:trick_collapse_block", new CollapseBlock());
        registry.register("psi:trick_move_block_sequence", new MoveBlockSequence());
        registry.register("psi:trick_collapse_block_sequence", new CollapseBlockSequence());
    }

    private static SpellCastContext checkPosition(Vector3 position, PieceBehavior.Execution execution) {
        if (position == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
        SpellCastContext cast = execution.castContext();
        if (!cast.isPositionInRadius(position)) throw new SpellRuntimeException(SpellRuntimeException.OUTSIDE_RADIUS);
        return cast;
    }

    private static boolean movable(SpellCastContext cast, ChunkCoordinates pos, Block block, int meta) {
        World world = cast.focalPoint().worldObj;
        if (!world.getChunkProvider().chunkExists(pos.posX >> 4, pos.posZ >> 4)
            || block.isAir(world, pos.posX, pos.posY, pos.posZ)
            || world.getTileEntity(pos.posX, pos.posY, pos.posZ) != null
            || block.getMobilityFlag() != 0
            || block.getBlockHardness(world, pos.posX, pos.posY, pos.posZ) == -1
            || !HarvestBlockSpellPieces.canHarvest(PsiConfig.cadHarvestLevel(), block, meta)
            || !cast.isPositionInRadius(Vector3.fromBlockPos(pos))
            || !world.canMineBlock(cast.caster(), pos.posX, pos.posY, pos.posZ)) return false;
        return true;
    }

    private static boolean destinationOpen(World world, ChunkCoordinates pos) {
        if (pos.posY < 0 || pos.posY >= 256) return false;
        Block block = world.getBlock(pos.posX, pos.posY, pos.posZ);
        return block.isAir(world, pos.posX, pos.posY, pos.posZ)
            || block.isReplaceable(world, pos.posX, pos.posY, pos.posZ);
    }

    private static ChunkCoordinates offset(ChunkCoordinates pos, int x, int y, int z) {
        return new ChunkCoordinates(pos.posX + x, pos.posY + y, pos.posZ + z);
    }

    private static void moveBlock(World world, ChunkCoordinates from, ChunkCoordinates to, Block block, int meta) {
        world.setBlockToAir(from.posX, from.posY, from.posZ);
        world.setBlock(to.posX, to.posY, to.posZ, block, meta, 3);
        world.playAuxSFX(2001, from.posX, from.posY, from.posZ, Block.getIdFromBlock(block) | meta << 12);
    }

    private static boolean collapseBlock(SpellCastContext cast, ChunkCoordinates pos, ItemStack tool) {
        World world = cast.focalPoint().worldObj;
        if (!world.getChunkProvider().chunkExists(pos.posX >> 4, pos.posZ >> 4)
            || !world.canMineBlock(cast.caster(), pos.posX, pos.posY, pos.posZ)) return false;
        Block block = world.getBlock(pos.posX, pos.posY, pos.posZ);
        if (block.isAir(world, pos.posX, pos.posY, pos.posZ)
            || world.getBlock(pos.posX, pos.posY - 1, pos.posZ)
                .isAir(world, pos.posX, pos.posY - 1, pos.posZ) == false
            || block.getBlockHardness(world, pos.posX, pos.posY, pos.posZ) == -1
            || !HarvestBlockSpellPieces.canHarvest(PsiConfig.cadHarvestLevel(), block, world.getBlockMetadata(
                pos.posX,
                pos.posY,
                pos.posZ))
            || world.getTileEntity(pos.posX, pos.posY, pos.posZ) != null) return true;
        int meta = world.getBlockMetadata(pos.posX, pos.posY, pos.posZ);
        world.setBlockToAir(pos.posX, pos.posY, pos.posZ);
        EntityFallingBlock falling = new EntityFallingBlock(
            world, pos.posX + 0.5D, pos.posY + 0.5D, pos.posZ + 0.5D, block, meta);
        // The first vanilla tick expects the source block, which the spell already removed.
        falling.field_145812_b = 1;
        if (!world.spawnEntityInWorld(falling)) {
            world.setBlock(pos.posX, pos.posY, pos.posZ, block, meta, 3);
        }
        return true;
    }

    private abstract static class Base implements PieceBehavior {

        public Kind kind() {
            return Kind.TRICK;
        }

        public Class<?> evaluationType() {
            return Void.class;
        }
    }

    private static final class MoveBlock extends Base {

        private final List<SpellParameter> parameters = Collections.unmodifiableList(
            Arrays.asList(
                new SpellParameter(POSITION, Vector3.class, false, false),
                new SpellParameter(TARGET, Vector3.class, false, false)));

        public List<SpellParameter> parameters() {
            return parameters;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
            metadata.addProjection(1);
            metadata.addPotency(10);
            metadata.addCost(15);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Vector3 position = (Vector3) execution.parameter(POSITION);
            Vector3 target = (Vector3) execution.parameter(TARGET);
            SpellCastContext cast = checkPosition(position, execution);
            if (target == null || target.isZero() || !target.isAxial()) return null;
            ChunkCoordinates from = position.toBlockPos();
            if (cast.slotContext().positionBroken != null
                && cast.slotContext().positionBroken.blockX == from.posX
                && cast.slotContext().positionBroken.blockY == from.posY
                && cast.slotContext().positionBroken.blockZ == from.posZ) return null;
            World world = cast.focalPoint().worldObj;
            Block block = world.getBlock(from.posX, from.posY, from.posZ);
            int meta = world.getBlockMetadata(from.posX, from.posY, from.posZ);
            if (!movable(cast, from, block, meta)) return null;
            Vector3 axis = target.copy().normalize();
            ChunkCoordinates to = offset(from, (int) axis.x, (int) axis.y, (int) axis.z);
            if (!world.canMineBlock(cast.caster(), to.posX, to.posY, to.posZ) || !destinationOpen(world, to)) return null;
            moveBlock(world, from, to, block, meta);
            return null;
        }
    }

    private static final class CollapseBlock extends Base {

        private final List<SpellParameter> parameters = Collections.singletonList(
            new SpellParameter(POSITION, Vector3.class, false, false));

        public List<SpellParameter> parameters() {
            return parameters;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
            metadata.addProjection(1);
            metadata.addPotency(80);
            metadata.addCost(125);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Vector3 position = (Vector3) execution.parameter(POSITION);
            SpellCastContext cast = checkPosition(position, execution);
            collapseBlock(cast, position.toBlockPos(), cast.getHarvestTool());
            return null;
        }
    }

    private static final class MoveBlockSequence extends Base {

        private final List<SpellParameter> parameters = Collections.unmodifiableList(
            Arrays.asList(
                new SpellParameter(POSITION, Vector3.class, false, false),
                new SpellParameter(TARGET, Vector3.class, false, false),
                new SpellParameter(MAX, Number.class, false, true),
                new SpellParameter(DIRECTION, Vector3.class, false, false)));

        public List<SpellParameter> parameters() {
            return parameters;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
            metadata.addProjection(1);
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata, Evaluation evaluation) {
            addToMetadata(piece, metadata);
            Number max = (Number) evaluation.parameter(MAX);
            if (max == null || max.doubleValue() <= 0) throw evaluation.error("psi.spellerror.nonpositivevalue");
            metadata.addPotency((int) (max.doubleValue() * 10));
            metadata.addCost((int) (18 + (max.doubleValue() - 1) * 10.5));
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Vector3 position = (Vector3) execution.parameter(POSITION);
            Vector3 target = (Vector3) execution.parameter(TARGET);
            Vector3 direction = (Vector3) execution.parameter(DIRECTION);
            Number maxValue = (Number) execution.parameter(MAX);
            SpellCastContext cast = checkPosition(position, execution);
            if (target == null || target.isZero() || direction == null || direction.isZero() || !direction.isAxial()
                || maxValue == null) return null;
            int max = maxValue.intValue();
            if (max <= 0) return null;
            Vector3 directNorm = direction.copy().normalize();
            int dx = (int) directNorm.x, dy = (int) directNorm.y, dz = (int) directNorm.z;
            Set<ChunkCoordinates> positions = MathHelper.getBlocksAlongRay(
                position,
                position.copy().add(target.copy().normalize().multiply(max)),
                max);
            Set<ChunkCoordinates> moveable = new LinkedHashSet<>();
            Set<ChunkCoordinates> immovable = new LinkedHashSet<>();
            if (cast.slotContext().positionBroken != null) {
                net.minecraft.util.MovingObjectPosition broken = cast.slotContext().positionBroken;
                immovable.add(new ChunkCoordinates(broken.blockX, broken.blockY, broken.blockZ));
            }
            World world = cast.focalPoint().worldObj;
            for (ChunkCoordinates pos : positions) {
                Block block = world.getBlock(pos.posX, pos.posY, pos.posZ);
                int meta = world.getBlockMetadata(pos.posX, pos.posY, pos.posZ);
                if (block.isAir(world, pos.posX, pos.posY, pos.posZ)) continue;
                if (!movable(cast, pos, block, meta)) {
                    immovable.add(pos);
                    continue;
                }
                if (!destinationOpen(world, offset(pos, dx, dy, dz))) {
                    // A later chain pass may still find an open destination beyond this block.
                    moveable.add(pos);
                    continue;
                }
                moveable.add(pos);
            }
            Map<ChunkCoordinates, BlockData> toRemove = new LinkedHashMap<>();
            Map<ChunkCoordinates, BlockData> toSet = new LinkedHashMap<>();
            outer: for (ChunkCoordinates pos : moveable) {
                if (immovable.contains(pos)) continue;
                ChunkCoordinates push = offset(pos, dx, dy, dz);
                if (moveable.contains(push)) {
                    ChunkCoordinates tail = push;
                    while (moveable.contains(tail)) {
                        ChunkCoordinates next = offset(tail, dx, dy, dz);
                        if (immovable.contains(next)) continue outer;
                        if (!moveable.contains(next)) {
                            if (!destinationOpen(world, next)) continue outer;
                            break;
                        }
                        tail = next;
                    }
                } else if (immovable.contains(push) || !destinationOpen(world, push)) continue;
                Block block = world.getBlock(pos.posX, pos.posY, pos.posZ);
                toRemove.put(pos, new BlockData(block, world.getBlockMetadata(pos.posX, pos.posY, pos.posZ)));
                toSet.put(push, new BlockData(block, world.getBlockMetadata(pos.posX, pos.posY, pos.posZ)));
            }
            for (Map.Entry<ChunkCoordinates, BlockData> entry : toRemove.entrySet()) {
                world.setBlockToAir(entry.getKey().posX, entry.getKey().posY, entry.getKey().posZ);
                world.playAuxSFX(
                    2001,
                    entry.getKey().posX,
                    entry.getKey().posY,
                    entry.getKey().posZ,
                    Block.getIdFromBlock(entry.getValue().block) | entry.getValue().meta << 12);
            }
            for (Map.Entry<ChunkCoordinates, BlockData> entry : toSet.entrySet()) {
                BlockData data = entry.getValue();
                world.setBlock(entry.getKey().posX, entry.getKey().posY, entry.getKey().posZ, data.block, data.meta, 3);
            }
            return null;
        }
    }

    private static final class CollapseBlockSequence extends Base {

        private final List<SpellParameter> parameters = Collections.unmodifiableList(
            Arrays.asList(
                new SpellParameter(POSITION, Vector3.class, false, false),
                new SpellParameter(TARGET, Vector3.class, false, false),
                new SpellParameter(MAX, Number.class, false, true)));

        public List<SpellParameter> parameters() {
            return parameters;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
            metadata.addProjection(1);
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata, Evaluation evaluation) {
            addToMetadata(piece, metadata);
            Number max = (Number) evaluation.parameter(MAX);
            if (max == null || max.doubleValue() <= 0) throw evaluation.error("psi.spellerror.nonpositivevalue");
            metadata.addPotency((int) (max.doubleValue() * 20));
            metadata.addCost((int) (150 + (max.doubleValue() - 1) * 100));
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Vector3 position = (Vector3) execution.parameter(POSITION);
            Vector3 target = (Vector3) execution.parameter(TARGET);
            Number maxValue = (Number) execution.parameter(MAX);
            SpellCastContext cast = checkPosition(position, execution);
            if (target == null || target.isZero() || maxValue == null) return null;
            int max = maxValue.intValue();
            if (max <= 0) return null;
            World world = cast.focalPoint().worldObj;
            Set<ChunkCoordinates> positions = MathHelper.getBlocksAlongRay(
                position,
                position.copy().add(target.copy().normalize().multiply(max)),
                max);
            ItemStack tool = cast.getHarvestTool();
            for (ChunkCoordinates pos : positions) {
                if (!cast.isPositionInRadius(Vector3.fromBlockPos(pos))) throw new SpellRuntimeException(
                    SpellRuntimeException.OUTSIDE_RADIUS);
                if (!collapseBlock(cast, pos, tool)) return null;
            }
            return null;
        }
    }

    private static final class BlockData {

        private final Block block;
        private final int meta;

        private BlockData(Block block, int meta) {
            this.block = block;
            this.meta = meta;
        }
    }
}
