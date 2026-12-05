package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.storage.RegionFileCache;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.exosuit.PsiArmorEvent;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.api.spell.PreSpellCastEvent;
import vazkii.psi.api.spell.SpellCastEvent;
import vazkii.psi.common.block.base.ModProgrammerBlock;
import vazkii.psi.common.block.tile.TileCADAssembler;
import vazkii.psi.common.block.tile.TileProgrammer;
import vazkii.psi.common.core.handler.PsiArmorLifecycle;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.ItemSpellDrive;
import vazkii.psi.common.item.armor.ItemPsimetalArmor;
import vazkii.psi.common.item.armor.ItemPsimetalExosuitBoots;
import vazkii.psi.common.item.armor.ItemPsimetalExosuitHelmet;
import vazkii.psi.common.item.armor.ItemPsimetalExosuitLeggings;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.item.base.ModCADItem;
import vazkii.psi.common.item.base.ModPsiItems;
import vazkii.psi.common.item.base.ModSpellItems;
import vazkii.psi.common.item.tool.ItemPsimetalAxe;
import vazkii.psi.common.item.tool.ItemPsimetalPickaxe;
import vazkii.psi.common.item.tool.ItemPsimetalShovel;
import vazkii.psi.common.item.tool.ItemPsimetalSword;
import vazkii.psi.common.player.PlayerPsiState;
import vazkii.psi.common.player.PsiPlayerProperties;
import vazkii.psi.common.spell.PieceDocument;
import vazkii.psi.common.spell.SpellDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.SpellCastContext;
import vazkii.psi.common.spell.SpellContext;
import vazkii.psi.common.spell.base.BasicSpellPieces;
import vazkii.psi.fixture.runtime.EnergyServerFixture;
import vazkii.psi.fixture.runtime.PlayerFixture;

public final class LegacyPsimetalEquipmentScenarios {

    public static void run(String scenario, File directory) {
        ModCADComponents.register();
        ModCADItem.register();
        ModSpellItems.register();
        ModProgrammerBlock.register();
        WorldServer world = (WorldServer) EnergyServerFixture.player(directory).worldObj;
        world.theChunkProviderServer.loadChunk(0, 0);
        EntityPlayer player = PlayerFixture.player(world, "equipment");
        PlayerPsiState energy = PsiPlayerProperties.attach(player).state();
        energy.availablePsi(3000);
        player.inventory.setInventorySlotContents(8, ItemCAD.makeCAD(
            component("cad_assembly_psimetal"), component("cad_core_radiative"), component("cad_socket_huge")));
        Casts casts = new Casts();
        MinecraftForge.EVENT_BUS.register(casts);
        try {
            switch (scenario) {
                case "psimetal-tools":
                    tools(player, energy, casts);
                    break;
                case "psimetal-armor":
                    armor(player, energy, casts);
                    break;
                case "psimetal-light":
                    lightSensor(player, casts);
                    break;
                default:
                    throw new IllegalArgumentException(scenario);
            }
        } finally {
            MinecraftForge.EVENT_BUS.unregister(casts);
            EnergyServerFixture.cleanup();
            RegionFileCache.clearRegionFileReferences();
        }
    }

    private static void tools(EntityPlayer player, PlayerPsiState energy, Casts casts) {
        World world = player.worldObj;
        TileProgrammer programmer = placeProgrammer(world);
        Item.ToolMaterial material = Item.ToolMaterial.IRON;
        Item[] items = { new ItemPsimetalPickaxe(material), new ItemPsimetalAxe(material),
            new ItemPsimetalShovel(material), new ItemPsimetalSword(material) };
        Block[] targets = { Blocks.stone, Blocks.log, Blocks.dirt };
        Vector3[] normals = { new Vector3(0, 0, -1), new Vector3(-1, 0, 0), new Vector3(0, 1, 0) };

        TileCADAssembler assembler = new TileCADAssembler();
        ItemStack loop = new ItemStack(ModSpellItems.SPELL_BULLET_LOOP);
        ItemStack circle = new ItemStack(ModSpellItems.SPELL_BULLET_CIRCLE);
        assembler.setInventorySlotContents(TileCADAssembler.SOCKETABLE_SLOT, player.inventory.getStackInSlot(8));
        assertTrue(assembler.isItemValidForSlot(TileCADAssembler.BULLET_START, loop), "CADs still accept loopcast");
        for (int i = 0; i < items.length; i++) {
            Item item = items[i];
            ItemStack tool = new ItemStack(item);
            assertTrue(ISocketable.isSocketable(tool));
            assertTrue(ISpellAcceptor.isAcceptor(tool));
            assertFalse(ISpellAcceptor.isContainer(tool));
            ISocketable magazine = ISocketable.socketable(tool);
            assertEquals(2, magazine.getLastSlot());
            assertFalse(magazine.isItemValid(0, loop));
            magazine.setBulletInSocket(2, circle);
            assertNull(magazine.getBulletInSocket(2), "direct writes also reject CAD-only bullets");

            assembler.setInventorySlotContents(TileCADAssembler.SOCKETABLE_SLOT, tool);
            for (int slot = 0; slot < 3; slot++) {
                int index = TileCADAssembler.BULLET_START + slot;
                assertTrue(assembler.isBulletSlotEnabled(slot));
                assertFalse(assembler.isItemValidForSlot(index, loop));
                assertFalse(assembler.isItemValidForSlot(index, circle));
                assembler.setInventorySlotContents(index, loop);
                assertNull(assembler.getStackInSlot(index));
                assembler.setInventorySlotContents(index, slot == 0 ? bullet(debug("decoy", "selector_caster"))
                    : new ItemStack(ModSpellItems.SPELL_BULLET));
                assertNotNull(magazine.getBulletInSocket(slot));
            }
            assertFalse(assembler.isBulletSlotEnabled(3));
            assertSame(tool, assembler.getStackInSlotOnClosing(TileCADAssembler.SOCKETABLE_SLOT));
            magazine.setSelectedSlot(2);
            boolean sword = i == 3;
            String selector = sword ? "selector_attack_target" : "selector_block_broken";
            SpellDocument spell = debug("tool-" + i, selector);
            program(player, programmer, tool, spell);
            assertEquals(spell.name(), ISpellAcceptor.acceptor(tool).getSpell().name());
            assertEquals("decoy", ItemSpellDrive.getSpell(magazine.getBulletInSocket(0)).name());
            assertFalse(ISpellAcceptor.hasSpell(magazine.getBulletInSocket(1)));

            energy.availablePsi(3000);
            energy.regenCooldown(0);
            EntityPig pig = new EntityPig(world);
            if (sword) {
                assertTrue(item.hitEntity(tool, pig, player));
            } else {
                assertTrue(world.setBlock(8, 64, 8, targets[i]));
                aimAtBlock(player, i);
                assertTrue(item.onBlockDestroyed(tool, world, targets[i], 8, 64, 8, player));
            }
            assertEquals(i + 1, casts.completed);
            assertEquals(spell.name(), casts.last.spell.name());
            assertSame(tool, casts.last.context.tool);
            assertEquals(5, casts.before.getCooldown());
            assertEquals(0, casts.before.getParticles());
            assertEquals(0.025F, casts.before.getSound());
            assertEquals(1, tool.getItemDamage(), "vanilla durability cost still applies");
            if (sword) {
                assertSame(pig, select(selector, casts.last.context));
            } else {
                assertEquals(new Vector3(8, 64, 8), select(selector, casts.last.context));
                assertEquals(normals[i], select("selector_block_side_broken", casts.last.context));
            }
            assertRepairMaterial(tool);
            assertRepair(player, energy, tool, () -> item.onUpdate(tool, world, player, 4, false));
        }
    }

    private static void armor(EntityPlayer player, PlayerPsiState energy, Casts casts) {
        ItemPsimetalArmor boots = new ItemPsimetalExosuitBoots(ItemArmor.ArmorMaterial.IRON, 0);
        ItemStack armor = new ItemStack(boots);
        ISocketable magazine = ISocketable.socketable(armor);
        magazine.setBulletInSocket(1, new ItemStack(ModSpellItems.SPELL_BULLET));
        magazine.setSelectedSlot(1);
        player.inventory.armorInventory[0] = armor;
        assertRepairMaterial(armor);
        assertRepair(player, energy, armor, player.inventory::decrementAnimations);
        player.inventory.armorInventory[0] = null;
        player.inventory.setInventorySlotContents(0, armor);
        assertRepair(player, energy, armor, player.inventory::decrementAnimations);
        player.inventory.setInventorySlotContents(0, null);
        player.inventory.armorInventory[0] = armor;

        String counter = "selector_sucession_counter";
        SpellDocument spell = debug("armor", counter);
        program(player, placeProgrammer(player.worldObj), armor, spell);
        energy.availablePsi(3000);
        PsiArmorEvent.postJump(player);
        assertEquals(1, casts.completed);
        assertSame(armor, casts.last.context.tool);
        assertEquals(1D, select(counter, casts.last.context));
        magazine.setSelectedSlot(1);
        PsiArmorEvent.postJump(player);
        assertEquals(2, casts.completed);
        assertEquals(2, armor.getTagCompound().getInteger("timesCast"));
        assertEquals(2D, select(counter, casts.last.context));

        casts.cancel = true;
        PsiArmorEvent.postJump(player);
        assertEquals(2, casts.completed);
        assertEquals(0D, select(counter, casts.last.context));
        casts.cancel = false;
        PsiArmorEvent.postJump(player);
        assertEquals(1D, select(counter, casts.last.context));
        magazine.setSelectedSlot(2);
        assertEquals(0D, select(counter, casts.last.context));
        assertEquals("psi:textures/models/armor/psimetal_exosuit_layer_1.png",
            boots.getArmorTexture(armor, player, 0, null));
        ItemPsimetalArmor leggings = new ItemPsimetalExosuitLeggings(ItemArmor.ArmorMaterial.IRON, 0);
        assertEquals("psi:textures/models/armor/psimetal_exosuit_layer_2.png",
            leggings.getArmorTexture(new ItemStack(leggings), player, 1, null));
    }

    private static void lightSensor(EntityPlayer player, Casts casts) {
        PsiArmorLifecycle.register();
        ItemPsimetalArmor item = new ItemPsimetalExosuitHelmet(ItemArmor.ArmorMaterial.IRON, 0);
        ItemStack helmet = new ItemStack(item);
        item.setSensor(helmet, new ItemStack(ModSpellItems.SENSOR_LIGHT));
        ISocketable.socketable(helmet).setBulletInSocket(0, bullet(debug("low light", "selector_caster")));
        player.inventory.armorInventory[3] = helmet;
        player.setPosition(8.5D, 64D, 8.5D);
        player.worldObj.skylightSubtracted = 0;

        lightAndTick(player, 0, 8, 8);
        lightAndTick(player, 15, 0, 15);
        assertEquals(0, casts.completed, "daylight is bright even with no local block light");
        lightAndTick(player, 7, 0, 7);
        assertEquals(1, casts.completed);
        lightAndTick(player, 0, 7, 7);
        assertEquals(1, casts.completed, "staying in low light does not trigger a new cast");
        lightAndTick(player, 0, 8, 8);
        assertEquals(1, casts.completed);
        lightAndTick(player, 0, 7, 7);
        assertEquals(2, casts.completed, "returning from block light 8 to 7 triggers the sensor again");
    }

    private static void lightAndTick(EntityPlayer player, int sky, int block, int combined) {
        World world = player.worldObj;
        world.setLightValue(EnumSkyBlock.Sky, 8, 64, 8, sky);
        world.setLightValue(EnumSkyBlock.Block, 8, 64, 8, block);
        assertEquals(combined, world.getBlockLightValue(8, 64, 8), "fixture light level");
        FMLCommonHandler.instance().bus().post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
    }

    private static void assertRepairMaterial(ItemStack stack) {
        assertTrue(stack.getItem().getIsRepairable(stack, new ItemStack(ModPsiItems.PSIMETAL)));
        assertFalse(stack.getItem().getIsRepairable(stack, new ItemStack(Items.iron_ingot)));
    }

    private static void assertRepair(EntityPlayer player, PlayerPsiState state, ItemStack stack, Runnable update) {
        stack.setItemDamage(2);
        player.ticksExisted = 19;
        state.availablePsi(150);
        state.regenCooldown(0);
        update.run();
        assertEquals(2, stack.getItemDamage());
        player.ticksExisted = 20;
        state.availablePsi(149);
        update.run();
        assertEquals(2, stack.getItemDamage());
        assertEquals(149, state.availablePsi());
        state.availablePsi(150);
        state.regenCooldown(1);
        update.run();
        assertEquals(2, stack.getItemDamage());
        state.regenCooldown(0);
        state.overflowed(true);
        update.run();
        assertEquals(2, stack.getItemDamage());
        state.overflowed(false);
        player.worldObj.isRemote = true;
        try {
            update.run();
            assertEquals(2, stack.getItemDamage());
            assertEquals(150, state.availablePsi());
        } finally {
            player.worldObj.isRemote = false;
        }
        update.run();
        assertEquals(1, stack.getItemDamage());
        assertEquals(0, state.availablePsi());
        assertFalse(state.overflowed());
        assertEquals(0, state.regenCooldown());
    }

    private static TileProgrammer placeProgrammer(World world) {
        assertTrue(world.setBlock(4, 64, 4, ModProgrammerBlock.BLOCK));
        return assertInstanceOf(TileProgrammer.class, world.getTileEntity(4, 64, 4));
    }

    private static void program(EntityPlayer player, TileProgrammer programmer, ItemStack stack, SpellDocument spell) {
        player.setPosition(4.5D, 64D, 3.5D);
        programmer.setSpellFromEditor(player, spell);
        assertTrue(stack.getItem().onItemUse(stack, player, player.worldObj, 4, 64, 4, 2, 0.5F, 0.5F, 0));
    }

    private static void aimAtBlock(EntityPlayer player, int face) {
        double eye = player.getEyeHeight();
        player.rotationYaw = face == 1 ? -90F : 0F;
        player.rotationPitch = face == 2 ? 90F : 0F;
        player.setPosition(face == 1 ? 6D : 8.5D, (face == 2 ? 67D : 64.5D) - eye,
            face == 0 ? 6D : 8.5D);
    }

    private static ItemStack component(String id) {
        return new ItemStack(ModCADComponents.get(id));
    }

    private static ItemStack bullet(SpellDocument spell) {
        ItemStack bullet = new ItemStack(ModSpellItems.SPELL_BULLET);
        ItemSpellDrive.setSpell(bullet, spell);
        return bullet;
    }

    private static SpellDocument debug(String name, String selector) {
        SpellDocument spell = new SpellDocument(name, UUID.randomUUID());
        spell.put(4, 4, piece("trick_debug"));
        spell.put(5, 4, piece(selector));
        return spell;
    }

    private static PieceDocument piece(String id) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("key", "psi:" + id);
        if ("trick_debug".equals(id)) {
            NBTTagCompound parameters = new NBTTagCompound();
            parameters.setInteger("psi.spellparam.target", 4);
            tag.setTag("params", parameters);
        }
        return new PieceDocument(tag);
    }

    private static Object select(String id, SpellContext state) {
        return BasicSpellPieces.registry().resolve("psi:" + id).execute(piece(id), new PieceBehavior.Execution() {

            public SpellCastContext castContext() {
                return new SpellCastContext(state.caster, state.focalPoint, state.loopcastIndex, () -> state.tool, state);
            }

            public Object parameter(String name) { throw new AssertionError(name); }

            public void debug(String message) { throw new AssertionError(message); }

            public void stop() { throw new AssertionError("unexpected stop"); }
        });
    }

    public static final class Casts {

        private int completed;
        private boolean cancel;
        private PreSpellCastEvent before;
        private SpellCastEvent last;

        @SubscribeEvent
        public void before(PreSpellCastEvent event) {
            before = event;
            if (cancel) event.setCanceled(true);
        }

        @SubscribeEvent
        public void after(SpellCastEvent event) {
            completed++;
            last = event;
        }
    }
}
