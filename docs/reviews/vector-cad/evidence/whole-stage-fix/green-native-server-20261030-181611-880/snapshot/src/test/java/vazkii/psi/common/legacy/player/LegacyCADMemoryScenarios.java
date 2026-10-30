package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import cpw.mods.fml.relauncher.Side;
import io.netty.channel.embedded.EmbeddedChannel;
import vazkii.psi.Psi;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.CADStatEvent;
import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.ICADData;
import vazkii.psi.api.cad.RegenPsiEvent;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.item.base.ModCADItem;
import vazkii.psi.common.legacy.cad.LegacyCADData;
import vazkii.psi.common.spell.SpellRuntimeException;

/** Real registered CAD stacks and native FML player ticks; no ItemStack or listener mocks. */
public final class LegacyCADMemoryScenarios {

    public static void run(String scenario, File directory) throws Exception {
        Psi psi = new Psi();
        FMLPreInitializationEvent init = new FMLPreInitializationEvent(
            new cpw.mods.fml.common.discovery.ASMDataTable(),
            directory);
        psi.preInit(init);
        psi.preInit(init);
        if (scenario.equals("cad-memory-nbt")) nbt();
        else if (scenario.equals("cad-memory-tick")) {
            try {
                tick(directory);
            } finally {
                net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
                LegacyEnergyServerFixture.cleanup();
            }
        }
        else throw new IllegalArgumentException(scenario);
        System.out.println("CAD_MEMORY_EVIDENCE scenario=" + scenario + " registered CAD/native FML tick");
    }

    private static ItemStack component(String id) {
        return new ItemStack(ModCADComponents.get(id));
    }

    private static ItemStack cadWithSocket() {
        return ItemCAD
            .makeCAD(component("cad_assembly_iron"), component("cad_battery_basic"), component("cad_socket_basic"));
    }

    private static NBTTagCompound vector(double x, double y, double z) {
        NBTTagCompound value = new NBTTagCompound();
        value.setDouble("x", x);
        value.setDouble("y", y);
        value.setDouble("z", z);
        return value;
    }

    private static void assertVector(double x, double y, double z, Vector3 value) {
        assertEquals(x, value.x);
        assertEquals(y, value.y);
        assertEquals(z, value.z);
    }

    private static void nbt() throws Exception {
        ItemStack empty = new ItemStack(ModCADItem.CAD);
        ICADData direct = new LegacyCADData(empty);
        assertEquals(0, direct.getTime());
        assertEquals(0, direct.getBattery());
        direct.setTime(0);
        direct.setBattery(0);
        assertFalse(empty.hasTagCompound(), "unchanged zero values must not allocate NBT");
        assertEquals(0, ModCADItem.CAD.getTime(empty));
        assertFalse(empty.hasTagCompound());
        ModCADItem.CAD.incrementTime(empty);
        assertEquals(1, ModCADItem.CAD.getTime(empty));
        empty.getTagCompound()
            .setInteger("time", Integer.MAX_VALUE);
        ModCADItem.CAD.incrementTime(empty);
        assertEquals(Integer.MIN_VALUE, ModCADItem.CAD.getTime(empty));

        ItemStack invalidData = new ItemStack(ModCADItem.CAD);
        invalidData.setTagCompound(new NBTTagCompound());
        invalidData.getTagCompound()
            .setInteger("addon", 91);
        NBTTagCompound invalidBefore = (NBTTagCompound) invalidData.getTagCompound()
            .copy();
        ICADData invalid = new LegacyCADData(invalidData);
        assertThrows(IndexOutOfBoundsException.class, () -> invalid.getSavedVector(-1));
        assertEquals(invalidBefore, invalidData.getTagCompound());
        assertThrows(IndexOutOfBoundsException.class, () -> invalid.setSavedVector(-1, new Vector3(1, 2, 3)));
        assertEquals(invalidBefore, invalidData.getTagCompound());
        assertThrows(NullPointerException.class, () -> invalid.setSavedVector(0, null));
        assertEquals(invalidBefore, invalidData.getTagCompound());

        CapacityListener capacity = new CapacityListener(2);
        MinecraftForge.EVENT_BUS.register(capacity);
        try {
            ItemStack unread = cadWithSocket();
            NBTTagCompound unreadBefore = (NBTTagCompound) unread.getTagCompound()
                .copy();
            Vector3 missing = ModCADItem.CAD.getStoredVector(unread, 1);
            assertVector(0, 0, 0, missing);
            missing.x = 12;
            missing.y = 13;
            missing.z = 14;
            assertVector(0, 0, 0, ModCADItem.CAD.getStoredVector(unread, 1));
            assertEquals(unreadBefore, unread.getTagCompound(), "reading unused memory must not allocate fields");

            ItemStack stack = cadWithSocket();
            NBTTagCompound root = stack.getTagCompound();
            root.setInteger("addon", 33);
            root.setInteger("storedPsi", 44);
            root.setTag("storedVector7", vector(7, 8, 9));
            Vector3 input = new Vector3(1.25, -2.5, 3.75);
            ModCADItem.CAD.setStoredVector(stack, 0, new Vector3(9, 8, 7));
            ModCADItem.CAD.setStoredVector(stack, 1, input);
            input.x = 99;
            input.y = 98;
            input.z = 97;
            Vector3 first = ModCADItem.CAD.getStoredVector(stack, 1);
            assertVector(1.25, -2.5, 3.75, first);
            first.x = -100;
            first.y = -200;
            first.z = -300;
            assertVector(1.25, -2.5, 3.75, ModCADItem.CAD.getStoredVector(stack, 1));
            assertEquals(33, root.getInteger("addon"));
            assertEquals(44, root.getInteger("storedPsi"));
            assertTrue(root.hasKey("psi:cad_components", 10));
            assertVector(7, 8, 9, new LegacyCADData(stack).getSavedVector(7));

            assertMemoryError(stack, -1);
            assertMemoryError(stack, 2);
            assertVector(9, 8, 7, ModCADItem.CAD.getStoredVector(stack, 0));

            ItemStack copy = stack.copy();
            ModCADItem.CAD.setStoredVector(copy, 1, new Vector3(10, 11, 12));
            assertVector(1.25, -2.5, 3.75, ModCADItem.CAD.getStoredVector(stack, 1));
            assertVector(10, 11, 12, ModCADItem.CAD.getStoredVector(copy, 1));

            NBTTagCompound serialized = new NBTTagCompound();
            stack.writeToNBT(serialized);
            java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
            net.minecraft.nbt.CompressedStreamTools.writeCompressed(serialized, bytes);
            ItemStack restored = ItemStack.loadItemStackFromNBT(
                net.minecraft.nbt.CompressedStreamTools
                    .readCompressed(new java.io.ByteArrayInputStream(bytes.toByteArray())));
            assertNotNull(restored);
            assertVector(1.25, -2.5, 3.75, ModCADItem.CAD.getStoredVector(restored, 1));
            ModCADItem.CAD.setStoredVector(restored, 1, new Vector3(-1, -2, -3));
            assertVector(1.25, -2.5, 3.75, ModCADItem.CAD.getStoredVector(stack, 1));
            assertEquals(
                33,
                restored.getTagCompound()
                    .getInteger("addon"));
            assertEquals(
                44,
                restored.getTagCompound()
                    .getInteger("storedPsi"));

            ItemStack legacy = cadWithSocket();
            legacy.getTagCompound()
                .setInteger("time", 41);
            legacy.getTagCompound()
                .setTag("storedVector1", vector(-4.5, 6.25, 8.75));
            assertEquals(41, ModCADItem.CAD.getTime(legacy));
            assertVector(-4.5, 6.25, 8.75, ModCADItem.CAD.getStoredVector(legacy, 1));
        } finally {
            MinecraftForge.EVENT_BUS.unregister(capacity);
        }

        capacity = new CapacityListener(-1);
        MinecraftForge.EVENT_BUS.register(capacity);
        try {
            ItemStack creative = cadWithSocket();
            assertEquals(255, ModCADItem.CAD.getMemorySize(creative));
            ModCADItem.CAD.setStoredVector(creative, 254, new Vector3(2, 5, 4));
            assertVector(2, 5, 4, ModCADItem.CAD.getStoredVector(creative, 254));
            assertMemoryError(creative, 255);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(capacity);
        }

        ItemStack noSocketCreative = ItemCAD.makeCAD(component("cad_assembly_creative"));
        assertEquals(255, ModCADItem.CAD.getMemorySize(noSocketCreative));
        ModCADItem.CAD.setStoredVector(noSocketCreative, 254, new Vector3(6, 7, 8));
        assertVector(6, 7, 8, ModCADItem.CAD.getStoredVector(noSocketCreative, 254));
        assertMemoryError(noSocketCreative, 255);

        capacity = new CapacityListener(0);
        MinecraftForge.EVENT_BUS.register(capacity);
        try {
            ItemStack none = cadWithSocket();
            NBTTagCompound before = (NBTTagCompound) none.getTagCompound()
                .copy();
            assertMemoryError(none, 0);
            assertEquals(before, none.getTagCompound());
        } finally {
            MinecraftForge.EVENT_BUS.unregister(capacity);
        }
    }

    private static void assertMemoryError(ItemStack stack, int slot) {
        NBTTagCompound before = stack.hasTagCompound() ? (NBTTagCompound) stack.getTagCompound()
            .copy() : null;
        SpellRuntimeException set = assertThrows(
            SpellRuntimeException.class,
            () -> ModCADItem.CAD.setStoredVector(stack, slot, new Vector3(1, 2, 3)));
        assertEquals("psi.spellerror.memoryoutofbounds", set.getMessage());
        SpellRuntimeException get = assertThrows(
            SpellRuntimeException.class,
            () -> ModCADItem.CAD.getStoredVector(stack, slot));
        assertEquals("psi.spellerror.memoryoutofbounds", get.getMessage());
        if (before == null) assertFalse(stack.hasTagCompound());
        else assertEquals(before, stack.getTagCompound());
    }

    private static void tick(File directory) throws Exception {
        assertFalse(PsiAPI.canCADBeUpdated(null));

        // Catches a regression that skips CAD clocks only for native SERVER player ticks.
        EntityPlayerMP server = LegacyEnergyServerFixture.player(new File(directory, "server"));
        PsiPlayerProperties.attach(server);
        PsiPlayerAttributes.register(server);
        EmbeddedChannel serverChannel = LegacyEnergyNetworkScenarios.transport(server);
        ItemStack serverCad = new ItemStack(ModCADItem.CAD);
        server.inventory.setInventorySlotContents(0, serverCad);
        assertTrue(PsiAPI.canCADBeUpdated(server));
        TickSideListener serverTicks = new TickSideListener(server);
        FMLCommonHandler.instance()
            .bus()
            .register(serverTicks);
        try {
            FMLCommonHandler.instance()
                .onPlayerPreTick(server);
            assertEquals(Side.SERVER, serverTicks.startSide, "server PRE must be a native SERVER event");
            assertEquals(1, serverTicks.starts);
            assertEquals(0, ModCADItem.CAD.getTime(serverCad));
            FMLCommonHandler.instance()
                .onPlayerPostTick(server);
            assertEquals(Side.SERVER, serverTicks.endSide, "server END must be a native SERVER event");
            assertEquals(1, serverTicks.ends);
            assertEquals(1, ModCADItem.CAD.getTime(serverCad));
            FMLProxyPacket packet = (FMLProxyPacket) serverChannel.readOutbound();
            assertNotNull(packet, "uncanceled server regeneration must use the native owner channel");
            try {
                assertEquals(
                    1,
                    packet.payload()
                        .readUnsignedByte());
            } finally {
                packet.payload()
                    .release();
            }
            assertNull(serverChannel.readOutbound());
        } finally {
            FMLCommonHandler.instance()
                .bus()
                .unregister(serverTicks);
            serverChannel.finish();
            LegacyEnergyServerFixture.cleanup();
        }

        EntityPlayer client = player(new File(directory, "client"), "client", true);
        ItemStack clientCad = new ItemStack(ModCADItem.CAD);
        client.inventory.setInventorySlotContents(0, clientCad);
        TickSideListener clientTicks = new TickSideListener(client);
        FMLCommonHandler.instance()
            .bus()
            .register(clientTicks);
        try {
            FMLCommonHandler.instance()
                .onPlayerPreTick(client);
            assertEquals(Side.CLIENT, clientTicks.startSide, "client PRE must be a native CLIENT event");
            assertEquals(1, clientTicks.starts);
            assertEquals(0, ModCADItem.CAD.getTime(clientCad));
            FMLCommonHandler.instance()
                .onPlayerPostTick(client);
            assertEquals(Side.CLIENT, clientTicks.endSide, "client END must be a native CLIENT event");
            assertEquals(1, clientTicks.ends);
            assertEquals(1, ModCADItem.CAD.getTime(clientCad));
        } finally {
            FMLCommonHandler.instance()
                .bus()
                .unregister(clientTicks);
        }

        EntityPlayer inventory = player(new File(directory, "inventory"), "inventory", false);
        ItemStack inventoryCad = new ItemStack(ModCADItem.CAD);
        inventory.inventory.setInventorySlotContents(17, inventoryCad);
        assertFalse(PsiAPI.canCADBeUpdated(inventory));
        FMLCommonHandler.instance()
            .onPlayerPostTick(inventory);
        assertEquals(0, ModCADItem.CAD.getTime(inventoryCad));
        inventory.openContainer = null;
        assertTrue(PsiAPI.canCADBeUpdated(inventory));
        FMLCommonHandler.instance()
            .onPlayerPostTick(inventory);
        assertEquals(1, ModCADItem.CAD.getTime(inventoryCad));

        EntityPlayer armor = player(new File(directory, "armor"), "armor", false);
        ItemStack armorCad = new ItemStack(ModCADItem.CAD);
        armor.inventory.armorInventory[0] = armorCad;
        assertEquals(36, PsiAPI.getPlayerCADSlot(armor));
        assertFalse(PsiAPI.canCADBeUpdated(armor));
        FMLCommonHandler.instance()
            .onPlayerPostTick(armor);
        assertEquals(0, ModCADItem.CAD.getTime(armorCad));

        EntityPlayer duplicate = player(new File(directory, "duplicate"), "duplicate", false);
        ItemStack first = new ItemStack(ModCADItem.CAD);
        ItemStack second = new ItemStack(ModCADItem.CAD);
        duplicate.inventory.setInventorySlotContents(0, first);
        duplicate.inventory.setInventorySlotContents(1, second);
        assertNull(PsiAPI.getPlayerCAD(duplicate));
        assertEquals(-1, PsiAPI.getPlayerCADSlot(duplicate));
        assertTrue(PsiAPI.canCADBeUpdated(duplicate), "source query treats slot -1 as below hotbar");
        FMLCommonHandler.instance()
            .onPlayerPostTick(duplicate);
        assertEquals(0, ModCADItem.CAD.getTime(first));
        assertEquals(0, ModCADItem.CAD.getTime(second));

        EntityPlayer noCad = player(new File(directory, "none"), "none", false);
        assertEquals(-1, PsiAPI.getPlayerCADSlot(noCad));
        assertTrue(PsiAPI.canCADBeUpdated(noCad));
        FMLCommonHandler.instance()
            .onPlayerPostTick(noCad);

        EntityPlayerMP ordered = LegacyEnergyServerFixture.player(new File(directory, "ordered"));
        PsiPlayerProperties.attach(ordered);
        PsiPlayerAttributes.register(ordered);
        EmbeddedChannel orderedChannel = LegacyEnergyNetworkScenarios.transport(ordered);
        ItemStack orderedCad = new ItemStack(ModCADItem.CAD);
        ordered.inventory.setInventorySlotContents(0, orderedCad);
        PsiPlayerProperties properties = PsiPlayerProperties.get(ordered);
        properties.state()
            .availablePsi(0);
        ClockedRegenListener listener = new ClockedRegenListener(orderedCad);
        TickSideListener orderedTicks = new TickSideListener(ordered);
        MinecraftForge.EVENT_BUS.register(listener);
        FMLCommonHandler.instance()
            .bus()
            .register(orderedTicks);
        try {
            FMLCommonHandler.instance()
                .onPlayerPreTick(ordered);
            assertEquals(Side.SERVER, orderedTicks.startSide, "ordered PRE must be a native SERVER event");
            assertEquals(1, orderedTicks.starts);
            assertEquals(0, ModCADItem.CAD.getTime(orderedCad));
            assertEquals(0, listener.calls, "PRE must not regenerate energy");
            FMLCommonHandler.instance()
                .onPlayerPostTick(ordered);
            assertEquals(Side.SERVER, orderedTicks.endSide, "ordered END must be a native SERVER event");
            assertEquals(1, orderedTicks.ends);
            assertEquals(1, listener.calls);
            assertEquals(1, listener.observedTime, "CAD time must advance before regeneration listeners run");
            assertEquals(1, ModCADItem.CAD.getTime(orderedCad), "canceling regeneration must not undo CAD time");
            assertEquals(
                0,
                properties.state()
                    .availablePsi());
            assertNull(orderedChannel.readOutbound(), "canceled regeneration must not synchronize an energy change");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
            FMLCommonHandler.instance()
                .bus()
                .unregister(orderedTicks);
            orderedChannel.finish();
            LegacyEnergyServerFixture.cleanup();
        }
    }

    private static EntityPlayer player(File directory, String name, boolean remote) {
        World world = LegacyPlayerFixture.world(directory);
        world.isRemote = remote;
        EntityPlayer player = LegacyPlayerFixture.player(world, name);
        PsiPlayerProperties.attach(player);
        PsiPlayerAttributes.register(player);
        return player;
    }

    public static final class CapacityListener {

        private final int capacity;

        CapacityListener(int capacity) {
            this.capacity = capacity;
        }

        @SubscribeEvent
        public void stat(CADStatEvent event) {
            if (event.getStat() == EnumCADStat.SAVED_VECTORS) event.setStatValue(capacity);
        }
    }

    public static final class ClockedRegenListener {

        private final ItemStack cad;
        int calls;
        int observedTime = -1;

        ClockedRegenListener(ItemStack cad) {
            this.cad = cad;
        }

        @SubscribeEvent
        public void regen(RegenPsiEvent event) {
            if (event.getCad() != cad) return;
            calls++;
            observedTime = ModCADItem.CAD.getTime(cad);
            event.setCanceled(true);
        }
    }

    public static final class TickSideListener {

        private final EntityPlayer player;
        Side startSide;
        Side endSide;
        int starts;
        int ends;

        TickSideListener(EntityPlayer player) {
            this.player = player;
        }

        @SubscribeEvent
        public void tick(TickEvent.PlayerTickEvent event) {
            if (event.player != player) return;
            if (event.phase == TickEvent.Phase.START) {
                startSide = event.side;
                starts++;
            } else {
                endSide = event.side;
                ends++;
            }
        }
    }
}
