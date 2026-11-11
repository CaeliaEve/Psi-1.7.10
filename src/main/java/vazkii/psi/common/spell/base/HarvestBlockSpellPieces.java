package vazkii.psi.common.spell.base;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.BiPredicate;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.S28PacketEffect;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.internal.MathHelper;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.core.handler.PsiConfig;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.*;

/** Native harvesting preserves Forge callbacks and the caster-bound mining manager. */
public final class HarvestBlockSpellPieces {

    public static final ThreadLocal<Boolean> doingHarvestCheck = ThreadLocal.withInitial(() -> false);
    private static final String POSITION = "psi.spellparam.position", TARGET = "psi.spellparam.target",
        MAX = "psi.spellparam.max";

    private HarvestBlockSpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:trick_break_block", new Break(false));
        registry.register("psi:trick_break_in_sequence", new Break(true));
    }

    // Lazy: isolated spell registration does not initialize native item registries.
    private static final class Tools {

        static final ItemStack[][] LEVELS = {
            { new ItemStack(Items.wooden_pickaxe), new ItemStack(Items.wooden_axe), new ItemStack(Items.wooden_hoe),
                new ItemStack(Items.wooden_shovel) },
            { new ItemStack(Items.stone_pickaxe), new ItemStack(Items.stone_axe), new ItemStack(Items.stone_hoe),
                new ItemStack(Items.stone_shovel) },
            { new ItemStack(Items.iron_pickaxe), new ItemStack(Items.iron_axe), new ItemStack(Items.iron_hoe),
                new ItemStack(Items.iron_shovel) },
            { new ItemStack(Items.diamond_pickaxe), new ItemStack(Items.diamond_axe), new ItemStack(Items.diamond_hoe),
                new ItemStack(Items.diamond_shovel) } };
    }

    public static int nativeHarvestLevel(int level, String toolClass) {
        if (level < 0) return -1;
        int result = -1;
        for (ItemStack tool : Tools.LEVELS[Math.min(level, Tools.LEVELS.length - 1)]) result = Math.max(
            result,
            tool.getItem()
                .getHarvestLevel(tool, toolClass));
        return result;
    }

    private static boolean stackCanHarvest(ItemStack stack, Block block, int meta) {
        String toolClass = block.getHarvestTool(meta);
        if (toolClass != null) {
            int level = stack.getItem()
                .getHarvestLevel(stack, toolClass);
            if (level >= 0) return level >= block.getHarvestLevel(meta);
        }
        return stack.getItem()
            .canHarvestBlock(block, stack);
    }

    public static boolean canHarvest(int level, Block block, int meta) {
        if (block.getMaterial()
            .isToolNotRequired()) return true;
        for (ItemStack tool : Tools.LEVELS[Math.min(level, Tools.LEVELS.length - 1)])
            if (stackCanHarvest(tool, block, meta)) return true;
        return false;
    }

    private static void removeBlockWithDrops(EntityPlayer player, World world, ItemStack tool, ChunkCoordinates pos,
        BiPredicate<Block, Integer> filter) {
        if (tool == null || tool.getItem() == null || tool.stackSize <= 0) tool = PsiAPI.getPlayerCAD(player);
        if (!world.getChunkProvider()
            .chunkExists(pos.posX >> 4, pos.posZ >> 4)) return;
        Block block = world.getBlock(pos.posX, pos.posY, pos.posZ);
        int meta = world.getBlockMetadata(pos.posX, pos.posY, pos.posZ);
        boolean unminable = block.getBlockHardness(world, pos.posX, pos.posY, pos.posZ) == -1;
        if (!world.isRemote && !unminable
            && filter.test(block, meta)
            && !block.isAir(world, pos.posX, pos.posY, pos.posZ)) {
            ItemStack saved = player.getHeldItem();
            boolean wasChecking = doingHarvestCheck.get();
            doingHarvestCheck.set(true);
            player.inventory.setInventorySlotContents(player.inventory.currentItem, tool);
            try {
                EntityPlayerMP serverPlayer = (EntityPlayerMP) player;
                if (serverPlayer.theItemInWorldManager.tryHarvestBlock(pos.posX, pos.posY, pos.posZ))
                    serverPlayer.playerNetServerHandler.sendPacket(
                        new S28PacketEffect(
                            2001,
                            pos.posX,
                            pos.posY,
                            pos.posZ,
                            Block.getIdFromBlock(block) | meta << 12,
                            false));
            } finally {
                // Preserve Source's restoration order, also when a mod callback throws.
                doingHarvestCheck.set(wasChecking);
                player.inventory.setInventorySlotContents(player.inventory.currentItem, saved);
            }
        }
    }

    private static final class Break implements PieceBehavior {

        private final boolean sequence;
        private final List<SpellParameter> parameters;

        Break(boolean sequence) {
            this.sequence = sequence;
            SpellParameter position = new SpellParameter(POSITION, Vector3.class, false, false);
            parameters = sequence ? Collections.unmodifiableList(
                Arrays.asList(
                    position,
                    new SpellParameter(TARGET, Vector3.class, false, false),
                    new SpellParameter(MAX, Number.class, false, true)))
                : Collections.singletonList(position);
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
                metadata.addPotency(20);
                metadata.addCost(50);
            }
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata, Evaluation evaluation) {
            addToMetadata(piece, metadata);
            if (sequence) {
                Double max = (Double) evaluation.parameter(MAX);
                if (max == null || max <= 0) throw evaluation.error("psi.spellerror.nonpositivevalue");
                metadata.addPotency((int) (max * 20));
                metadata.addCost((int) (60 + (max - 1) * 35));
            }
        }

        public Object execute(PieceDocument piece, Execution execution) {
            SpellCastContext cast = execution.castContext();
            ItemStack tool = cast.getHarvestTool();
            Vector3 position = (Vector3) execution.parameter(POSITION);
            if (sequence) {
                Vector3 target = (Vector3) execution.parameter(TARGET);
                int max = ((Number) execution.parameter(MAX)).intValue();
                if (position == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
                Vector3 direction = target.copy()
                    .normalize();
                Vector3 end = position.copy()
                    .add(
                        direction.copy()
                            .multiply(max));
                for (ChunkCoordinates pos : MathHelper.getBlocksAlongRay(position, end, max)) {
                    if (!cast.isPositionInRadius(Vector3.fromBlockPos(pos)))
                        throw new SpellRuntimeException(SpellRuntimeException.OUTSIDE_RADIUS);
                    removeBlockWithDrops(cast.caster(), cast.focalPoint().worldObj, tool, pos, (block, meta) -> true);
                }
            } else {
                if (position == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
                if (!cast.isPositionInRadius(position))
                    throw new SpellRuntimeException(SpellRuntimeException.OUTSIDE_RADIUS);
                removeBlockWithDrops(
                    cast.caster(),
                    cast.focalPoint().worldObj,
                    tool,
                    position.toBlockPos(),
                    (block, meta) -> stackCanHarvest(tool, block, meta)
                        || canHarvest(PsiConfig.cadHarvestLevel(), block, meta));
            }
            return null;
        }
    }
}
