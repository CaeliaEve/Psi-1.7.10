package vazkii.psi.common.spell.base;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.api.internal.MathHelper;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.block.BlockConjured;
import vazkii.psi.common.block.base.ModConjuredBlock;
import vazkii.psi.common.block.tile.TileConjured;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.*;

public final class ConjureSpellPieces {

    private static final String POSITION = "psi.spellparam.position", TARGET = "psi.spellparam.target",
        MAX = "psi.spellparam.max", TIME = "psi.spellparam.time";

    private ConjureSpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:trick_conjure_block", new Conjure(false, false));
        registry.register("psi:trick_conjure_light", new Conjure(false, true));
        registry.register("psi:trick_conjure_block_sequence", new Conjure(true, false));
    }

    private static void conjure(SpellCastContext cast, Number time, World world, ChunkCoordinates pos, int mode) {
        int x = pos.posX, y = pos.posY, z = pos.posZ;
        BlockConjured block = ModConjuredBlock.BLOCK;
        // Source compares identity before permissions/replacement: repeats never renew mode, tint or lifetime.
        if (world.getBlock(x, y, z) == block) return;
        EntityPlayer player = cast.caster();
        if (!world.getChunkProvider()
            .chunkExists(x >> 4, z >> 4) || !world.canMineBlock(player, x, y, z)) return;
        Block original = world.getBlock(x, y, z);
        if (!(original.isAir(world, x, y, z) || original.isReplaceable(world, x, y, z))
            || !world.setBlock(x, y, z, block, mode, 3)) return;
        if (time != null && time.intValue() > 0) world.scheduleBlockUpdate(x, y, z, block, time.intValue());
        TileEntity tile = world.getTileEntity(x, y, z);
        ItemStack cad = PsiAPI.getPlayerCAD(player);
        if (tile instanceof TileConjured && cad != null)
            ((TileConjured) tile).setColorizer(((ICAD) cad.getItem()).getComponentInSlot(cad, EnumCADComponent.DYE));
    }

    private static final class Conjure implements PieceBehavior {

        private final boolean sequence, light;
        private final List<SpellParameter> parameters;

        Conjure(boolean sequence, boolean light) {
            this.sequence = sequence;
            this.light = light;
            SpellParameter position = new SpellParameter(POSITION, Vector3.class, false, false),
                time = new SpellParameter(TIME, Number.class, true, false);
            parameters = Collections.unmodifiableList(
                sequence ? Arrays.asList(
                    position,
                    new SpellParameter(TARGET, Vector3.class, false, false),
                    new SpellParameter(MAX, Number.class, false, true),
                    time) : Arrays.asList(position, time));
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

        public void addToMetadata(PieceDocument piece, SpellMetadata meta) {
            meta.addComplexity(1);
            meta.addProjection(1);
            if (!sequence) {
                meta.addPotency(light ? 25 : 15);
                meta.addCost(light ? 100 : 20);
            }
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata meta, Evaluation eval) {
            addToMetadata(piece, meta);
            if (sequence) {
                Double max = (Double) eval.parameter(MAX);
                if (max == null || max <= 0) throw eval.error("psi.spellerror.nonpositivevalue");
                meta.addPotency((int) (max * 15));
                meta.addCost((int) (24 + (max - 1) * 14));
            }
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Vector3 position = (Vector3) execution.parameter(POSITION);
            Vector3 target = sequence ? (Vector3) execution.parameter(TARGET) : null;
            int max = sequence ? ((Number) execution.parameter(MAX)).intValue() : 0;
            Number time = (Number) execution.parameter(TIME);
            if (position == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
            SpellCastContext cast = execution.castContext();
            if (sequence) {
                Vector3 direction = target.copy()
                    .normalize();
                World world = cast.focalPoint().worldObj;
                for (ChunkCoordinates pos : MathHelper.getBlocksAlongRay(
                    position,
                    position.copy()
                        .add(
                            direction.copy()
                                .multiply(max)),
                    max)) {
                    if (!cast.isPositionInRadius(Vector3.fromBlockPos(pos)))
                        throw new SpellRuntimeException(SpellRuntimeException.OUTSIDE_RADIUS);
                    if (!world.canMineBlock(cast.caster(), pos.posX, pos.posY, pos.posZ)) continue;
                    conjure(cast, time, world, pos, BlockConjured.SOLID);
                }
            } else {
                if (!cast.isPositionInRadius(position))
                    throw new SpellRuntimeException(SpellRuntimeException.OUTSIDE_RADIUS);
                ChunkCoordinates pos = position.toBlockPos();
                World world = cast.focalPoint().worldObj;
                if (!world.canMineBlock(cast.caster(), pos.posX, pos.posY, pos.posZ)) return null;
                conjure(cast, time, world, pos, light ? BlockConjured.LIGHT : BlockConjured.SOLID);
            }
            return null;
        }
    }
}
