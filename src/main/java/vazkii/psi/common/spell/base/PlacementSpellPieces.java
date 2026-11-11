package vazkii.psi.common.spell.base;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.world.BlockEvent;

import vazkii.psi.api.internal.MathHelper;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.*;

/** Placement keeps native item callbacks, with the directional context bridged to legacy player pose. */
public final class PlacementSpellPieces {

    private static final String POSITION = "psi.spellparam.position", TARGET = "psi.spellparam.target",
        MAX = "psi.spellparam.max", DIRECTION = "psi.spellparam.direction", SHIFT = "psi.spellparam.shift";

    private PlacementSpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:trick_place_block", new Place(false));
        registry.register("psi:trick_place_in_sequence", new Place(true));
        registry.register("psi:trick_switch_target_slot", new SwitchTargetSlot());
    }

    public static ForgeDirection nearestDirection(double x, double y, double z) {
        float fx = (float) x, fy = (float) y, fz = (float) z;
        ForgeDirection result = ForgeDirection.NORTH;
        float best = Float.MIN_VALUE;
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            float dot = fx * side.offsetX + fy * side.offsetY + fz * side.offsetZ;
            if (dot > best) {
                best = dot;
                result = side;
            }
        }
        return result;
    }

    private static ItemStack fromInventory(EntityPlayer player, ItemStack target, boolean copy) {
        if (player.capabilities.isCreativeMode) return target.copy();
        for (int i = player.inventory.getSizeInventory() - 1; i >= 0; i--) {
            ItemStack stack = player.inventory.getStackInSlot(i);
            if (stack != null && stack.stackSize > 0 && ItemStack.areItemStacksEqual(target, stack)) {
                ItemStack result = stack.copy();
                if (!copy && --stack.stackSize == 0) player.inventory.setInventorySlotContents(i, null);
                return result;
            }
        }
        return null;
    }

    private static void placeBlock(EntityPlayer player, World world, ChunkCoordinates pos, int slot,
        ForgeDirection facing, ForgeDirection horizontal) {
        int x = pos.posX, y = pos.posY, z = pos.posZ;
        if (!world.getChunkProvider()
            .chunkExists(x >> 4, z >> 4) || !world.canMineBlock(player, x, y, z)) return;
        Block original = world.getBlock(x, y, z);
        boolean canceled = MinecraftForge.EVENT_BUS.post(
            new BlockEvent.PlaceEvent(
                BlockSnapshot.getBlockSnapshot(world, x, y, z),
                world.getBlock(x, y + 1, z),
                player));
        // Source posts even for air/solid blocks; air deliberately bypasses event cancellation.
        if (!(original.isAir(world, x, y, z) || original.isReplaceable(world, x, y, z) && !canceled)) return;
        if (slot == 40) return;
        ItemStack target = player.inventory.getStackInSlot(slot);
        if (target == null || target.stackSize <= 0 || !(target.getItem() instanceof ItemBlock)) return;
        ItemStack copy = fromInventory(player, target, true);
        if (copy == null) return;
        ItemBlock item = (ItemBlock) copy.getItem();
        if (useItem(item, copy, player, pos, facing, horizontal)) fromInventory(player, target, false);
    }

    private static boolean useItem(ItemBlock item, ItemStack stack, EntityPlayer player, ChunkCoordinates pos,
        ForgeDirection facing, ForgeDirection horizontal) {
        float yaw = player.rotationYaw;
        double x = player.posX, y = player.posY, z = player.posZ;
        Block block = item.field_150939_a;
        boolean axialPose = block instanceof BlockPistonBase || block instanceof BlockDispenser;
        try {
            player.rotationYaw = horizontal == ForgeDirection.SOUTH ? 0F
                : horizontal == ForgeDirection.WEST ? 90F : horizontal == ForgeDirection.EAST ? -90F : 180F;
            if (axialPose) {
                // Native piston/dispenser callbacks infer vertical facing from the player's eye position.
                player.posX = pos.posX + .5D;
                player.posZ = pos.posZ + .5D;
                double eyeY = pos.posY + (facing == ForgeDirection.UP ? -1D : facing == ForgeDirection.DOWN ? 3D : 1D);
                player.posY = eyeY - 1.82D + player.yOffset;
            }
            // The held CAD stays equipped. Global hit ZERO is relative to the original clicked block.
            return item.onItemUse(
                stack,
                player,
                player.worldObj,
                pos.posX,
                pos.posY,
                pos.posZ,
                facing.ordinal(),
                (float) (0D - pos.posX),
                (float) (0D - pos.posY),
                (float) (0D - pos.posZ));
        } finally {
            player.rotationYaw = yaw;
            if (axialPose) {
                player.posX = x;
                player.posY = y;
                player.posZ = z;
            }
        }
    }

    private static final class Place implements PieceBehavior {

        private final boolean sequence;
        private final List<SpellParameter> parameters;

        Place(boolean sequence) {
            this.sequence = sequence;
            SpellParameter position = new SpellParameter(POSITION, Vector3.class, false, false);
            SpellParameter direction = new SpellParameter(DIRECTION, Vector3.class, true, false);
            parameters = Collections.unmodifiableList(
                sequence ? Arrays.asList(
                    position,
                    new SpellParameter(TARGET, Vector3.class, false, false),
                    new SpellParameter(MAX, Number.class, false, true),
                    direction) : Arrays.asList(position, direction));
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
            if (!sequence) {
                metadata.addPotency(8);
                metadata.addCost(8);
            }
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata, Evaluation evaluation) {
            addToMetadata(piece, metadata);
            if (sequence) {
                Double max = (Double) evaluation.parameter(MAX);
                if (max == null || max <= 0) throw evaluation.error("psi.spellerror.nonpositivevalue");
                metadata.addPotency((int) (max * 8));
                metadata.addCost((int) (9.6 + (max - 1) * 5.6));
            }
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Vector3 position = (Vector3) execution.parameter(POSITION);
            Vector3 target = sequence ? (Vector3) execution.parameter(TARGET) : null;
            int max = sequence ? ((Number) execution.parameter(MAX)).intValue() : 0;
            Vector3 direction = (Vector3) execution.parameter(DIRECTION);
            ForgeDirection facing = direction == null ? ForgeDirection.NORTH
                : nearestDirection(direction.x, direction.y, direction.z);
            ForgeDirection horizontal = direction == null ? ForgeDirection.NORTH
                : nearestDirection(direction.x, 0, direction.z);
            if (position == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
            SpellCastContext cast = execution.castContext();
            if (sequence) {
                Vector3 normalized = target.copy()
                    .normalize();
                Vector3 end = position.copy()
                    .add(
                        normalized.copy()
                            .multiply(max));
                for (ChunkCoordinates pos : MathHelper.getBlocksAlongRay(position, end, max)) {
                    if (!cast.isPositionInRadius(Vector3.fromBlockPos(pos)))
                        throw new SpellRuntimeException(SpellRuntimeException.OUTSIDE_RADIUS);
                    placeBlock(
                        cast.caster(),
                        cast.focalPoint().worldObj,
                        pos,
                        cast.getTargetSlot(),
                        facing,
                        horizontal);
                }
            } else {
                if (!cast.isPositionInRadius(position))
                    throw new SpellRuntimeException(SpellRuntimeException.OUTSIDE_RADIUS);
                placeBlock(
                    cast.caster(),
                    cast.focalPoint().worldObj,
                    position.toBlockPos(),
                    cast.getTargetSlot(),
                    facing,
                    horizontal);
            }
            return null;
        }
    }

    private static final class SwitchTargetSlot implements PieceBehavior {

        private final SpellParameter position = new SpellParameter(POSITION, Number.class, true, false);
        private final SpellParameter shift = new SpellParameter(SHIFT, Number.class, true, false);
        private final List<SpellParameter> parameters = Collections.unmodifiableList(Arrays.asList(position, shift));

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
            if (position.side(piece) != SpellParameter.Side.OFF && shift.side(piece) != SpellParameter.Side.OFF)
                throw new SpellCompilationException("psi.spellerror.exclusiveparams");
            metadata.addComplexity(1);
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata, Evaluation evaluation) {
            if (position.side(piece) != SpellParameter.Side.OFF && shift.side(piece) != SpellParameter.Side.OFF)
                throw evaluation.error("psi.spellerror.exclusiveparams");
            metadata.addComplexity(1);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Number pos = (Number) execution.parameter(POSITION);
            Number relative = (Number) execution.parameter(SHIFT);
            SpellContext owner = execution.castContext()
                .slotContext();
            owner.shiftTargetSlot = relative != null || pos == null;
            owner.targetSlot = relative != null ? relative.intValue() : pos != null ? pos.intValue() : 1;
            return null;
        }
    }
}
