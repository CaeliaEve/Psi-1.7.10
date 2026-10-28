package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.DataInputStream;
import java.io.File;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityEvent.EntityConstructing;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import vazkii.psi.api.cad.CADStatEvent;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.item.base.ModCADItem;

/** Real ItemStack/Forge scenarios: identity loss, raw-NBT mutation and missing event posts are regressions. */
public final class LegacyCADItemScenarios {

    static ItemStack component(String id) {
        return new ItemStack(ModCADComponents.get(id));
    }

    static ItemStack cad() {
        return ItemCAD.makeCAD(component("cad_assembly_iron"), component("cad_battery_basic"));
    }

    static ICAD api(ItemStack stack) {
        return (ICAD) stack.getItem();
    }

    static void raw(ItemStack stack, int value) {
        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
        stack.getTagCompound()
            .setInteger("storedPsi", value);
    }

    static int raw(ItemStack stack) {
        return stack.getTagCompound()
            .getInteger("storedPsi");
    }

    public static void run(String scenario, File directory) throws Exception {
        vazkii.psi.Psi psi = new vazkii.psi.Psi();
        cpw.mods.fml.common.event.FMLPreInitializationEvent init = new cpw.mods.fml.common.event.FMLPreInitializationEvent(
            new cpw.mods.fml.common.discovery.ASMDataTable(),
            directory);
        psi.preInit(init);
        psi.preInit(init);
        assertSame(ModCADItem.CAD, cpw.mods.fml.common.registry.GameRegistry.findItem("psi", "cad"));
        assertEquals(1, new ItemStack(ModCADItem.CAD).getMaxStackSize());
        if (scenario.equals("cad-slots")) slots();
        else if (scenario.equals("cad-battery")) battery();
        else if (scenario.equals("cad-events")) events();
        else throw new IllegalArgumentException(scenario);
    }

    static void slots() {
        ItemStack input = component("cad_assembly_iron");
        input.stackSize = 5;
        input.setItemDamage(7);
        input.setTagCompound(new NBTTagCompound());
        input.getTagCompound()
            .setInteger("addon", 99);
        ItemStack stack = ItemCAD.makeCAD(input, component("cad_battery_basic"));
        ICAD item = api(stack);
        assertTrue(stack.hasTagCompound(), "installed slots must be serialized");
        assertEquals(
            "psi:cad_assembly_iron",
            stack.getTagCompound()
                .getCompoundTag("psi:cad_components")
                .getString("assembly"));
        assertEquals(
            "psi:cad_battery_basic",
            stack.getTagCompound()
                .getCompoundTag("psi:cad_components")
                .getString("battery"));
        ItemStack read = item.getComponentInSlot(stack, EnumCADComponent.ASSEMBLY);
        assertEquals(1, read.stackSize);
        assertEquals(0, read.getItemDamage());
        assertFalse(read.hasTagCompound());
        assertNotSame(read, item.getComponentInSlot(stack, EnumCADComponent.ASSEMBLY));
        assertEquals(70, item.getStatValue(stack, EnumCADStat.EFFICIENCY));
        ItemStack copy = stack.copy();
        item.setCADComponent(copy, component("cad_assembly_gold"));
        assertSame(
            ModCADComponents.get("cad_assembly_iron"),
            item.getComponentInSlot(stack, EnumCADComponent.ASSEMBLY)
                .getItem());
        ItemStack empty = ItemCAD.makeCAD();
        assertNotSame(empty, ItemCAD.makeCAD());
        assertNull(item.getComponentInSlot(empty, EnumCADComponent.CORE));
        assertEquals(0, item.getStoredPsi(empty));
        assertFalse(empty.hasTagCompound());
        NBTTagCompound tag = new NBTTagCompound();
        empty.setTagCompound(tag);
        NBTTagCompound legacy = new NBTTagCompound();
        input.writeToNBT(legacy);
        tag.setTag("componentASSEMBLY", legacy);
        read = item.getComponentInSlot(empty, EnumCADComponent.ASSEMBLY);
        assertSame(input.getItem(), read.getItem());
        assertEquals(1, read.stackSize);
        assertFalse(read.hasTagCompound());
        assertEquals(0, read.getItemDamage());
        NBTTagCompound canonical = new NBTTagCompound();
        tag.setTag("psi:cad_components", canonical);
        canonical.setString("assembly", "missing:unknown");
        NBTTagCompound before = (NBTTagCompound) tag.copy();
        assertNull(item.getComponentInSlot(empty, EnumCADComponent.ASSEMBLY));
        assertEquals(before, tag);
        canonical.setInteger("assembly", 4);
        assertSame(
            input.getItem(),
            item.getComponentInSlot(empty, EnumCADComponent.ASSEMBLY)
                .getItem());
        tag.removeTag("componentASSEMBLY");
        before = (NBTTagCompound) tag.copy();
        assertNull(item.getComponentInSlot(empty, EnumCADComponent.ASSEMBLY));
        assertNull(item.getComponentInSlot(empty, EnumCADComponent.CORE));
        assertEquals(before, tag);
        item.setCADComponent(empty, null);
        input.stackSize = 0;
        item.setCADComponent(empty, input);
        assertEquals(before, tag);
    }

    static void battery() throws Exception {
        ItemStack stack = cad();
        ICAD item = api(stack);
        item.regenPsi(stack, 250);
        assertEquals(100, item.getStoredPsi(stack));
        assertEquals(30, item.consumePsi(stack, 130));
        assertEquals(0, item.getStoredPsi(stack));
        raw(stack, 150);
        NBTTagCompound before = (NBTTagCompound) stack.getTagCompound()
            .copy();
        assertEquals(100, item.getStoredPsi(stack));
        assertEquals(before, stack.getTagCompound());
        item.regenPsi(stack, 0);
        assertEquals(150, raw(stack));
        assertEquals(0, item.consumePsi(stack, 0));
        assertEquals(150, raw(stack));
        assertEquals(0, item.consumePsi(stack, 30));
        assertEquals(70, raw(stack));
        ItemStack copy = stack.copy();
        item.consumePsi(copy, 10);
        assertEquals(70, raw(stack));
        assertEquals(60, raw(copy));
        NBTTagCompound serialized = new NBTTagCompound();
        stack.writeToNBT(serialized);
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        net.minecraft.nbt.CompressedStreamTools.writeCompressed(serialized, bytes);
        ItemStack restored = ItemStack.loadItemStackFromNBT(
            net.minecraft.nbt.CompressedStreamTools
                .readCompressed(new java.io.ByteArrayInputStream(bytes.toByteArray())));
        assertEquals(70, api(restored).getStoredPsi(restored));
        api(restored).consumePsi(restored, 20);
        assertEquals(70, raw(stack));
        assertEquals(50, raw(restored));
        raw(stack, -1);
        before = (NBTTagCompound) stack.getTagCompound()
            .copy();
        assertEquals(0, item.consumePsi(stack, 100));
        assertEquals(before, stack.getTagCompound());
        ItemStack zero = ItemCAD.makeCAD();
        raw(zero, 150);
        assertEquals(0, item.getStoredPsi(zero));
        assertEquals(7, item.consumePsi(zero, 7));
        assertEquals(0, raw(zero));
        raw(stack, 10);
        item.regenPsi(stack, -20);
        assertEquals(-10, raw(stack));
        raw(stack, 10);
        assertEquals(0, item.consumePsi(stack, -5));
        assertEquals(15, raw(stack));
        raw(stack, 100);
        item.regenPsi(stack, Integer.MAX_VALUE);
        assertEquals(-2147483549, raw(stack));
        ItemStack creative = ItemCAD.makeCAD(component("cad_assembly_creative"));
        raw(creative, 150);
        before = (NBTTagCompound) creative.getTagCompound()
            .copy();
        assertEquals(-1, item.getStoredPsi(creative));
        item.regenPsi(creative, 250);
        assertEquals(0, item.consumePsi(creative, 999));
        assertEquals(before, creative.getTagCompound());
        raw(creative, -2);
        assertEquals(-2, item.getStoredPsi(creative));
        raw(stack, 10);
        BatteryWrite writer = new BatteryWrite();
        MinecraftForge.EVENT_BUS.register(writer);
        try {
            assertEquals(40, item.getStoredPsi(stack), "source queries overflow before reading raw battery");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(writer);
        }
    }

    static void events() throws Exception {
        ItemStack stack = cad();
        ICAD item = api(stack);
        CADStatEvent event = new CADStatEvent(EnumCADStat.OVERFLOW, stack, component("cad_battery_basic"), 100);
        assertFalse(event.isCancelable());
        assertNotSame(
            EntityConstructing.class.getConstructor()
                .newInstance()
                .getListenerList(),
            event.getListenerList());
        try (DataInputStream stream = new DataInputStream(
            CADStatEvent.class.getResourceAsStream("CADStatEvent.class"))) {
            assertEquals(0xCAFEBABE, stream.readInt());
            stream.readUnsignedShort();
            assertEquals(52, stream.readUnsignedShort());
        }
        try (DataInputStream stream = new DataInputStream(
            Probe.class.getResourceAsStream("LegacyCADItemScenarios$Probe.class"))) {
            assertEquals(0xCAFEBABE, stream.readInt());
            stream.readUnsignedShort();
            assertEquals(52, stream.readUnsignedShort());
        }
        assertTrue(
            CADStatEvent.class.getProtectionDomain()
                .getCodeSource()
                .getLocation()
                .toString()
                .contains("downgradeMainClasses/main"));
        Probe probe = new Probe(stack);
        MinecraftForge.EVENT_BUS.register(probe);
        try {
            assertEquals(70, item.getStatValue(stack, EnumCADStat.EFFICIENCY));
            assertEquals(70, item.getStatValue(stack, EnumCADStat.EFFICIENCY));
            assertEquals(2, probe.calls);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(probe);
        }
        ItemStack empty = ItemCAD.makeCAD();
        assertEquals(0, item.getStatValue(empty, EnumCADStat.OVERFLOW));
        assertFalse(empty.hasTagCompound());
        ItemStack creative = ItemCAD.makeCAD(component("cad_assembly_creative"));
        for (EnumCADStat stat : EnumCADStat.values()) assertEquals(
            stat == EnumCADStat.BANDWIDTH ? 9 : stat == EnumCADStat.SOCKETS ? 12 : -1,
            item.getStatValue(creative, stat));
        Override listener = new Override();
        MinecraftForge.EVENT_BUS.register(listener);
        try {
            assertEquals(80, item.getStatValue(creative, EnumCADStat.OVERFLOW));
            item.regenPsi(creative, 250);
            assertEquals(80, item.getStoredPsi(creative));
            assertEquals(20, item.consumePsi(creative, 100));
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
        assertEquals(-1, item.getStatValue(creative, EnumCADStat.OVERFLOW));
        System.out.println(
            "CAD_EVENT_EVIDENCE major=52 source=" + CADStatEvent.class.getProtectionDomain()
                .getCodeSource()
                .getLocation() + " distinctListenerList=true probePosts=" + probe.calls);
    }

    public static final class Probe {

        final ItemStack expected;
        int calls;

        Probe(ItemStack expected) {
            this.expected = expected;
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void onStat(CADStatEvent event) {
            assertSame(expected, event.getCad());
            assertEquals(EnumCADStat.EFFICIENCY, event.getStat());
            assertEquals(EnumCADComponent.ASSEMBLY, event.getStatProvider());
            assertSame(
                ModCADComponents.get("cad_assembly_iron"),
                event.getComponent()
                    .getItem());
            assertEquals(70, event.getStatValue());
            calls++;
        }
    }

    public static final class Override {

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void onStat(CADStatEvent event) {
            if (event.getStat() == EnumCADStat.OVERFLOW) {
                assertEquals(-1, event.getStatValue());
                event.setStatValue(80);
            }
        }
    }

    public static final class BatteryWrite {

        @SubscribeEvent
        public void onStat(CADStatEvent event) {
            if (event.getStat() == EnumCADStat.OVERFLOW) raw(event.getCad(), 40);
        }
    }
}
