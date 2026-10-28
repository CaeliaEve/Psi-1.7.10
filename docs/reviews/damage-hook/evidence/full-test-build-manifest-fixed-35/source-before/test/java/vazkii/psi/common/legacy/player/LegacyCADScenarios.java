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
        assertNull(ModCADComponents.get("cad_colorizer_rainbow"));
        assertNull(ModCADComponents.get("cad_colorizer_psi"));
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
        ModCADComponents.definitions()
            .replaceAll(entries);
        assertEquals(14, CADComponentLookup.statValue(addonStack, EnumCADStat.COMPLEXITY));
        assertEquals(EnumCADComponent.CORE, CADComponentLookup.componentType(plain));
        assertEquals(14, CADComponentLookup.statValue(plain, EnumCADStat.COMPLEXITY));
        assertEquals(0, ((ICADComponent) iron).getCADStatValue(new ItemStack(iron), EnumCADStat.EFFICIENCY));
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
