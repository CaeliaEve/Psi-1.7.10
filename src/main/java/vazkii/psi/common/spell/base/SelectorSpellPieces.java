package vazkii.psi.common.spell.base;

import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellCastContext;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.SpellRuntimeException;

/** Source selectors backed by cast-time hit and damage state. */
public final class SelectorSpellPieces {

    private static final String POSITION = "psi.spellparam.position";
    private static final List<SpellParameter> POSITION_PARAMETER = Collections
        .singletonList(new SpellParameter(POSITION, Vector3.class, false, false));

    private SelectorSpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:selector_attacker", new Attacker());
        registry.register("psi:selector_block_broken", new BlockBroken());
        registry.register("psi:selector_block_side_broken", new BlockSideBroken());
        registry.register("psi:selector_block_presence", new BlockPresence());
    }

    private abstract static class Selector implements PieceBehavior {

        public Kind kind() {
            return Kind.SELECTOR;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
        }
    }

    private static final class Attacker extends Selector {

        public Class<?> evaluationType() {
            return EntityLivingBase.class;
        }

        public List<SpellParameter> parameters() {
            return Collections.emptyList();
        }

        public Object execute(PieceDocument piece, Execution execution) {
            EntityLivingBase attacker = execution.castContext().slotContext().attackingEntity;
            if (attacker == null || attacker instanceof FakePlayer)
                throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
            return attacker;
        }
    }

    private static final class BlockBroken extends Selector {

        public Class<?> evaluationType() {
            return Vector3.class;
        }

        public List<SpellParameter> parameters() {
            return Collections.emptyList();
        }

        public Object execute(PieceDocument piece, Execution execution) {
            MovingObjectPosition hit = execution.castContext().slotContext().positionBroken;
            if (hit == null)
                throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
            return new Vector3(hit.blockX, hit.blockY, hit.blockZ);
        }
    }

    private static final class BlockSideBroken extends Selector {

        public Class<?> evaluationType() {
            return Vector3.class;
        }

        public List<SpellParameter> parameters() {
            return Collections.emptyList();
        }

        public Object execute(PieceDocument piece, Execution execution) {
            MovingObjectPosition hit = execution.castContext().slotContext().positionBroken;
            if (hit == null || hit.sideHit < 0 || hit.sideHit >= ForgeDirection.VALID_DIRECTIONS.length)
                throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
            ForgeDirection direction = ForgeDirection.getOrientation(hit.sideHit);
            return new Vector3(direction.offsetX, direction.offsetY, direction.offsetZ);
        }
    }

    private static final class BlockPresence extends Selector {

        public Class<?> evaluationType() {
            return Double.class;
        }

        public List<SpellParameter> parameters() {
            return POSITION_PARAMETER;
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Vector3 position = (Vector3) execution.parameter(POSITION);
            if (position == null)
                throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
            SpellCastContext cast = execution.castContext();
            if (cast.caster() == null && cast.focalPoint() == null)
                throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
            net.minecraft.entity.Entity worldEntity = cast.caster() != null ? cast.caster() : cast.focalPoint();
            net.minecraft.world.World world = worldEntity.worldObj;
            ChunkCoordinates blockPos = position.toBlockPos();
            int x = blockPos.posX, y = blockPos.posY, z = blockPos.posZ;
            Block block = world.getBlock(x, y, z);
            if (block.isAir(world, x, y, z) || block.isReplaceable(world, x, y, z))
                return 0D;
            AxisAlignedBB collision = block.getCollisionBoundingBoxFromPool(world, x, y, z);
            return collision == null ? 1D : 2D;
        }
    }
}
