package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;
import static vazkii.psi.common.legacy.player.LegacyAssemblerAndSpellScenarios.assertLoopSync;
import static vazkii.psi.common.legacy.player.LegacyAssemblerAndSpellScenarios.assertNoLoopSync;
import static vazkii.psi.common.spell.SpellParameter.Side.*;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.storage.RegionFileCache;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.gameevent.TickEvent;
import io.netty.channel.embedded.EmbeddedChannel;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.common.item.ItemSpellDrive;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.item.base.ModCADItem;
import vazkii.psi.common.item.base.ModSpellItems;
import vazkii.psi.common.legacy.player.LegacyAssemblerAndSpellScenarios.LoopcastScenario;
import vazkii.psi.common.player.PsiPlayerProperties;
import vazkii.psi.common.spell.PieceDocument;
import vazkii.psi.common.spell.SpellDocument;
import vazkii.psi.common.spell.CompiledSpell;
import vazkii.psi.common.spell.SpellCastContext;
import vazkii.psi.common.spell.SpellCompiler;
import vazkii.psi.common.spell.SpellParameter.Side;
import vazkii.psi.common.spell.SpellRuntimeException;
import vazkii.psi.common.spell.base.BasicSpellPieces;
import vazkii.psi.fixture.runtime.EnergyServerFixture;

public final class LegacySpellPieceRegressionScenarios {

    private static final int HAND = 4;
    private static final int SOURCE_Y = 68;

    public static void run(String scenario, File directory) throws Exception {
        try {
            switch (scenario) {
                case "spell-piece-regression-focused-entity":
                    focusedEntity(directory);
                    break;
                case "spell-piece-regression-break-loop-initial":
                    withLoopcastSpell(directory, "break_loop", false, LegacySpellPieceRegressionScenarios::initialBreak);
                    break;
                case "spell-piece-regression-break-loop-tick":
                    withLoopcastSpell(directory, "break_loop", true, LegacySpellPieceRegressionScenarios::indexedBreak);
                    break;
                case "spell-piece-regression-die":
                    withLoopcastSpell(directory, "die", false, LegacySpellPieceRegressionScenarios::die);
                    break;
                case "spell-piece-regression-collapse-block":
                    collapse(directory, false, false);
                    break;
                case "spell-piece-regression-collapse-sequence":
                    collapse(directory, true, false);
                    break;
                case "spell-piece-regression-collapse-drop":
                    collapse(directory, false, true);
                    break;
                default:
                    throw new IllegalArgumentException(scenario);
            }
        } finally {
            EnergyServerFixture.cleanup();
            RegionFileCache.clearRegionFileReferences();
        }
    }

    private static void focusedEntity(File directory) {
        EntityPlayerMP player = EnergyServerFixture.player(directory);
        WorldServer world = (WorldServer) player.worldObj;
        world.getChunkProvider().loadChunk(0, 0);
        player.setPositionAndRotation(8.5D, 64D, 4.5D, 0F, 0F);
        EntityPig target = new EntityPig(world);
        target.setPosition(8.5D, 65D, 8.5D);
        assertTrue(world.spawnEntityInWorld(target));

        SpellDocument spell = new SpellDocument("Focused entity", new UUID(0, 1));
        spell.put(4, 4, piece("trick_evaluate", "target", RIGHT));
        spell.put(5, 4, piece("operator_focused_entity", "target", RIGHT));
        spell.put(6, 4, piece("selector_caster"));
        CompiledSpell compiled = compile(spell);
        SpellCastContext cast = new SpellCastContext(player);
        assertSame(target, compiled.execute(cast, ignored -> {}).result(5, 4), "target in open air");

        for (int x = 7; x <= 9; x++) {
            for (int y = 64; y <= 66; y++) assertTrue(world.setBlock(x, y, 12, Blocks.stone));
        }
        target.setPosition(8.5D, 65D, 11.5D);
        assertSame(target, compiled.execute(cast, ignored -> {}).result(5, 4), "target in front of the wall");

        target.setPosition(8.5D, 65D, 13.5D);
        SpellRuntimeException occluded = assertThrows(
            SpellRuntimeException.class, () -> compiled.execute(cast, ignored -> {}), "target behind the wall");
        assertEquals(SpellRuntimeException.NULL_TARGET, occluded.getMessage());
    }

    private static void withLoopcastSpell(File directory, String trick, boolean indexed, LoopcastScenario scenario)
        throws Exception {
        ModCADComponents.register();
        ModCADItem.register();
        ModSpellItems.register();
        LegacyAssemblerAndSpellScenarios.withLoopcastPlayer(directory, (player, transport) -> {
            SpellDocument spell = new SpellDocument("Loopcast " + trick, new UUID(0, 1));
            spell.put(4, 4, piece("trick_" + trick, trick.equals("die") ? "target" : "number", TOP));
            if (indexed) {
                // At indices 0, 1 and 2, this supplies 2, 1 and 0 respectively.
                spell.put(4, 3, piece("operator_subtract", "number1", LEFT, "number2", RIGHT));
                spell.put(3, 3, number(2));
                spell.put(5, 3, piece("selector_loopcast_index"));
            } else {
                spell.put(4, 3, number(0));
            }
            // A later action reveals whether the current execution got past the control trick.
            spell.put(4, 6, piece("trick_smite", "position", RIGHT));
            spell.put(5, 6, piece("operator_entity_position", "target", RIGHT));
            spell.put(6, 6, piece("selector_caster"));

            ItemStack cad = LegacyAssemblerAndSpellScenarios.cad();
            ItemStack bullet = new ItemStack(ModSpellItems.SPELL_BULLET_LOOP);
            ItemSpellDrive.setSpell(bullet, spell);
            ISocketable.socketable(cad).setBulletInSocket(0, bullet);
            player.inventory.currentItem = HAND;
            player.inventory.setInventorySlotContents(HAND, cad);
            PsiPlayerProperties data = PsiPlayerProperties.attach(player);
            for (boolean prediction : new boolean[] { false, true }) {
                player.worldObj.isRemote = prediction;
                data.setLoopcastState(false, 0);
                data.state().availablePsi(3000);
                scenario.run(player, transport);
            }
        });
    }

    private static void initialBreak(EntityPlayerMP player, EmbeddedChannel transport) {
        int strikes = player.worldObj.weatherEffects.size();
        castLoopcast(player);
        assertLoopcastState(player, false);
        assertTransition(player, transport, false);
        tickLoopcastInterval(player);
        assertLoopcastState(player, false);
        assertNoLoopSync(transport);
        assertEquals(strikes, player.worldObj.weatherEffects.size());
    }

    private static void indexedBreak(EntityPlayerMP player, EmbeddedChannel transport) {
        int strikes = player.worldObj.weatherEffects.size();
        castLoopcast(player);
        assertLoopcastState(player, true);
        assertTransition(player, transport, true);
        assertEquals(0, PsiPlayerProperties.get(player).loopcastAmount());
        if (!player.worldObj.isRemote) assertEquals(strikes + 1, player.worldObj.weatherEffects.size());

        tickLoopcastInterval(player);
        assertLoopcastState(player, true);
        assertNoLoopSync(transport);
        assertEquals(1, PsiPlayerProperties.get(player).loopcastAmount());
        if (!player.worldObj.isRemote) assertEquals(strikes + 2, player.worldObj.weatherEffects.size());

        tickLoopcastInterval(player);
        assertLoopcastState(player, false);
        assertTransition(player, transport, false);
        if (!player.worldObj.isRemote) assertEquals(strikes + 2, player.worldObj.weatherEffects.size());
    }

    private static void die(EntityPlayerMP player, EmbeddedChannel transport) {
        int strikes = player.worldObj.weatherEffects.size();
        castLoopcast(player);
        assertLoopcastState(player, true);
        assertTransition(player, transport, true);
        for (int index = 1; index <= 2; index++) {
            tickLoopcastInterval(player);
            assertLoopcastState(player, true);
            assertEquals(index, PsiPlayerProperties.get(player).loopcastAmount());
            assertNoLoopSync(transport);
        }
        assertEquals(strikes, player.worldObj.weatherEffects.size(), "Die stops each cast before Smite");
    }

    private static void castLoopcast(EntityPlayerMP player) {
        ModCADItem.CAD.onItemRightClick(player.getHeldItem(), player.worldObj, player);
    }

    private static void tickLoopcastInterval(EntityPlayerMP player) {
        for (int tick = 0; tick < 5; tick++) {
            FMLCommonHandler.instance().bus().post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        }
    }

    private static void assertLoopcastState(EntityPlayerMP player, boolean active) {
        PsiPlayerProperties data = PsiPlayerProperties.get(player);
        assertEquals(active, data.loopcasting(), player.worldObj.isRemote ? "client prediction" : "server state");
        assertEquals(active ? HAND : 0, data.loopcastHand());
    }

    private static void assertTransition(EntityPlayerMP player, EmbeddedChannel transport, boolean active) {
        if (player.worldObj.isRemote) assertNoLoopSync(transport);
        else assertLoopSync(transport, player, active, active ? HAND : 0);
    }

    private static void collapse(File directory, boolean sequence, boolean obstructed) {
        EntityPlayerMP player = EnergyServerFixture.player(directory);
        WorldServer world = (WorldServer) player.worldObj;
        player.setPosition(5.5D, 65D, 8.5D);
        // Vanilla only updates entities with a 32 block neighborhood of loaded chunks.
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) world.getChunkProvider().loadChunk(x, z);
        }
        Block source = sequence ? Blocks.lapis_block : Blocks.diamond_block;
        int count = sequence ? 3 : 1;
        for (int x = 8; x < 8 + count; x++) {
            assertTrue(world.setBlock(x, 64, 8, Blocks.stone));
            assertTrue(world.setBlock(x, SOURCE_Y, 8, source));
        }
        if (obstructed) assertTrue(world.setBlock(8, 65, 8, Blocks.torch, 5, 3));

        SpellDocument spell = new SpellDocument("Collapse blocks", new UUID(0, 1));
        spell.put(4, 3, piece("operator_vector_construct", "x", LEFT, "y", TOP, "z", RIGHT));
        spell.put(3, 3, number(8));
        spell.put(4, 2, number(SOURCE_Y));
        spell.put(5, 3, number(8));
        if (sequence) {
            spell.put(4, 4, piece("trick_collapse_block_sequence", "position", TOP, "target", RIGHT, "max", BOTTOM));
            spell.put(5, 4, piece("operator_vector_construct", "x", RIGHT));
            spell.put(6, 4, number(1));
            spell.put(4, 5, number(count));
        } else {
            spell.put(4, 4, piece("trick_collapse_block", "position", TOP));
        }
        SpellCastContext cast = new SpellCastContext(player, player, 0, () -> new ItemStack(Items.diamond_pickaxe));
        compile(spell).execute(cast, ignored -> {});

        for (int tick = 0; tick < 40; tick++) {
            world.updateEntities();
            if (tick == 0) {
                assertEquals(count, entities(world, EntityFallingBlock.class).size(),
                    "all blocks must still be in flight after the first vanilla tick");
            }
        }
        assertTrue(entities(world, EntityFallingBlock.class).isEmpty(), "the falling blocks must have settled");
        for (int x = 8; x < 8 + count; x++) {
            assertTrue(world.isAirBlock(x, SOURCE_Y, 8), "source must stay clear at x=" + x);
            assertSame(obstructed ? Blocks.torch : source, world.getBlock(x, 65, 8), "landing at x=" + x);
        }
        List<EntityItem> drops = entities(world, EntityItem.class);
        assertEquals(obstructed ? 1 : 0, drops.size());
        if (obstructed) {
            ItemStack drop = drops.get(0).getEntityItem();
            assertSame(Item.getItemFromBlock(source), drop.getItem());
            assertEquals(1, drop.stackSize);
        }
    }

    private static <T> List<T> entities(WorldServer world, Class<T> type) {
        List<T> result = new ArrayList<>();
        for (Object entity : world.loadedEntityList) {
            if (type.isInstance(entity)) result.add(type.cast(entity));
        }
        return result;
    }

    private static CompiledSpell compile(SpellDocument spell) {
        return new SpellCompiler(BasicSpellPieces.registry()).compile(spell);
    }

    private static PieceDocument piece(String id, Object... parameters) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("key", "psi:" + id);
        NBTTagCompound inputs = new NBTTagCompound();
        for (int i = 0; i < parameters.length; i += 2) {
            inputs.setInteger("psi.spellparam." + parameters[i], ((Side) parameters[i + 1]).ordinal());
        }
        tag.setTag("params", inputs);
        return new PieceDocument(tag);
    }

    private static PieceDocument number(int value) {
        NBTTagCompound tag = piece("constant_number").data();
        tag.setString("constantValue", Integer.toString(value));
        return new PieceDocument(tag);
    }
}
