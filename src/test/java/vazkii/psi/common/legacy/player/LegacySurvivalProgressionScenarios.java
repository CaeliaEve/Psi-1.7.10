package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.lang.reflect.Field;
import java.util.UUID;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.inventory.SlotCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;
import net.minecraft.world.chunk.storage.RegionFileCache;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.server.FMLServerHandler;
import io.netty.channel.embedded.EmbeddedChannel;
import vazkii.psi.api.cad.ICADColorizer;
import vazkii.psi.common.block.base.ModBasicBlocks;
import vazkii.psi.common.block.base.ModCADAssemblerBlock;
import vazkii.psi.common.block.base.ModProgrammerBlock;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.ItemSpellDrive;
import vazkii.psi.common.item.armor.ItemPsimetalExosuitHelmet;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.item.base.ModCADItem;
import vazkii.psi.common.item.base.ModPsiItems;
import vazkii.psi.common.item.base.ModRecipes;
import vazkii.psi.common.item.base.ModSpellItems;
import vazkii.psi.common.player.PsiPlayerProperties;
import vazkii.psi.common.spell.InfusionCrafting;
import vazkii.psi.common.spell.InfusionCrafting.Kind;
import vazkii.psi.common.spell.SpellDocument;
import vazkii.psi.common.network.PsiNetwork;
import vazkii.psi.common.network.message.MessageVisualEffect;
import vazkii.psi.fixture.runtime.EnergyServerFixture;
import vazkii.psi.fixture.runtime.PlayerFixture;

public final class LegacySurvivalProgressionScenarios {

    public static void run(String scenario, File directory) throws Exception {
        ModCADComponents.register();
        ModCADItem.register();
        ModPsiItems.register();
        if (scenario.equals("stage1b-infusion")) infusion(directory);
        else if (scenario.equals("stage1b-recipes")) recipes(directory);
        else throw new IllegalArgumentException(scenario);
    }

    private static void infusion(File directory) throws Exception {
        PsiNetwork.initialize();
        EntityPlayerMP player = EnergyServerFixture.player(directory);
        PsiPlayerProperties.attach(player);
        World world = player.worldObj;
        player.setPosition(1.5D, 64D, 1.5D);
        EmbeddedChannel transport = LegacyEnergyNetworkScenarios.transport(player);
        FMLCommonHandler common = FMLCommonHandler.instance();
        FMLServerHandler server = FMLServerHandler.instance();
        Field delegate = field(FMLCommonHandler.class, "sidedDelegate");
        Field instance = field(FMLServerHandler.class, "server");
        Object oldDelegate = delegate.get(common);
        Object oldInstance = instance.get(server);
        delegate.set(common, server);
        instance.set(server, player.mcServer);
        player.mcServer.getConfigurationManager().playerEntityList.add(player);
        try {
            EntityItem redstone = drop(player, new ItemStack(Items.redstone, 12), 1D);
            EntityItem outside = drop(player, new ItemStack(Items.redstone), 9D);
            EntityItem gold = drop(player, new ItemStack(Items.gold_ingot, 2), 2D);
            ItemStack cad = new ItemStack(ModCADItem.CAD);
            player.inventory.setInventorySlotContents(0, cad);
            ModCADItem.CAD.onItemRightClick(cad, world, player);
            assertSame(Items.redstone, redstone.getEntityItem().getItem(), "a CAD needs an assembly");
            assertNull(transport.readOutbound());

            cad = holdCad(player, "iron");
            world.isRemote = true;
            ModCADItem.CAD.onItemRightClick(cad, world, player);
            assertSame(Items.redstone, redstone.getEntityItem().getItem(), "the client must not convert drops");
            assertNull(transport.readOutbound());
            world.isRemote = false;
            ModCADItem.CAD.onItemRightClick(cad, world, player);
            assertStack(ModPsiItems.PSIDUST, 12, redstone.getEntityItem());
            assertStack(Items.redstone, 1, outside.getEntityItem());
            assertStack(Items.gold_ingot, 2, gold.getEntityItem());
            assertCraftEffect(transport, redstone);
            ModCADItem.CAD.onItemRightClick(cad, world, player);
            assertNull(transport.readOutbound(), "no visual effect without another conversion");

            EntityItem diamond = drop(player, new ItemStack(Items.diamond), 3D);
            holdCad(player, "gold");
            assertFalse(InfusionCrafting.craft(player, Kind.GREATER_INFUSION));
            assertTrue(InfusionCrafting.craft(player, Kind.INFUSION));
            assertStack(ModPsiItems.PSIMETAL, 2, gold.getEntityItem());
            assertStack(Items.diamond, 1, diamond.getEntityItem());
            assertCraftEffect(transport, gold);

            holdCad(player, "ebony_psimetal");
            EntityItem assembly = drop(player, new ItemStack(ModCADComponents.get("cad_assembly_gold")), 4D);
            assertTrue(InfusionCrafting.craft(player, Kind.GREATER_INFUSION));
            assertStack(ModPsiItems.PSIGEM, 1, diamond.getEntityItem());
            assertStack(ModCADComponents.get("cad_assembly_psimetal"), 1, assembly.getEntityItem());

            holdCad(player, "creative");
            EntityItem coal = drop(player, new ItemStack(Items.coal, 3, 0), 2D);
            EntityItem charcoal = drop(player, new ItemStack(Items.coal, 4, 1), 2D);
            EntityItem quartz = drop(player, new ItemStack(Items.quartz, 5), 2D);
            EntityItem anotherDiamond = drop(player, new ItemStack(Items.diamond), 3D);
            assertTrue(InfusionCrafting.craft(player, Kind.EBONY_IVORY), "lower recipes also work outside the End");
            assertStack(ModPsiItems.PSIGEM, 1, anotherDiamond.getEntityItem());
            assertStack(Items.coal, 3, coal.getEntityItem());
            assertStack(Items.quartz, 5, quartz.getEntityItem());

            world.provider.dimensionId = 1;
            player.dimension = 1;
            assertTrue(InfusionCrafting.craft(player, Kind.EBONY_IVORY));
            assertStack(ModPsiItems.EBONY_SUBSTANCE, 3, coal.getEntityItem());
            assertStack(Items.coal, 4, charcoal.getEntityItem());
            assertEquals(1, charcoal.getEntityItem().getItemDamage());
            assertStack(ModPsiItems.IVORY_SUBSTANCE, 5, quartz.getEntityItem());
        } finally {
            world.isRemote = false;
            world.provider.dimensionId = 0;
            player.dimension = 0;
            FMLProxyPacket packet;
            while ((packet = (FMLProxyPacket) transport.readOutbound()) != null) packet.payload().release();
            transport.finish();
            delegate.set(common, oldDelegate);
            instance.set(server, oldInstance);
            EnergyServerFixture.cleanup();
            RegionFileCache.clearRegionFileReferences();
        }
    }

    private static Field field(Class<?> type, String name) throws ReflectiveOperationException {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static ItemStack holdCad(EntityPlayer player, String tier) {
        ItemStack cad = ItemCAD.makeCAD(new ItemStack(ModCADComponents.get("cad_assembly_" + tier)));
        player.inventory.setInventorySlotContents(0, cad);
        return cad;
    }

    private static EntityItem drop(EntityPlayer player, ItemStack stack, double distance) {
        EntityItem entity = new EntityItem(player.worldObj, player.posX + distance, player.posY, player.posZ, stack);
        player.worldObj.getChunkFromBlockCoords((int) entity.posX, (int) entity.posZ);
        assertTrue(player.worldObj.spawnEntityInWorld(entity));
        return entity;
    }

    private static void assertCraftEffect(EmbeddedChannel transport, EntityItem drop) {
        FMLProxyPacket packet = assertInstanceOf(FMLProxyPacket.class, transport.readOutbound());
        try {
            assertEquals(12, packet.payload().readUnsignedByte());
            MessageVisualEffect effect = new MessageVisualEffect();
            effect.fromBytes(packet.payload());
            assertEquals(MessageVisualEffect.TYPE_CRAFT, effect.effectType());
            assertEquals(ICADColorizer.DEFAULT_SPELL_COLOR, effect.color());
            assertEquals(drop.posX, effect.x());
            assertEquals(drop.posY, effect.y());
            assertEquals(drop.posZ, effect.z());
            assertNull(transport.readOutbound());
        } finally {
            packet.payload().release();
        }
    }

    private static void recipes(File directory) {
        ModSpellItems.register();
        ModBasicBlocks.register();
        ModCADAssemblerBlock.register();
        ModProgrammerBlock.register();
        ModRecipes.register();
        World world = PlayerFixture.world(directory);
        EntityPlayer player = PlayerFixture.player(world, "crafter");
        ItemStack iron = new ItemStack(Items.iron_ingot);
        ItemStack dust = new ItemStack(ModPsiItems.PSIDUST);
        ItemStack glass = new ItemStack(Blocks.glass);
        assertStack(ModSpellItems.DETONATOR, 1, result(world,
            grid(null, new ItemStack(Blocks.stone_button), null, iron, dust, iron)));
        assertStack(ModCADComponents.get("cad_colorizer_rainbow"), 1, result(world,
            grid(null, dust, null, glass, new ItemStack(Items.glowstone_dust), glass, null, iron)));
        assertStack(ModCADComponents.get("cad_colorizer_psi"), 1, result(world,
            grid(null, dust, null, glass, dust, glass, null, iron)));

        Item[] materials = { ModPsiItems.PSIDUST, ModPsiItems.PSIMETAL, ModPsiItems.PSIGEM,
            ModPsiItems.EBONY_PSIMETAL, ModPsiItems.IVORY_PSIMETAL };
        Item[] blocks = { Item.getItemFromBlock(ModBasicBlocks.PSIDUST_BLOCK),
            Item.getItemFromBlock(ModBasicBlocks.PSIMETAL_BLOCK), Item.getItemFromBlock(ModBasicBlocks.PSIGEM_BLOCK),
            Item.getItemFromBlock(ModBasicBlocks.EBONY_PSIMETAL_BLOCK),
            Item.getItemFromBlock(ModBasicBlocks.IVORY_PSIMETAL_BLOCK) };
        for (int i = 0; i < materials.length; i++) {
            ItemStack unit = new ItemStack(materials[i]);
            InventoryCrafting compression = grid(unit, unit, unit, unit, unit, unit, unit, unit, unit);
            int matching = 0;
            for (Object entry : CraftingManager.getInstance().getRecipeList()) {
                if (((IRecipe) entry).matches(compression, world)) matching++;
            }
            assertEquals(1, matching, blocks[i].getUnlocalizedName());
            assertStack(blocks[i], 1, result(world, compression));
            assertStack(materials[i], 9, result(world, grid(new ItemStack(blocks[i]))));
        }

        ItemStack drive = new ItemStack(ModSpellItems.SPELL_DRIVE);
        SpellDocument spell = new SpellDocument("Fixture spell", new UUID(7, 13));
        ItemSpellDrive.setSpell(drive, spell);
        drive.setStackDisplayName("Keep the original");
        ItemStack blanks = new ItemStack(ModSpellItems.SPELL_BULLET_PROJECTILE, 3);
        InventoryCrafting copy = grid(null, blanks, null, drive);
        ItemStack bullet = result(world, copy);
        assertStack(ModSpellItems.SPELL_BULLET_PROJECTILE, 1, bullet);
        assertEquals(spell.uuid(), ItemSpellDrive.getSpell(bullet).uuid());
        assertNull(ItemSpellDrive.getSpell(blanks), "a preview may not program the input");
        assertNull(player.inventory.getStackInSlot(0), "a preview may not return an input");
        take(player, copy, bullet);
        assertEquals(2, copy.getStackInSlot(1).stackSize);
        assertNull(copy.getStackInSlot(3));
        assertTrue(ItemStack.areItemStacksEqual(drive, player.inventory.getStackInSlot(0)));
        ItemStack blankDrive = new ItemStack(ModSpellItems.SPELL_DRIVE);
        assertEquals(spell.uuid(), ItemSpellDrive.getSpell(result(world, grid(bullet, blankDrive))).uuid());
        assertEquals(spell.uuid(), ItemSpellDrive.getSpell(result(world, grid(drive, blankDrive))).uuid());
        assertNull(result(world, grid(drive, bullet)), "a programmed target may not be overwritten");
        assertNull(result(world, grid(drive, blanks, iron)), "extra ingredients are rejected");

        ItemPsimetalExosuitHelmet helmet = new ItemPsimetalExosuitHelmet(ItemArmor.ArmorMaterial.IRON, 0);
        GameRegistry.registerItem(helmet, "fixture_helmet", "psi");
        ItemStack armor = new ItemStack(helmet);
        armor.setItemDamage(7);
        armor.setStackDisplayName("Keep the armor");
        ItemStack sensor = new ItemStack(ModSpellItems.SENSOR_LIGHT);
        sensor.setStackDisplayName("Keep the sensor");
        ItemStack installed = result(world, grid(sensor, armor));
        assertTrue(ItemStack.areItemStacksEqual(sensor, helmet.getSensor(installed)));
        InventoryCrafting removal = grid(null, installed);
        ItemStack detached = result(world, removal);
        assertNull(helmet.getSensor(detached));
        assertEquals(7, detached.getItemDamage());
        assertEquals(armor.getDisplayName(), detached.getDisplayName());
        take(player, removal, detached);
        assertTrue(ItemStack.areItemStacksEqual(sensor, player.inventory.getStackInSlot(1)));
        assertNull(removal.getStackInSlot(1));
    }

    private static InventoryCrafting grid(ItemStack... items) {
        InventoryCrafting grid = new InventoryCrafting(new Container() {
            public boolean canInteractWith(EntityPlayer player) { return true; }
        }, 3, 3);
        for (int i = 0; i < items.length; i++) {
            if (items[i] != null) grid.setInventorySlotContents(i, items[i].copy());
        }
        return grid;
    }

    private static ItemStack result(World world, InventoryCrafting grid) {
        return CraftingManager.getInstance().findMatchingRecipe(grid, world);
    }

    private static void take(EntityPlayer player, InventoryCrafting grid, ItemStack output) {
        new SlotCrafting(player, grid, new net.minecraft.inventory.InventoryCraftResult(), 0, 0, 0)
            .onPickupFromSlot(player, output);
    }

    private static void assertStack(Item item, int count, ItemStack stack) {
        assertNotNull(stack, item.getUnlocalizedName());
        assertSame(item, stack.getItem());
        assertEquals(count, stack.stackSize);
    }
}
