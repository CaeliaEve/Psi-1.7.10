package vazkii.psi.common.spell.base;

import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellCastContext;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.SpellRuntimeException;

/** Legacy world-backed elemental tricks. */
public final class ElementalSpellPieces {

    private static final String POSITION = "psi.spellparam.position";
    private static final List<SpellParameter> POSITION_PARAMETER = Collections
        .singletonList(new SpellParameter(POSITION, Vector3.class, false, false));

    private ElementalSpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:trick_smite", new Smite());
        registry.register("psi:trick_blaze", new Blaze());
        registry.register("psi:trick_torrent", new Torrent());
    }

    private abstract static class ElementalTrick implements PieceBehavior {

        public Kind kind() {
            return Kind.TRICK;
        }

        public Class<?> evaluationType() {
            return Void.class;
        }

        public List<SpellParameter> parameters() {
            return POSITION_PARAMETER;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
            metadata.addProjection(1);
        }

        protected SpellCastContext checkPosition(PieceBehavior.Execution execution, Vector3 position) {
            if (position == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
            SpellCastContext cast = execution.castContext();
            if (!cast.isPositionInRadius(position))
                throw new SpellRuntimeException(SpellRuntimeException.OUTSIDE_RADIUS);
            return cast;
        }

        protected boolean canPlace(SpellCastContext cast, ChunkCoordinates pos) {
            EntityPlayer caster = cast.caster();
            World world = cast.focalPoint().worldObj;
            return caster != null && world.getChunkProvider().chunkExists(pos.posX >> 4, pos.posZ >> 4)
                && world.canMineBlock(caster, pos.posX, pos.posY, pos.posZ);
        }

        protected boolean replaceable(World world, ChunkCoordinates pos) {
            Block block = world.getBlock(pos.posX, pos.posY, pos.posZ);
            return world.isAirBlock(pos.posX, pos.posY, pos.posZ)
                || block.isReplaceable(world, pos.posX, pos.posY, pos.posZ);
        }
    }

    private static final class Smite extends ElementalTrick {

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            super.addToMetadata(piece, metadata);
            metadata.addPotency(100);
            metadata.addCost(400);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Vector3 position = (Vector3) execution.parameter(POSITION);
            SpellCastContext cast = checkPosition(execution, position);
            ChunkCoordinates pos = position.toBlockPos();
            if (!canPlace(cast, pos)) return null;
            World world = cast.focalPoint().worldObj;
            if (!world.isRemote) world.spawnEntityInWorld(new EntityLightningBolt(world, position.x, position.y, position.z));
            return null;
        }
    }

    private static final class Blaze extends ElementalTrick {

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            super.addToMetadata(piece, metadata);
            metadata.addPotency(20);
            metadata.addCost(40);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Vector3 position = (Vector3) execution.parameter(POSITION);
            SpellCastContext cast = checkPosition(execution, position);
            World world = cast.focalPoint().worldObj;
            ChunkCoordinates pos = position.toBlockPos();
            ChunkCoordinates below = new ChunkCoordinates(pos.posX, pos.posY - 1, pos.posZ);
            if (!canPlace(cast, below)) return null;
            if (replaceable(world, below)) {
                world.setBlock(below.posX, below.posY, below.posZ, Blocks.fire, 0, 3);
            } else if (replaceable(world, pos)) {
                world.setBlock(pos.posX, pos.posY, pos.posZ, Blocks.fire, 0, 3);
            }
            return null;
        }
    }

    private static final class Torrent extends ElementalTrick {

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            super.addToMetadata(piece, metadata);
            metadata.addPotency(20);
            metadata.addCost(80);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Vector3 position = (Vector3) execution.parameter(POSITION);
            SpellCastContext cast = checkPosition(execution, position);
            World world = cast.focalPoint().worldObj;
            if (world.provider.isHellWorld) return null;
            ChunkCoordinates pos = position.toBlockPos();
            if (!canPlace(cast, pos) || !replaceable(world, pos)) return null;
            world.setBlock(pos.posX, pos.posY, pos.posZ, Blocks.water, 0, 3);
            return null;
        }
    }
}
