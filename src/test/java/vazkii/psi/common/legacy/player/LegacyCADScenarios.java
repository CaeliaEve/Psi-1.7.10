package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import cpw.mods.fml.common.registry.GameRegistry;
import vazkii.psi.api.cad.CADComponentDefinition;
import vazkii.psi.api.cad.CADComponentLookup;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.ICADComponent;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.fixture.runtime.EnergyServerFixture;

public final class LegacyCADScenarios {

    public static void run(String scenario, File directory) throws Exception {
        new vazkii.psi.Psi().preInit(
            new cpw.mods.fml.common.event.FMLPreInitializationEvent(
                new cpw.mods.fml.common.discovery.ASMDataTable(),
                directory));
        Item iron = ModCADComponents.get("cad_assembly_iron");
        assertNotNull(iron, "production preInit must register components");
        assertEquals("psi:cad_assembly_iron", Item.itemRegistry.getNameForObject(iron));
        assertSame(iron, GameRegistry.findItem("psi", "cad_assembly_iron"));
        ModCADComponents.register();
        assertSame(iron, ModCADComponents.get("cad_assembly_iron"));
        String[] paths = { "cad_assembly_creative", "cad_assembly_ebony_psimetal", "cad_assembly_gold",
            "cad_assembly_iron", "cad_assembly_ivory_psimetal", "cad_assembly_psimetal", "cad_battery_basic",
            "cad_battery_extended", "cad_battery_ultradense", "cad_colorizer_black", "cad_colorizer_blue",
            "cad_colorizer_brown", "cad_colorizer_cyan", "cad_colorizer_empty", "cad_colorizer_gray",
            "cad_colorizer_green", "cad_colorizer_light_blue", "cad_colorizer_light_gray", "cad_colorizer_lime",
            "cad_colorizer_magenta", "cad_colorizer_orange", "cad_colorizer_pink", "cad_colorizer_purple",
            "cad_colorizer_red", "cad_colorizer_white", "cad_colorizer_yellow", "cad_core_basic", "cad_core_conductive",
            "cad_core_hyperclocked", "cad_core_overclocked", "cad_core_radiative", "cad_socket_basic",
            "cad_socket_huge", "cad_socket_large", "cad_socket_signaling", "cad_socket_transmissive" };
        for (String path : paths) {
            Item item = ModCADComponents.get(path);
            assertNotNull(item, path);
            assertEquals("psi:" + path, Item.itemRegistry.getNameForObject(item));
            assertEquals(1, new ItemStack(item).getMaxStackSize());
            assertNotNull(CADComponentLookup.componentType(new ItemStack(item)));
        }
        assertNotNull(ModCADComponents.get("cad_colorizer_rainbow"), "Source Rainbow colorizer must be registered");
        assertNotNull(ModCADComponents.get("cad_colorizer_psi"), "Source Psi colorizer must be registered");
        colorizers(directory);
        ItemStack stack = new ItemStack(iron);
        assertEquals(EnumCADComponent.ASSEMBLY, CADComponentLookup.componentType(stack));
        assertEquals(70, CADComponentLookup.statValue(stack, EnumCADStat.EFFICIENCY));
        assertFalse(stack.hasTagCompound());
        NBTTagCompound tag = new NBTTagCompound();
        stack.writeToNBT(tag);
        ItemStack restored = ItemStack.loadItemStackFromNBT(tag);
        assertSame(iron, restored.getItem());
        assertEquals(70, CADComponentLookup.statValue(restored, EnumCADStat.EFFICIENCY));
        assertFalse(restored.hasTagCompound());
        Item ordinary = new Item();
        GameRegistry.registerItem(ordinary, "ordinary", "psi");
        ItemStack plain = new ItemStack(ordinary);
        assertNull(CADComponentLookup.componentType(plain));
        assertEquals(0, CADComponentLookup.statValue(plain, EnumCADStat.COMPLEXITY));
        assertNull(CADComponentLookup.componentType(null));
        assertEquals(0, CADComponentLookup.statValue(null, EnumCADStat.COMPLEXITY));
        stack.stackSize = 0;
        assertNull(CADComponentLookup.componentType(stack));
        assertEquals(0, CADComponentLookup.statValue(stack, EnumCADStat.EFFICIENCY));
        stack.stackSize = -1;
        assertNull(CADComponentLookup.componentType(stack));
        AddonItem addon = new AddonItem();
        GameRegistry.registerItem(addon, "addon", "psi");
        ItemStack addonStack = new ItemStack(addon);
        assertEquals(EnumCADComponent.CORE, CADComponentLookup.componentType(addonStack));
        assertEquals(77, CADComponentLookup.statValue(addonStack, EnumCADStat.COMPLEXITY));
        Map<EnumCADStat, Integer> stats = new EnumMap<>(EnumCADStat.class);
        stats.put(EnumCADStat.COMPLEXITY, 14);
        CADComponentDefinition definition = new CADComponentDefinition(EnumCADComponent.CORE, stats, null, null);
        Map<String, CADComponentDefinition> entries = new LinkedHashMap<>();
        entries.put("psi:addon", definition);
        entries.put("psi:ordinary", definition);
        entries.put(
            "psi:cad_colorizer_rainbow",
            new CADComponentDefinition(
                EnumCADComponent.DYE,
                new EnumMap<EnumCADStat, Integer>(EnumCADStat.class),
                0xFF123456,
                null));
        ModCADComponents.definitions()
            .replaceAll(entries);
        assertEquals(
            0xFF123456,
            CADComponentLookup.color(new ItemStack(ModCADComponents.get("cad_colorizer_rainbow"))),
            "explicit definitions still override dynamic item fallback");
        assertEquals(14, CADComponentLookup.statValue(addonStack, EnumCADStat.COMPLEXITY));
        assertEquals(EnumCADComponent.CORE, CADComponentLookup.componentType(plain));
        assertEquals(14, CADComponentLookup.statValue(plain, EnumCADStat.COMPLEXITY));
        assertEquals(0, ((ICADComponent) iron).getCADStatValue(new ItemStack(iron), EnumCADStat.EFFICIENCY));
    }

    // Catches frozen animation, missing craft/owner propagation, root mutation and accidental full-slot NBT storage.
    private static void colorizers(File directory) {
        vazkii.psi.common.CommonProxy previous = vazkii.psi.Psi.proxy;
        final float[] ticks = { 0F };
        vazkii.psi.Psi.proxy = new vazkii.psi.common.CommonProxy() {

            @Override
            public float colorizerTime() {
                return ticks[0];
            }
        };
        net.minecraft.entity.player.EntityPlayerMP player = EnergyServerFixture.player(directory);
        try {
            assertEquals(0F, new vazkii.psi.common.CommonProxy().colorizerTime());
            ItemStack rainbow = new ItemStack(ModCADComponents.get("cad_colorizer_rainbow"));
            ItemStack psi = new ItemStack(ModCADComponents.get("cad_colorizer_psi"));
            for (ItemStack dynamic : new ItemStack[] { rainbow, psi }) {
                String id = (String) Item.itemRegistry.getNameForObject(dynamic.getItem());
                assertNull(
                    ModCADComponents.definitions()
                        .get(id),
                    "dynamic colors must not be frozen by a builtin definition");
                assertEquals(EnumCADComponent.DYE, CADComponentLookup.componentType(dynamic));
                assertEquals(1, dynamic.getMaxStackSize());
                assertEquals(0, CADComponentLookup.statValue(dynamic, EnumCADStat.POTENCY));
                assertEquals(
                    -1,
                    dynamic.getItem()
                        .getColorFromItemStack(dynamic, 1),
                    "precolored animation is not tinted");
            }
            assertEquals(0xFFFF0000, CADComponentLookup.color(rainbow));
            assertEquals(0xFF8C8CFF, CADComponentLookup.color(psi));
            assertFalse(psi.hasTagCompound(), "color reads do not create tags");
            ticks[0] = 10F;
            assertEquals(0xFFB882FF, CADComponentLookup.color(psi));
            ticks[0] = 50F;
            assertEquals(0xFF80FF00, CADComponentLookup.color(rainbow));
            ticks[0] = 100F;
            assertEquals(0xFF00FFFF, CADComponentLookup.color(rainbow));
            ticks[0] = 200F;
            assertEquals(0xFFFF0000, CADComponentLookup.color(rainbow));

            java.util.Properties contributors = new java.util.Properties();
            contributors.setProperty("mpenergy", "#FF0000,#0000FF");
            contributors.setProperty("invalid", "#nothex");
            vazkii.psi.common.core.handler.ContributorSpellCircleHandler.load(contributors);
            assertFalse(vazkii.psi.common.core.handler.ContributorSpellCircleHandler.isContributor("invalid"));
            assertArrayEquals(
                new int[] { 0xFF13C5FF },
                vazkii.psi.common.core.handler.ContributorSpellCircleHandler.getColors("missing"));
            for (String id : new String[] { "cad_colorizer_psi", "cad_colorizer_rainbow", "cad_colorizer_red",
                "cad_colorizer_empty" }) {
                ItemStack crafted = new ItemStack(ModCADComponents.get(id));
                crafted.getItem()
                    .onCreated(crafted, player.worldObj, player);
                assertEquals(
                    "mpenergy",
                    ((vazkii.psi.api.cad.ICADColorizer) crafted.getItem()).getContributorName(crafted));
                assertEquals(
                    id.endsWith("empty") ? 2 : 3,
                    crafted.getItem()
                        .getRenderPasses(0));
            }
            ItemStack red = new ItemStack(ModCADComponents.get("cad_colorizer_red"));
            assertEquals(
                -1,
                red.getItem()
                    .getColorFromItemStack(red, 0));
            assertEquals(
                CADComponentLookup.color(red),
                red.getItem()
                    .getColorFromItemStack(red, 1));
            ItemStack empty = new ItemStack(ModCADComponents.get("cad_colorizer_empty"));
            assertEquals(
                -1,
                empty.getItem()
                    .getColorFromItemStack(empty, 1));
            assertEquals(0xFF080808, CADComponentLookup.color(empty));

            vazkii.psi.api.cad.ICADColorizer colorizer = (vazkii.psi.api.cad.ICADColorizer) psi.getItem();
            colorizer.setContributorName(psi, "MpEnErGy");
            ticks[0] = 0F;
            assertEquals(
                0x00FF0000,
                CADComponentLookup.color(psi),
                "Source exact phase preserves RGB without added alpha");
            ticks[0] = 40F;
            assertEquals(0xFFC4003A, CADComponentLookup.color(psi));
            vazkii.psi.common.item.ItemCAD item = vazkii.psi.common.item.base.ModCADItem.CAD;
            ItemStack bare = new ItemStack(item);
            assertNull(item.getComponentInSlot(bare, EnumCADComponent.DYE));
            assertFalse(bare.hasTagCompound());
            ItemStack cad = vazkii.psi.common.item.ItemCAD.makeCAD(psi);
            ItemStack rebuilt = item.getComponentInSlot(cad, EnumCADComponent.DYE);
            assertEquals(
                "",
                colorizer.getContributorName(rebuilt),
                "slots persist item identity, not supplied stack tags");
            assertFalse(rebuilt.hasTagCompound());
            item.onUpdate(cad, player.worldObj, player, 0, false);
            assertEquals(
                "mpenergy",
                cad.getTagCompound()
                    .getString("psi:psi_contributor_name"));
            cad.getTagCompound()
                .setString("psi:psi_contributor_name", "MPENERGY");
            item.onUpdate(cad, player.worldObj, player, 0, false);
            assertEquals(
                "MPENERGY",
                cad.getTagCompound()
                    .getString("psi:psi_contributor_name"),
                "same name retains casing");
            rebuilt = item.getComponentInSlot(cad, EnumCADComponent.DYE);
            assertEquals("MPENERGY", colorizer.getContributorName(rebuilt));
            colorizer.setContributorName(rebuilt, "changed");
            assertEquals("MPENERGY", colorizer.getContributorName(item.getComponentInSlot(cad, EnumCADComponent.DYE)));
            NBTTagCompound saved = cad.writeToNBT(new NBTTagCompound());
            assertEquals(
                "MPENERGY",
                colorizer.getContributorName(
                    item.getComponentInSlot(ItemStack.loadItemStackFromNBT(saved), EnumCADComponent.DYE)));
            NBTTagCompound old = new NBTTagCompound();
            old.setTag("componentDYE", psi.writeToNBT(new NBTTagCompound()));
            old.setString("psi:psi_contributor_name", "legacy");
            bare.setTagCompound(old);
            assertEquals("legacy", colorizer.getContributorName(item.getComponentInSlot(bare, EnumCADComponent.DYE)));
            item.setCADComponent(cad, new ItemStack(ModCADComponents.get("cad_core_basic")));
            assertFalse(
                item.getComponentInSlot(cad, EnumCADComponent.CORE)
                    .hasTagCompound());
            player.worldObj.isRemote = true;
            ItemStack clientCAD = vazkii.psi.common.item.ItemCAD.makeCAD(psi);
            item.onUpdate(clientCAD, player.worldObj, player, 0, true);
            assertEquals(
                "",
                clientCAD.getTagCompound()
                    .getString("psi:psi_contributor_name"));
            player.worldObj.isRemote = false;
            vazkii.psi.common.block.tile.TileConjured tile = new vazkii.psi.common.block.tile.TileConjured();
            tile.colorizer = item.getComponentInSlot(cad, EnumCADComponent.DYE);
            NBTTagCompound tileData = new NBTTagCompound();
            tile.writeToNBT(tileData);
            vazkii.psi.common.block.tile.TileConjured restored = new vazkii.psi.common.block.tile.TileConjured();
            restored.readFromNBT(tileData);
            assertEquals("MPENERGY", colorizer.getContributorName(restored.colorizer));
            assertEquals(0xFFC4003A, CADComponentLookup.color(restored.colorizer));
            restored.onDataPacket(
                null,
                (net.minecraft.network.play.server.S35PacketUpdateTileEntity) tile.getDescriptionPacket());
            colorizer.setContributorName(tile.colorizer, "changed");
            assertEquals("MPENERGY", colorizer.getContributorName(restored.colorizer));
            vazkii.psi.common.core.handler.ContributorSpellCircleHandler.load(new java.util.Properties());
            item.onUpdate(cad, player.worldObj, player, 0, false);
            assertEquals(
                "MPENERGY",
                cad.getTagCompound()
                    .getString("psi:psi_contributor_name"),
                "noncontributor never clears root");
            contributors.setProperty("mpenergy", "#00FF00");
            vazkii.psi.common.core.handler.ContributorSpellCircleHandler.load(contributors);
            cad.getTagCompound()
                .getCompoundTag("psi:cad_components")
                .removeTag("dye");
            cad.getTagCompound()
                .setString("psi:psi_contributor_name", "retained");
            item.onUpdate(cad, player.worldObj, player, 0, false);
            assertEquals(
                "retained",
                cad.getTagCompound()
                    .getString("psi:psi_contributor_name"),
                "empty dye never clears or replaces root");
        } finally {
            player.worldObj.isRemote = false;
            vazkii.psi.Psi.proxy = previous;
            vazkii.psi.common.core.handler.ContributorSpellCircleHandler.load(new java.util.Properties());
            net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
            EnergyServerFixture.cleanup();
        }
    }

    public static final class AddonItem extends Item implements ICADComponent {

        public EnumCADComponent getComponentType(ItemStack s) {
            return EnumCADComponent.CORE;
        }

        public int getCADStatValue(ItemStack s, EnumCADStat stat) {
            return 77;
        }
    }
}
