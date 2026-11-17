package vazkii.psi.common.spell.base;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellCastContext;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.SpellRuntimeException;

/** Operators that inspect a block at a vector position. */
public final class BlockPropertySpellPieces {
    private static final String TARGET = "psi.spellparam.target";
    private static final String VECTOR = "psi.spellparam.vector";
    private static final List<SpellParameter> TARGET_ONLY = Collections.singletonList(new SpellParameter(TARGET, Vector3.class, false, false));
    private static final List<SpellParameter> TARGET_AND_VECTOR = Collections.unmodifiableList(Arrays.asList(new SpellParameter(TARGET, Vector3.class, false, false), new SpellParameter(VECTOR, Vector3.class, false, false)));
    private BlockPropertySpellPieces() {}
    static void register(PieceRegistry registry) {
        registry.register("psi:operator_block_light", new Operator(Double.class, TARGET_ONLY) {
            @Override Object apply(World world, ChunkCoordinates pos, ForgeDirection axis) { return world.getBlockLightValue(pos.posX, pos.posY, pos.posZ) * 1.0D; }
        });
        registry.register("psi:operator_block_hardness", new Operator(Double.class, TARGET_ONLY) {
            @Override Object apply(World world, ChunkCoordinates pos, ForgeDirection axis) { Block block = world.getBlock(pos.posX, pos.posY, pos.posZ); return block.getBlockHardness(world, pos.posX, pos.posY, pos.posZ) * 1.0D; }
        });
        registry.register("psi:operator_block_mining_level", new Operator(Double.class, TARGET_ONLY) {
            @Override Object apply(World world, ChunkCoordinates pos, ForgeDirection axis) {
                Block block = world.getBlock(pos.posX, pos.posY, pos.posZ);
                return block.getHarvestLevel(world.getBlockMetadata(pos.posX, pos.posY, pos.posZ)) * 1.0D;
            }
        });
        registry.register("psi:operator_block_comparator_strength", new Operator(Double.class, TARGET_AND_VECTOR) {
            @Override Object apply(World world, ChunkCoordinates pos, ForgeDirection axis) { if (axis == ForgeDirection.UP || axis == ForgeDirection.DOWN) throw new SpellRuntimeException("psi.spellerror.comparator"); return comparatorInput(world, pos, axis) * 1.0D; }
        });
        registry.register("psi:operator_block_side_solidity", new Operator(Double.class, TARGET_AND_VECTOR) {
            @Override Object apply(World world, ChunkCoordinates pos, ForgeDirection axis) { Block block = world.getBlock(pos.posX, pos.posY, pos.posZ); return block.isSideSolid(world, pos.posX, pos.posY, pos.posZ, axis) ? 1.0D : 0.0D; }
        });
    }
    private static int comparatorInput(World world, ChunkCoordinates target, ForgeDirection axis) {
        int x = target.posX + axis.offsetX, y = target.posY + axis.offsetY, z = target.posZ + axis.offsetZ;
        ForgeDirection facing = axis.getOpposite();
        int inputX = x + facing.offsetX, inputY = y + facing.offsetY, inputZ = z + facing.offsetZ;
        Block input = world.getBlock(inputX, inputY, inputZ);
        int signal = world.getStrongestIndirectPower(inputX, inputY, inputZ);
        if (signal < 15 && input == net.minecraft.init.Blocks.redstone_wire) signal = Math.max(signal, world.getBlockMetadata(inputX, inputY, inputZ));
        if (input.hasComparatorInputOverride()) return input.getComparatorInputOverride(world, inputX, inputY, inputZ, facing.ordinal());
        if (signal >= 15 || !input.isNormalCube(world, inputX, inputY, inputZ)) return signal;
        int farX = inputX + facing.offsetX, farY = inputY + facing.offsetY, farZ = inputZ + facing.offsetZ;
        Block far = world.getBlock(farX, farY, farZ);
        EntityItemFrame frame = findItemFrame(world, facing, farX, farY, farZ);
        int analog = frame == null || frame.getDisplayedItem() == null ? Integer.MIN_VALUE : frame.getRotation() + 1;
        if (far.hasComparatorInputOverride()) analog = Math.max(analog, far.getComparatorInputOverride(world, farX, farY, farZ, facing.ordinal()));
        return analog == Integer.MIN_VALUE ? signal : analog;
    }
    private static EntityItemFrame findItemFrame(World world, ForgeDirection facing, int x, int y, int z) {
        List<?> entities = world.getEntitiesWithinAABB(EntityItemFrame.class, net.minecraft.util.AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1));
        EntityItemFrame found = null;
        for (Object object : entities) { EntityItemFrame frame = (EntityItemFrame) object; if (frame.hangingDirection == facing.ordinal()) { if (found != null) return null; found = frame; } }
        return found;
    }
    private abstract static class Operator implements PieceBehavior {
        private final Class<?> resultType;
        private final List<SpellParameter> parameters;
        Operator(Class<?> resultType, List<SpellParameter> parameters) { this.resultType = resultType; this.parameters = parameters; }
        public Kind kind() { return Kind.OPERATOR; }
        public Class<?> evaluationType() { return resultType; }
        public List<SpellParameter> parameters() { return parameters; }
        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) { metadata.addComplexity(1); }
        public Object execute(PieceDocument piece, Execution execution) {
            Vector3 target = (Vector3) execution.parameter(TARGET);
            if (target == null || target.isZero()) throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
            Vector3 vector = parameters.size() > 1 ? (Vector3) execution.parameter(VECTOR) : null;
            if (parameters.size() > 1 && (vector == null || vector.isZero())) throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
            ForgeDirection axis = vector == null ? ForgeDirection.NORTH : PlacementSpellPieces.nearestDirection(vector.x, vector.y, vector.z);
            SpellCastContext cast = execution.castContext();
            if (cast.focalPoint() == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
            return apply(cast.focalPoint().worldObj, target.toBlockPos(), axis);
        }
        abstract Object apply(World world, ChunkCoordinates pos, ForgeDirection axis);
    }
}



