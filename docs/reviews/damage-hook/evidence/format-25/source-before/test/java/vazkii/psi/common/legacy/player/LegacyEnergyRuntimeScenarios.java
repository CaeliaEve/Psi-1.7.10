package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import vazkii.psi.api.cad.CADStatEvent;
import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.RegenPsiEvent;
import vazkii.psi.common.item.ItemCAD;

/** Literal, source-worked scenarios through actual Minecraft players, CADs and Forge event dispatch. */
public final class LegacyEnergyRuntimeScenarios {

    public static void run(String scenario, File directory) throws Exception {
        // Each group shares one fresh official loader; Gradle bounds process-global bootstrap state to this suite.
        if (scenario.endsWith("-group")) {
            String[] cases = scenario.contains("regeneration")
                ? new String[] { "regen", "cancel", "infinite", "allocation" }
                : scenario.contains("hurt")
                    ? new String[] { "hurt", "hurt-live", "hurt-cancel", "hurt-loop", "hurt-overflow" }
                    : new String[] { "damage", "boundaries", "save" };
            for (String entry : cases) run("energy-runtime-" + entry, new File(directory, entry));
            return;
        }
        new vazkii.psi.Psi().preInit(
            new cpw.mods.fml.common.event.FMLPreInitializationEvent(
                new cpw.mods.fml.common.discovery.ASMDataTable(),
                directory));
        try {
            if (scenario.startsWith("energy-runtime-hurt")) hurt(scenario, directory);
            else if (scenario.equals("energy-runtime-damage")) damage(directory);
            else if (scenario.equals("energy-runtime-boundaries")) boundaries(directory);
            else if (scenario.equals("energy-runtime-save")) save(directory);
            else tick(scenario, directory);
        } finally {
            net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
            LegacyEnergyServerFixture.cleanup();
        }
        System.out.println(
            "ENERGY_RUNTIME_EVIDENCE scenario=" + scenario
                + " actual Forge events/native players; no game loop or network acceptance");
    }

    static NBTTagCompound saved(EntityPlayer player) {
        return player.getEntityData()
            .getCompoundTag("PlayerPersisted")
            .getCompoundTag("PsiData");
    }

    static void state(PsiPlayerProperties properties, int energy, int cd, boolean overflow) {
        properties.state()
            .availablePsi(energy);
        properties.state()
            .regenCooldown(cd);
        properties.state()
            .overflowed(overflow);
    }

    static void tick(String scenario, File directory) {
        EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
        PsiPlayerProperties properties = PsiPlayerProperties.attach(player);
        RecordingSync sync = new RecordingSync(player);
        RegenListener listener = new RegenListener();
        MinecraftForge.EVENT_BUS.register(listener);
        try {
            if (scenario.equals("energy-runtime-regen")) {
                // Catches missing player regeneration, cooldown decrement, overflow healing or persistence.
                state(properties, 4990, 1, true);
                PsiEnergyRuntime.tick(properties, sync);
                assertEquals(
                    5000,
                    properties.state()
                        .availablePsi());
                assertEquals(
                    0,
                    properties.state()
                        .regenCooldown());
                assertFalse(
                    properties.state()
                        .overflowed());
                assertEquals(1, listener.regens);
                assertEquals(1, sync.events.size());
                assertEquals("deduction:4990:5000:0:false", sync.events.get(0));
                assertEquals(5000, saved(player).getInteger("availablePsi"));
            } else if (scenario.equals("energy-runtime-cancel") || scenario.equals("energy-runtime-infinite")) {
                // Catches cancellation rolling back the initial cap, or applying cd/battery/save despite cancellation.
                ItemStack cad = scenario.endsWith("infinite")
                    ? ItemCAD.makeCAD(LegacyCADItemScenarios.component("cad_assembly_creative"))
                    : LegacyCADItemScenarios.cad();
                player.inventory.mainInventory[17] = cad;
                LegacyCADItemScenarios.raw(cad, 10);
                listener.cancel = true;
                state(properties, scenario.endsWith("infinite") ? 10 : 6000, 4, true);
                PsiEnergyRuntime.tick(properties, sync);
                assertEquals(
                    5000,
                    properties.state()
                        .availablePsi());
                assertEquals(
                    4,
                    properties.state()
                        .regenCooldown());
                assertTrue(
                    properties.state()
                        .overflowed());
                assertEquals(10, LegacyCADItemScenarios.raw(cad));
                assertEquals(scenario.endsWith("infinite") ? 0 : 1, listener.regens);
                assertTrue(sync.events.isEmpty());
                assertFalse(
                    player.getEntityData()
                        .hasKey("PlayerPersisted"));
                if (!scenario.endsWith("infinite")) {
                    assertSame(cad, listener.last.getCad());
                    assertSame(properties, listener.last.getPlayerData());
                    assertSame(player, listener.last.getPlayer());
                    assertEquals(5000, listener.last.getPlayerPsiCapacity());
                    assertEquals(5000, listener.last.getPlayerPsi());
                    assertEquals(4, listener.last.getPreviousRegenCooldown());
                    assertEquals(25, listener.last.getBaseRegenRate());
                    assertTrue(listener.last.wasOverflowed());
                    assertEquals(10, listener.last.getCadPsi());
                }
            } else if (scenario.equals("energy-runtime-allocation")) {
                // Catches wrong half-rate battery allocation and spurious save/sync for battery-only changes.
                ItemStack cad = LegacyCADItemScenarios.cad();
                player.inventory.mainInventory[0] = cad;
                LegacyCADItemScenarios.raw(cad, 90);
                listener.capacity = 100;
                state(properties, 100, 0, false);
                PsiEnergyRuntime.tick(properties, sync);
                assertEquals(100, LegacyCADItemScenarios.raw(cad));
                assertEquals(
                    105,
                    properties.state()
                        .availablePsi());
                assertEquals(100, listener.last.getCadPsiCapacity());
                assertEquals(90, listener.last.getCadPsi());
                assertEquals("deduction:100:105:0:false", sync.events.get(0));
                player.getEntityData()
                    .removeTag("PlayerPersisted");
                sync.events.clear();
                state(properties, 5000, 0, false);
                LegacyCADItemScenarios.raw(cad, 90);
                PsiEnergyRuntime.tick(properties, sync);
                assertEquals(100, LegacyCADItemScenarios.raw(cad));
                assertEquals(
                    5000,
                    properties.state()
                        .availablePsi());
                assertTrue(sync.events.isEmpty());
                assertFalse(
                    player.getEntityData()
                        .hasKey("PlayerPersisted"));
                // Catches recomputing/erasing an already calculated regeneration when an addon reinstates cd.
                player.inventory.mainInventory[0] = null;
                state(properties, 100, 0, false);
                listener.cooldown = 3;
                PsiEnergyRuntime.tick(properties, sync);
                assertEquals(
                    125,
                    properties.state()
                        .availablePsi());
                assertEquals(
                    3,
                    properties.state()
                        .regenCooldown());
                assertEquals("deduction:100:125:3:false", sync.events.get(0));
            } else throw new IllegalArgumentException(scenario);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
    }

    public static final class RegenListener {

        int regens;
        int capacity = Integer.MIN_VALUE;
        int cooldown = -1;
        boolean cancel;
        RegenPsiEvent last;

        @SubscribeEvent
        public void regen(RegenPsiEvent event) {
            regens++;
            last = event;
            if (cooldown >= 0) event.setRegenCooldown(cooldown);
            if (cancel) event.setCanceled(true);
        }

        @SubscribeEvent
        public void stat(CADStatEvent event) {
            if (capacity != Integer.MIN_VALUE && event.getStat() == EnumCADStat.OVERFLOW) event.setStatValue(capacity);
        }
    }

    static void hurt(String scenario, File directory) {
        EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
        PsiPlayerProperties properties = PsiPlayerProperties.attach(player);
        ItemStack cad = LegacyCADItemScenarios.cad();
        player.inventory.mainInventory[0] = cad;
        LegacyCADItemScenarios.raw(cad, 10);
        boolean loop = scenario.endsWith("loop");
        boolean initialOverflow = scenario.endsWith("overflow");
        boolean live = scenario.endsWith("live");
        boolean canceled = scenario.endsWith("cancel");
        state(properties, 20, 0, initialOverflow);
        HurtListener listener = new HurtListener(properties, initialOverflow, live, canceled);
        RecordingSync sync = new RecordingSync(player);
        MinecraftForge.EVENT_BUS.register(listener);
        try {
            // Catches marking overflow too early, cached deduction sync/save, or skipping marking canceled hurt.
            PsiEnergyRuntime.deduct(properties, 100, 7, true, false, loop, sync);
            assertEquals(1, listener.calls, "must enter actual LivingHurtEvent");
            assertEquals(loop ? 1.4F : 0.56F, listener.damage);
            assertEquals(initialOverflow, listener.overflow);
            assertEquals(
                live ? 3 : 0,
                properties.state()
                    .availablePsi());
            assertEquals(
                live ? 9 : 7,
                properties.state()
                    .regenCooldown());
            assertTrue(
                properties.state()
                    .overflowed());
            assertEquals(0, LegacyCADItemScenarios.raw(cad));
            assertEquals(canceled ? 20F : loop ? 18.6F : 19.44F, player.getHealth(), 0.00001F);
            assertEquals(2, sync.events.size());
            assertEquals("overflow:true", sync.events.get(0));
            assertEquals(live ? "deduction:20:3:9:false" : "deduction:20:0:7:false", sync.events.get(1));
            assertEquals(live ? 3 : 0, saved(player).getInteger("availablePsi"));
            assertEquals(live ? 9 : 7, saved(player).getInteger("regenCd"));
            assertTrue(saved(player).getBoolean("overflowed"));
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
    }

    public static final class HurtListener {

        final PsiPlayerProperties properties;
        final boolean initialOverflow;
        final boolean live;
        final boolean cancel;
        int calls;
        float damage;
        boolean overflow;

        HurtListener(PsiPlayerProperties properties, boolean initialOverflow, boolean live, boolean cancel) {
            this.properties = properties;
            this.initialOverflow = initialOverflow;
            this.live = live;
            this.cancel = cancel;
        }

        @SubscribeEvent
        public void hurt(LivingHurtEvent event) {
            calls++;
            damage = event.ammount;
            overflow = properties.state()
                .overflowed();
            assertSame(properties.boundPlayer(), event.entityLiving);
            assertEquals(
                0,
                properties.state()
                    .availablePsi());
            assertEquals(
                7,
                properties.state()
                    .regenCooldown());
            assertEquals(initialOverflow, overflow);
            assertEquals(0, LegacyCADItemScenarios.raw(properties.boundPlayer().inventory.mainInventory[0]));
            assertEquals("psi_overload", event.source.damageType);
            assertTrue(event.source.isUnblockable());
            assertTrue(event.source.isDamageAbsolute());
            assertEquals(0F, event.source.getHungerDamage());
            assertFalse(
                properties.boundPlayer()
                    .getEntityData()
                    .hasKey("PlayerPersisted"),
                "save must occur after hurt");
            if (live) state(properties, 3, 9, initialOverflow);
            if (cancel) event.setCanceled(true);
        }
    }

    /** Records only the runtime boundary contract, without claiming network delivery/codec coverage. */
    static final class RecordingSync implements PlayerPsiSync {

        final EntityPlayerMP owner;
        final List<String> events = new ArrayList<String>();

        RecordingSync(EntityPlayerMP owner) {
            this.owner = owner;
        }

        public void sendDeduction(EntityPlayerMP player, int previous, int current, int cooldown, boolean shatter) {
            assertSame(owner, player);
            assertFalse(player.worldObj.isRemote);
            events.add("deduction:" + previous + ":" + current + ":" + cooldown + ":" + shatter);
        }

        public void sendOverflow(EntityPlayerMP player, boolean overflowed) {
            assertSame(owner, player);
            assertFalse(player.worldObj.isRemote);
            events.add("overflow:" + overflowed);
        }
    }

    static void damage(File directory) {
        EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
        PsiPlayerProperties properties = PsiPlayerProperties.attach(player);
        ItemStack cad = LegacyCADItemScenarios.cad();
        player.inventory.mainInventory[0] = cad;
        LegacyCADItemScenarios.raw(cad, 10);
        state(properties, 200, 0, false);
        RecordingSync sync = new RecordingSync(player);
        // Catches missing shatter flag, recursive overload or paying beyond current player energy.
        PsiEnergyRuntime.damage(properties, 3F, sync);
        assertEquals(
            0,
            properties.state()
                .availablePsi());
        assertEquals(
            20,
            properties.state()
                .regenCooldown());
        assertEquals(10, LegacyCADItemScenarios.raw(cad));
        assertFalse(
            properties.state()
                .overflowed());
        assertEquals(20F, player.getHealth());
        assertEquals(1, sync.events.size());
        assertEquals("deduction:200:0:20:true", sync.events.get(0));
        assertEquals(20, saved(player).getInteger("regenCd"));
        sync.events.clear();
        player.getEntityData()
            .removeTag("PlayerPersisted");
        PsiEnergyRuntime.damage(properties, 3F, sync);
        assertTrue(sync.events.isEmpty());
        assertFalse(
            player.getEntityData()
                .hasKey("PlayerPersisted"));
    }

    static void boundaries(File directory) {
        EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
        PsiPlayerProperties properties = PsiPlayerProperties.attach(player);
        RecordingSync sync = new RecordingSync(player);
        // Catches stored=-1 early return, duplicate CAD consumption, unconditional sync/client damage/save, or owner
        // rebinding.
        ItemStack infinite = ItemCAD.makeCAD(LegacyCADItemScenarios.component("cad_assembly_creative"));
        player.inventory.mainInventory[0] = infinite;
        LegacyCADItemScenarios.raw(infinite, 10);
        state(properties, 20, 0, false);
        PsiEnergyRuntime.deduct(properties, 100, 7, true, false, false, sync);
        assertEquals(
            20,
            properties.state()
                .availablePsi());
        assertEquals(
            0,
            properties.state()
                .regenCooldown());
        assertFalse(
            properties.state()
                .overflowed());
        assertEquals(10, LegacyCADItemScenarios.raw(infinite));
        assertTrue(sync.events.isEmpty());
        assertFalse(
            player.getEntityData()
                .hasKey("PlayerPersisted"));
        ItemStack negativeStored = LegacyCADItemScenarios.cad();
        player.inventory.mainInventory[0] = negativeStored;
        LegacyCADItemScenarios.raw(negativeStored, -1);
        PsiEnergyRuntime.deduct(properties, 100, 7, true, false, false, sync);
        assertEquals(
            20,
            properties.state()
                .availablePsi());
        assertEquals(
            0,
            properties.state()
                .regenCooldown());
        assertEquals(-1, LegacyCADItemScenarios.raw(negativeStored));
        assertTrue(sync.events.isEmpty());
        assertFalse(
            player.getEntityData()
                .hasKey("PlayerPersisted"));
        ItemStack first = LegacyCADItemScenarios.cad();
        ItemStack second = LegacyCADItemScenarios.cad();
        LegacyCADItemScenarios.raw(first, 10);
        LegacyCADItemScenarios.raw(second, 10);
        player.inventory.mainInventory[0] = first;
        player.inventory.mainInventory[1] = second;
        PsiEnergyRuntime.deduct(properties, 100, 7, true, true, false, sync);
        assertEquals(10, LegacyCADItemScenarios.raw(first));
        assertEquals(10, LegacyCADItemScenarios.raw(second));
        assertEquals(
            0,
            properties.state()
                .availablePsi());
        assertFalse(
            properties.state()
                .overflowed());
        assertEquals("deduction:20:0:7:true", sync.events.get(0));
        player.inventory.mainInventory[0] = null;
        player.inventory.mainInventory[1] = null;
        state(properties, 200, 0, false);
        sync.events.clear();
        PsiEnergyRuntime.deduct(properties, 50, 7, false, false, false, sync);
        assertEquals(
            150,
            properties.state()
                .availablePsi());
        assertEquals(7, saved(player).getInteger("regenCd"));
        assertTrue(sync.events.isEmpty());
        // No CAD still overloads, while client overload updates local energy/flag without server hurt or persisted
        // storage.
        state(properties, 20, 0, false);
        PsiEnergyRuntime.deduct(properties, 100, 7, false, false, false, sync);
        assertEquals(19.36F, player.getHealth(), 0.00001F);
        assertTrue(
            properties.state()
                .overflowed());
        assertTrue(sync.events.isEmpty());
        assertTrue(saved(player).getBoolean("overflowed"));
        player.setHealth(20F);
        player.worldObj.isRemote = true;
        player.getEntityData()
            .removeTag("PlayerPersisted");
        state(properties, 20, 0, false);
        PsiEnergyRuntime.deduct(properties, 100, 7, true, false, false, sync);
        assertEquals(
            0,
            properties.state()
                .availablePsi());
        assertTrue(
            properties.state()
                .overflowed());
        assertEquals(20F, player.getHealth());
        assertTrue(sync.events.isEmpty());
        assertFalse(
            player.getEntityData()
                .hasKey("PlayerPersisted"));
        state(properties, 4990, 1, true);
        PsiEnergyRuntime.tick(properties, sync);
        assertEquals(
            5000,
            properties.state()
                .availablePsi());
        assertEquals(
            0,
            properties.state()
                .regenCooldown());
        assertFalse(
            properties.state()
                .overflowed());
        assertTrue(sync.events.isEmpty());
        assertFalse(
            player.getEntityData()
                .hasKey("PlayerPersisted"));
        player.worldObj.isRemote = false;
        EntityPlayer ordinary = LegacyPlayerFixture.player(LegacyPlayerFixture.world(directory), "ordinary");
        ordinary.setHealth(20F);
        PsiPlayerProperties ordinaryProperties = PsiPlayerProperties.attach(ordinary);
        state(ordinaryProperties, 20, 0, false);
        PsiEnergyRuntime.deduct(ordinaryProperties, 100, 7, true, false, false, sync);
        assertEquals(19.36F, ordinary.getHealth(), 0.00001F);
        assertTrue(
            ordinaryProperties.state()
                .overflowed());
        assertTrue(sync.events.isEmpty());
        PsiPlayerProperties detached = new PsiPlayerProperties();
        state(detached, 20, 0, false);
        PsiEnergyRuntime.tick(detached, sync);
        PsiEnergyRuntime.deduct(detached, 100, 7, true, false, false, sync);
        detached.save();
        assertNull(detached.boundPlayer());
        assertEquals(
            20,
            detached.state()
                .availablePsi());
        assertEquals(
            0,
            detached.state()
                .regenCooldown());
        assertFalse(
            detached.state()
                .overflowed());
    }

    static void save(File directory) {
        EntityPlayer player = LegacyPlayerFixture.player(LegacyPlayerFixture.world(directory), "save");
        PsiPlayerProperties properties = PsiPlayerProperties.attach(player);
        NBTTagCompound persisted = new NBTTagCompound();
        persisted.setString("otherMod", "keep");
        player.getEntityData()
            .setTag("PlayerPersisted", persisted);
        state(properties, 77, 9, true);
        properties.getCustomData()
            .setInteger("addon", 8);
        properties.save();
        // Catches destroying other mod keys, shallow snapshot aliases or client writes.
        assertEquals(
            "keep",
            player.getEntityData()
                .getCompoundTag("PlayerPersisted")
                .getString("otherMod"));
        NBTTagCompound snapshot = saved(player);
        assertEquals(77, snapshot.getInteger("availablePsi"));
        assertEquals(9, snapshot.getInteger("regenCd"));
        state(properties, 3, 0, false);
        properties.getCustomData()
            .setInteger("addon", 9);
        assertEquals(77, snapshot.getInteger("availablePsi"));
        assertEquals(
            8,
            snapshot.getCompoundTag("customData")
                .getInteger("addon"));
        player.worldObj.isRemote = true;
        properties.save();
        assertSame(snapshot, saved(player));
        assertEquals(77, saved(player).getInteger("availablePsi"));
        PsiPlayerProperties detached = new PsiPlayerProperties();
        detached.save();
        assertNull(detached.boundPlayer());
    }
}
