package vazkii.psi.common.spell.base;

import java.util.Collections;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.*;

/** Block effects delegated to native item use, including its permission and Forge event handling. */
public final class BlockTrickSpellPieces {

    private static final String POSITION = "psi.spellparam.position";
    private static final List<SpellParameter> PARAMETERS = Collections
        .singletonList(new SpellParameter(POSITION, Vector3.class, false, false));

    private BlockTrickSpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:trick_overgrow", new UseItem(true));
        registry.register("psi:trick_till", new UseItem(false));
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
            ChunkCoordinates pos = position.toBlockPos();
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
    }
}
