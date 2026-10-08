# Task 2 review package
BASE=514b6d1a440c7d498ea78947506cd5d67104bb8f
HEAD=d006f973a0f37b3c9e12a6530232578755e3565c

d006f97 feat: apply cancellable regeneration and ordered overload damage

 build.gradle.kts                                   |   4 +
 .../java/vazkii/psi/api/cad/RegenPsiEvent.java     | 141 ++++++
 .../psi/common/legacy/player/PlayerPsiSync.java    |  10 +
 .../psi/common/legacy/player/PsiEnergyRuntime.java |  89 ++++
 .../common/legacy/player/PsiPlayerProperties.java  |  10 +
 .../player/LegacyEnergyRuntimeScenarios.java       | 541 +++++++++++++++++++++
 .../legacy/player/LegacyEnergyServerFixture.java   | 171 +++++++
 .../legacy/player/LegacyForgeFixtureRuntime.java   |   4 +
 .../common/legacy/player/PsiEnergyRuntimeTest.java |  31 ++
 9 files changed, 1001 insertions(+)

diff --git a/build.gradle.kts b/build.gradle.kts
index 62af0ab..2391cee 100644
--- a/build.gradle.kts
+++ b/build.gradle.kts
@@ -53,14 +53,18 @@ tasks.withType<Test>().configureEach {
     // outputs; on the first clean build this makes the convention skip tests.
     // Use compiler output providers and the native build JDK for unit tests.
     val compiledTests = tasks.named<JavaCompile>("compileTestJava").flatMap { it.destinationDirectory }
     val compiledMain = tasks.named<JavaCompile>("compileJava").flatMap { it.destinationDirectory }
     testClassesDirs = files(compiledTests)
     classpath = files(compiledTests, compiledMain) + sourceSets["test"].runtimeClasspath
     javaLauncher.set(javaToolchains.launcherFor {
         languageVersion.set(JavaLanguageVersion.of(25))
     })
     maxParallelForks = 1
+    // Each fresh Forge bootstrap installs process-wide FML print streams and
+    // Log4j shutdown hooks that retain its LaunchClassLoader until JVM exit.
+    // Bound that lifetime to one test class without weakening tests or increasing heap.
+    forkEvery = 1
     minHeapSize = "16m"
     maxHeapSize = "128m"
     jvmArgs("-XX:+UseSerialGC")
 }
diff --git a/src/main/java/vazkii/psi/api/cad/RegenPsiEvent.java b/src/main/java/vazkii/psi/api/cad/RegenPsiEvent.java
new file mode 100644
index 0000000..ceff074
--- /dev/null
+++ b/src/main/java/vazkii/psi/api/cad/RegenPsiEvent.java
@@ -0,0 +1,141 @@
+package vazkii.psi.api.cad;
+
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.item.ItemStack;
+
+import cpw.mods.fml.common.eventhandler.Cancelable;
+import cpw.mods.fml.common.eventhandler.Event;
+import vazkii.psi.common.legacy.player.PsiPlayerProperties;
+import vazkii.psi.common.legacy.player.PsiRegeneration;
+
+/** Cancellable snapshot of one regeneration tick; modifiers preserve source numeric ordering. */
+@Cancelable
+public class RegenPsiEvent extends Event {
+
+    private final EntityPlayer player;
+    private final PsiPlayerProperties playerData;
+    private final ItemStack cad;
+    private final PsiRegeneration regeneration;
+
+    public RegenPsiEvent(EntityPlayer player, PsiPlayerProperties playerData, ItemStack cad) {
+        int capacity = playerData.getTotalPsi();
+        int current = playerData.state()
+            .availablePsi();
+        int rate = playerData.getRegenPerTick();
+        boolean overflow = playerData.state()
+            .overflowed();
+        int cooldown = playerData.state()
+            .regenCooldown();
+        int cadCapacity = 0;
+        int stored = 0;
+        if (cad != null) {
+            ICAD item = (ICAD) cad.getItem();
+            cadCapacity = item.getStatValue(cad, EnumCADStat.OVERFLOW);
+            stored = item.getStoredPsi(cad);
+        }
+        this.player = player;
+        this.playerData = playerData;
+        this.cad = cad;
+        regeneration = new PsiRegeneration(capacity, current, cadCapacity, stored, overflow, cooldown, rate);
+    }
+
+    public EntityPlayer getPlayer() {
+        return player;
+    }
+
+    public PsiPlayerProperties getPlayerData() {
+        return playerData;
+    }
+
+    public ItemStack getCad() {
+        return cad;
+    }
+
+    public int getPlayerPsiCapacity() {
+        return regeneration.getPlayerPsiCapacity();
+    }
+
+    public int getPlayerPsi() {
+        return regeneration.getPlayerPsi();
+    }
+
+    public int getCadPsiCapacity() {
+        return regeneration.getCadPsiCapacity();
+    }
+
+    public int getCadPsi() {
+        return regeneration.getCadPsi();
+    }
+
+    public int getBaseRegenRate() {
+        return regeneration.getBaseRegenRate();
+    }
+
+    public int getPreviousRegenCooldown() {
+        return regeneration.getPreviousRegenCooldown();
+    }
+
+    public boolean wasOverflowed() {
+        return regeneration.wasOverflowed();
+    }
+
+    public int getRegenRate() {
+        return regeneration.getRegenRate();
+    }
+
+    public int getRegenCooldown() {
+        return regeneration.getRegenCooldown();
+    }
+
+    public int getPlayerRegen() {
+        return regeneration.getPlayerRegen();
+    }
+
+    public int getCadRegen() {
+        return regeneration.getCadRegen();
+    }
+
+    public int getCadRegenCost() {
+        return regeneration.getCadRegenCost();
+    }
+
+    public boolean willHealOverflow() {
+        return regeneration.willHealOverflow();
+    }
+
+    public int getMaxPlayerRegen() {
+        return regeneration.getMaxPlayerRegen();
+    }
+
+    public int getMaxCadRegen() {
+        return regeneration.getMaxCadRegen();
+    }
+
+    public boolean willRegenCadFirst() {
+        return regeneration.willRegenCadFirst();
+    }
+
+    public void setRegenCooldown(int regenCooldown) {
+        regeneration.setRegenCooldown(regenCooldown);
+    }
+
+    public void addRegen(int amount) {
+        regeneration.addRegen(amount);
+    }
+
+    public void removeRegen(int amount) {
+        regeneration.removeRegen(amount);
+    }
+
+    public void setMaxPlayerRegen(int maxPlayerRegen) {
+        regeneration.setMaxPlayerRegen(maxPlayerRegen);
+    }
+
+    public void setMaxCadRegen(int maxCadRegen) {
+        regeneration.setMaxCadRegen(maxCadRegen);
+    }
+
+    public void regenCadFirst(boolean regenCadFirst) {
+        regeneration.regenCadFirst(regenCadFirst);
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PlayerPsiSync.java b/src/main/java/vazkii/psi/common/legacy/player/PlayerPsiSync.java
new file mode 100644
index 0000000..534b586
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/legacy/player/PlayerPsiSync.java
@@ -0,0 +1,10 @@
+package vazkii.psi.common.legacy.player;
+
+import net.minecraft.entity.player.EntityPlayerMP;
+
+public interface PlayerPsiSync {
+
+    void sendDeduction(EntityPlayerMP player, int previous, int current, int cooldown, boolean shatter);
+
+    void sendOverflow(EntityPlayerMP player, boolean overflowed);
+}
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyRuntime.java b/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyRuntime.java
new file mode 100644
index 0000000..625f646
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyRuntime.java
@@ -0,0 +1,89 @@
+package vazkii.psi.common.legacy.player;
+
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.entity.player.EntityPlayerMP;
+import net.minecraft.item.ItemStack;
+import net.minecraftforge.common.MinecraftForge;
+
+import vazkii.psi.api.PsiAPI;
+import vazkii.psi.api.cad.EnumCADStat;
+import vazkii.psi.api.cad.ICAD;
+import vazkii.psi.api.cad.RegenPsiEvent;
+
+/** Applies source-ordered energy changes to the bound player, unique CAD, Forge events and server snapshot. */
+public final class PsiEnergyRuntime {
+
+    private PsiEnergyRuntime() {}
+
+    public static void tick(PsiPlayerProperties properties, PlayerPsiSync sync) {
+        EntityPlayer player = properties.boundPlayer();
+        if (player == null) return;
+        PlayerPsiState state = properties.state();
+        int max = properties.getTotalPsi();
+        state.availablePsi(Math.min(max, state.availablePsi()));
+        ItemStack stack = PsiAPI.getPlayerCAD(player);
+        ICAD cad = stack == null ? null : (ICAD) stack.getItem();
+        if (cad != null && cad.getStatValue(stack, EnumCADStat.OVERFLOW) == -1) {
+            state.availablePsi(max);
+            return;
+        }
+        RegenPsiEvent event = new RegenPsiEvent(player, properties, stack);
+        if (MinecraftForge.EVENT_BUS.post(event)) return;
+        if (cad != null) cad.regenPsi(stack, event.getCadRegen());
+        boolean anyChange = state.availablePsi() != max && event.getPlayerRegen() > 0;
+        int previous = state.availablePsi();
+        state.availablePsi(Math.min(max, state.availablePsi() + event.getPlayerRegen()));
+        if (state.overflowed() && event.willHealOverflow()) {
+            anyChange = true;
+            state.overflowed(false);
+        }
+        if (state.regenCooldown() != event.getRegenCooldown()) anyChange = true;
+        state.regenCooldown(event.getRegenCooldown());
+        if (anyChange) {
+            if (!player.worldObj.isRemote && player instanceof EntityPlayerMP) sync
+                .sendDeduction((EntityPlayerMP) player, previous, state.availablePsi(), state.regenCooldown(), false);
+            properties.save();
+        }
+    }
+
+    public static void deduct(PsiPlayerProperties properties, int amount, int cooldown, boolean syncRequested,
+        boolean shatter, boolean loopcasting, PlayerPsiSync sync) {
+        PlayerPsiState state = properties.state();
+        int previous = state.availablePsi();
+        EntityPlayer player = properties.boundPlayer();
+        if (player == null) return;
+        ItemStack stack = PsiAPI.getPlayerCAD(player);
+        ICAD cad = stack == null ? null : (ICAD) stack.getItem();
+        int stored = cad == null ? 0 : cad.getStoredPsi(stack);
+        if (cad != null && stored == -1) return;
+        PsiEnergyDeduction.Result payment = PsiEnergyDeduction.prepare(
+            state,
+            amount,
+            cooldown,
+            stored,
+            cad == null ? null : requested -> cad.consumePsi(stack, requested),
+            loopcasting,
+            shatter);
+        if (payment.becameOverflowed()) {
+            if (!player.worldObj.isRemote) player.attackEntityFrom(
+                new net.minecraft.util.DamageSource("psi_overload").setDamageBypassesArmor()
+                    .setDamageIsAbsolute(),
+                payment.overflowDamage());
+            state.overflowed(true);
+            if (syncRequested && !player.worldObj.isRemote && player instanceof EntityPlayerMP)
+                sync.sendOverflow((EntityPlayerMP) player, true);
+        }
+        if (syncRequested && !player.worldObj.isRemote && player instanceof EntityPlayerMP)
+            sync.sendDeduction((EntityPlayerMP) player, previous, state.availablePsi(), state.regenCooldown(), shatter);
+        properties.save();
+    }
+
+    public static void damage(PsiPlayerProperties properties, float amount, PlayerPsiSync sync) {
+        int deduction = PsiEnergyDeduction.damageDeduction(
+            properties.getTotalPsi(),
+            properties.state()
+                .availablePsi(),
+            amount);
+        if (deduction > 0) deduct(properties, deduction, 20, true, true, false, sync);
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java
index ca6914d..0a4189d 100644
--- a/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java
+++ b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java
@@ -51,20 +51,30 @@ public final class PsiPlayerProperties implements IExtendedEntityProperties {
             }
         }
         state = loaded;
     }
 
     /** Mutable owner data. The state's public accessor still returns an isolated copy. */
     public NBTTagCompound getCustomData() {
         return state.customDataForOwner();
     }
 
+    /** Explicit server snapshot; Forge IEEP serialization remains the canonical persistence path. */
+    public void save() {
+        EntityPlayer player = boundPlayer();
+        if (player == null || player.worldObj.isRemote) return;
+        NBTTagCompound entityData = player.getEntityData();
+        NBTTagCompound persisted = entityData.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
+        persisted.setTag("PsiData", state.write());
+        entityData.setTag(EntityPlayer.PERSISTED_NBT_TAG, persisted);
+    }
+
     public int getTotalPsi() {
         return PsiPlayerAttributes.totalPsi(boundPlayer());
     }
 
     public int getRegenPerTick() {
         return PsiPlayerAttributes.regenPerTick(boundPlayer());
     }
 
     public void copyFrom(PsiPlayerProperties source) {
         state = source.state.copy();
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyRuntimeScenarios.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyRuntimeScenarios.java
new file mode 100644
index 0000000..84c2904
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyRuntimeScenarios.java
@@ -0,0 +1,541 @@
+package vazkii.psi.common.legacy.player;
+
+import static org.junit.jupiter.api.Assertions.*;
+
+import java.io.File;
+import java.util.ArrayList;
+import java.util.List;
+
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.entity.player.EntityPlayerMP;
+import net.minecraft.item.ItemStack;
+import net.minecraft.nbt.NBTTagCompound;
+import net.minecraftforge.common.MinecraftForge;
+import net.minecraftforge.event.entity.living.LivingHurtEvent;
+
+import cpw.mods.fml.common.eventhandler.SubscribeEvent;
+import vazkii.psi.api.cad.CADStatEvent;
+import vazkii.psi.api.cad.EnumCADStat;
+import vazkii.psi.api.cad.RegenPsiEvent;
+import vazkii.psi.common.item.ItemCAD;
+
+/** Literal, source-worked scenarios through actual Minecraft players, CADs and Forge event dispatch. */
+public final class LegacyEnergyRuntimeScenarios {
+
+    public static void run(String scenario, File directory) throws Exception {
+        // Each group shares one fresh official loader; Gradle bounds process-global bootstrap state to this suite.
+        if (scenario.endsWith("-group")) {
+            String[] cases = scenario.contains("regeneration")
+                ? new String[] { "regen", "cancel", "infinite", "allocation" }
+                : scenario.contains("hurt")
+                    ? new String[] { "hurt", "hurt-live", "hurt-cancel", "hurt-loop", "hurt-overflow" }
+                    : new String[] { "damage", "boundaries", "save" };
+            for (String entry : cases) run("energy-runtime-" + entry, new File(directory, entry));
+            return;
+        }
+        new vazkii.psi.Psi().preInit(
+            new cpw.mods.fml.common.event.FMLPreInitializationEvent(
+                new cpw.mods.fml.common.discovery.ASMDataTable(),
+                directory));
+        try {
+            if (scenario.startsWith("energy-runtime-hurt")) hurt(scenario, directory);
+            else if (scenario.equals("energy-runtime-damage")) damage(directory);
+            else if (scenario.equals("energy-runtime-boundaries")) boundaries(directory);
+            else if (scenario.equals("energy-runtime-save")) save(directory);
+            else tick(scenario, directory);
+        } finally {
+            net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
+            LegacyEnergyServerFixture.cleanup();
+        }
+        System.out.println(
+            "ENERGY_RUNTIME_EVIDENCE scenario=" + scenario
+                + " actual Forge events/native players; no game loop or network acceptance");
+    }
+
+    static NBTTagCompound saved(EntityPlayer player) {
+        return player.getEntityData()
+            .getCompoundTag("PlayerPersisted")
+            .getCompoundTag("PsiData");
+    }
+
+    static void state(PsiPlayerProperties properties, int energy, int cd, boolean overflow) {
+        properties.state()
+            .availablePsi(energy);
+        properties.state()
+            .regenCooldown(cd);
+        properties.state()
+            .overflowed(overflow);
+    }
+
+    static void tick(String scenario, File directory) {
+        EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
+        PsiPlayerProperties properties = PsiPlayerProperties.attach(player);
+        RecordingSync sync = new RecordingSync(player);
+        RegenListener listener = new RegenListener();
+        MinecraftForge.EVENT_BUS.register(listener);
+        try {
+            if (scenario.equals("energy-runtime-regen")) {
+                // Catches missing player regeneration, cooldown decrement, overflow healing or persistence.
+                state(properties, 4990, 1, true);
+                PsiEnergyRuntime.tick(properties, sync);
+                assertEquals(
+                    5000,
+                    properties.state()
+                        .availablePsi());
+                assertEquals(
+                    0,
+                    properties.state()
+                        .regenCooldown());
+                assertFalse(
+                    properties.state()
+                        .overflowed());
+                assertEquals(1, listener.regens);
+                assertEquals(1, sync.events.size());
+                assertEquals("deduction:4990:5000:0:false", sync.events.get(0));
+                assertEquals(5000, saved(player).getInteger("availablePsi"));
+            } else if (scenario.equals("energy-runtime-cancel") || scenario.equals("energy-runtime-infinite")) {
+                // Catches cancellation rolling back the initial cap, or applying cd/battery/save despite cancellation.
+                ItemStack cad = scenario.endsWith("infinite")
+                    ? ItemCAD.makeCAD(LegacyCADItemScenarios.component("cad_assembly_creative"))
+                    : LegacyCADItemScenarios.cad();
+                player.inventory.mainInventory[17] = cad;
+                LegacyCADItemScenarios.raw(cad, 10);
+                listener.cancel = true;
+                state(properties, scenario.endsWith("infinite") ? 10 : 6000, 4, true);
+                PsiEnergyRuntime.tick(properties, sync);
+                assertEquals(
+                    5000,
+                    properties.state()
+                        .availablePsi());
+                assertEquals(
+                    4,
+                    properties.state()
+                        .regenCooldown());
+                assertTrue(
+                    properties.state()
+                        .overflowed());
+                assertEquals(10, LegacyCADItemScenarios.raw(cad));
+                assertEquals(scenario.endsWith("infinite") ? 0 : 1, listener.regens);
+                assertTrue(sync.events.isEmpty());
+                assertFalse(
+                    player.getEntityData()
+                        .hasKey("PlayerPersisted"));
+                if (!scenario.endsWith("infinite")) {
+                    assertSame(cad, listener.last.getCad());
+                    assertSame(properties, listener.last.getPlayerData());
+                    assertSame(player, listener.last.getPlayer());
+                    assertEquals(5000, listener.last.getPlayerPsiCapacity());
+                    assertEquals(5000, listener.last.getPlayerPsi());
+                    assertEquals(4, listener.last.getPreviousRegenCooldown());
+                    assertEquals(25, listener.last.getBaseRegenRate());
+                    assertTrue(listener.last.wasOverflowed());
+                    assertEquals(10, listener.last.getCadPsi());
+                }
+            } else if (scenario.equals("energy-runtime-allocation")) {
+                // Catches wrong half-rate battery allocation and spurious save/sync for battery-only changes.
+                ItemStack cad = LegacyCADItemScenarios.cad();
+                player.inventory.mainInventory[0] = cad;
+                LegacyCADItemScenarios.raw(cad, 90);
+                listener.capacity = 100;
+                state(properties, 100, 0, false);
+                PsiEnergyRuntime.tick(properties, sync);
+                assertEquals(100, LegacyCADItemScenarios.raw(cad));
+                assertEquals(
+                    105,
+                    properties.state()
+                        .availablePsi());
+                assertEquals(100, listener.last.getCadPsiCapacity());
+                assertEquals(90, listener.last.getCadPsi());
+                assertEquals("deduction:100:105:0:false", sync.events.get(0));
+                player.getEntityData()
+                    .removeTag("PlayerPersisted");
+                sync.events.clear();
+                state(properties, 5000, 0, false);
+                LegacyCADItemScenarios.raw(cad, 90);
+                PsiEnergyRuntime.tick(properties, sync);
+                assertEquals(100, LegacyCADItemScenarios.raw(cad));
+                assertEquals(
+                    5000,
+                    properties.state()
+                        .availablePsi());
+                assertTrue(sync.events.isEmpty());
+                assertFalse(
+                    player.getEntityData()
+                        .hasKey("PlayerPersisted"));
+                // Catches recomputing/erasing an already calculated regeneration when an addon reinstates cd.
+                player.inventory.mainInventory[0] = null;
+                state(properties, 100, 0, false);
+                listener.cooldown = 3;
+                PsiEnergyRuntime.tick(properties, sync);
+                assertEquals(
+                    125,
+                    properties.state()
+                        .availablePsi());
+                assertEquals(
+                    3,
+                    properties.state()
+                        .regenCooldown());
+                assertEquals("deduction:100:125:3:false", sync.events.get(0));
+            } else throw new IllegalArgumentException(scenario);
+        } finally {
+            MinecraftForge.EVENT_BUS.unregister(listener);
+        }
+    }
+
+    public static final class RegenListener {
+
+        int regens;
+        int capacity = Integer.MIN_VALUE;
+        int cooldown = -1;
+        boolean cancel;
+        RegenPsiEvent last;
+
+        @SubscribeEvent
+        public void regen(RegenPsiEvent event) {
+            regens++;
+            last = event;
+            if (cooldown >= 0) event.setRegenCooldown(cooldown);
+            if (cancel) event.setCanceled(true);
+        }
+
+        @SubscribeEvent
+        public void stat(CADStatEvent event) {
+            if (capacity != Integer.MIN_VALUE && event.getStat() == EnumCADStat.OVERFLOW) event.setStatValue(capacity);
+        }
+    }
+
+    static void hurt(String scenario, File directory) {
+        EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
+        PsiPlayerProperties properties = PsiPlayerProperties.attach(player);
+        ItemStack cad = LegacyCADItemScenarios.cad();
+        player.inventory.mainInventory[0] = cad;
+        LegacyCADItemScenarios.raw(cad, 10);
+        boolean loop = scenario.endsWith("loop");
+        boolean initialOverflow = scenario.endsWith("overflow");
+        boolean live = scenario.endsWith("live");
+        boolean canceled = scenario.endsWith("cancel");
+        state(properties, 20, 0, initialOverflow);
+        HurtListener listener = new HurtListener(properties, initialOverflow, live, canceled);
+        RecordingSync sync = new RecordingSync(player);
+        MinecraftForge.EVENT_BUS.register(listener);
+        try {
+            // Catches marking overflow too early, cached deduction sync/save, or skipping marking canceled hurt.
+            PsiEnergyRuntime.deduct(properties, 100, 7, true, false, loop, sync);
+            assertEquals(1, listener.calls, "must enter actual LivingHurtEvent");
+            assertEquals(loop ? 1.4F : 0.56F, listener.damage);
+            assertEquals(initialOverflow, listener.overflow);
+            assertEquals(
+                live ? 3 : 0,
+                properties.state()
+                    .availablePsi());
+            assertEquals(
+                live ? 9 : 7,
+                properties.state()
+                    .regenCooldown());
+            assertTrue(
+                properties.state()
+                    .overflowed());
+            assertEquals(0, LegacyCADItemScenarios.raw(cad));
+            assertEquals(canceled ? 20F : loop ? 18.6F : 19.44F, player.getHealth(), 0.00001F);
+            assertEquals(2, sync.events.size());
+            assertEquals("overflow:true", sync.events.get(0));
+            assertEquals(live ? "deduction:20:3:9:false" : "deduction:20:0:7:false", sync.events.get(1));
+            assertEquals(live ? 3 : 0, saved(player).getInteger("availablePsi"));
+            assertEquals(live ? 9 : 7, saved(player).getInteger("regenCd"));
+            assertTrue(saved(player).getBoolean("overflowed"));
+        } finally {
+            MinecraftForge.EVENT_BUS.unregister(listener);
+        }
+    }
+
+    public static final class HurtListener {
+
+        final PsiPlayerProperties properties;
+        final boolean initialOverflow;
+        final boolean live;
+        final boolean cancel;
+        int calls;
+        float damage;
+        boolean overflow;
+
+        HurtListener(PsiPlayerProperties properties, boolean initialOverflow, boolean live, boolean cancel) {
+            this.properties = properties;
+            this.initialOverflow = initialOverflow;
+            this.live = live;
+            this.cancel = cancel;
+        }
+
+        @SubscribeEvent
+        public void hurt(LivingHurtEvent event) {
+            calls++;
+            damage = event.ammount;
+            overflow = properties.state()
+                .overflowed();
+            assertSame(properties.boundPlayer(), event.entityLiving);
+            assertEquals(
+                0,
+                properties.state()
+                    .availablePsi());
+            assertEquals(
+                7,
+                properties.state()
+                    .regenCooldown());
+            assertEquals(initialOverflow, overflow);
+            assertEquals(0, LegacyCADItemScenarios.raw(properties.boundPlayer().inventory.mainInventory[0]));
+            assertEquals("psi_overload", event.source.damageType);
+            assertTrue(event.source.isUnblockable());
+            assertTrue(event.source.isDamageAbsolute());
+            assertEquals(0F, event.source.getHungerDamage());
+            assertFalse(
+                properties.boundPlayer()
+                    .getEntityData()
+                    .hasKey("PlayerPersisted"),
+                "save must occur after hurt");
+            if (live) state(properties, 3, 9, initialOverflow);
+            if (cancel) event.setCanceled(true);
+        }
+    }
+
+    /** Records only the runtime boundary contract, without claiming network delivery/codec coverage. */
+    static final class RecordingSync implements PlayerPsiSync {
+
+        final EntityPlayerMP owner;
+        final List<String> events = new ArrayList<String>();
+
+        RecordingSync(EntityPlayerMP owner) {
+            this.owner = owner;
+        }
+
+        public void sendDeduction(EntityPlayerMP player, int previous, int current, int cooldown, boolean shatter) {
+            assertSame(owner, player);
+            assertFalse(player.worldObj.isRemote);
+            events.add("deduction:" + previous + ":" + current + ":" + cooldown + ":" + shatter);
+        }
+
+        public void sendOverflow(EntityPlayerMP player, boolean overflowed) {
+            assertSame(owner, player);
+            assertFalse(player.worldObj.isRemote);
+            events.add("overflow:" + overflowed);
+        }
+    }
+
+    static void damage(File directory) {
+        EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
+        PsiPlayerProperties properties = PsiPlayerProperties.attach(player);
+        ItemStack cad = LegacyCADItemScenarios.cad();
+        player.inventory.mainInventory[0] = cad;
+        LegacyCADItemScenarios.raw(cad, 10);
+        state(properties, 200, 0, false);
+        RecordingSync sync = new RecordingSync(player);
+        // Catches missing shatter flag, recursive overload or paying beyond current player energy.
+        PsiEnergyRuntime.damage(properties, 3F, sync);
+        assertEquals(
+            0,
+            properties.state()
+                .availablePsi());
+        assertEquals(
+            20,
+            properties.state()
+                .regenCooldown());
+        assertEquals(10, LegacyCADItemScenarios.raw(cad));
+        assertFalse(
+            properties.state()
+                .overflowed());
+        assertEquals(20F, player.getHealth());
+        assertEquals(1, sync.events.size());
+        assertEquals("deduction:200:0:20:true", sync.events.get(0));
+        assertEquals(20, saved(player).getInteger("regenCd"));
+        sync.events.clear();
+        player.getEntityData()
+            .removeTag("PlayerPersisted");
+        PsiEnergyRuntime.damage(properties, 3F, sync);
+        assertTrue(sync.events.isEmpty());
+        assertFalse(
+            player.getEntityData()
+                .hasKey("PlayerPersisted"));
+    }
+
+    static void boundaries(File directory) {
+        EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
+        PsiPlayerProperties properties = PsiPlayerProperties.attach(player);
+        RecordingSync sync = new RecordingSync(player);
+        // Catches stored=-1 early return, duplicate CAD consumption, unconditional sync/client damage/save, or owner
+        // rebinding.
+        ItemStack infinite = ItemCAD.makeCAD(LegacyCADItemScenarios.component("cad_assembly_creative"));
+        player.inventory.mainInventory[0] = infinite;
+        LegacyCADItemScenarios.raw(infinite, 10);
+        state(properties, 20, 0, false);
+        PsiEnergyRuntime.deduct(properties, 100, 7, true, false, false, sync);
+        assertEquals(
+            20,
+            properties.state()
+                .availablePsi());
+        assertEquals(
+            0,
+            properties.state()
+                .regenCooldown());
+        assertFalse(
+            properties.state()
+                .overflowed());
+        assertEquals(10, LegacyCADItemScenarios.raw(infinite));
+        assertTrue(sync.events.isEmpty());
+        assertFalse(
+            player.getEntityData()
+                .hasKey("PlayerPersisted"));
+        ItemStack negativeStored = LegacyCADItemScenarios.cad();
+        player.inventory.mainInventory[0] = negativeStored;
+        LegacyCADItemScenarios.raw(negativeStored, -1);
+        PsiEnergyRuntime.deduct(properties, 100, 7, true, false, false, sync);
+        assertEquals(
+            20,
+            properties.state()
+                .availablePsi());
+        assertEquals(
+            0,
+            properties.state()
+                .regenCooldown());
+        assertEquals(-1, LegacyCADItemScenarios.raw(negativeStored));
+        assertTrue(sync.events.isEmpty());
+        assertFalse(
+            player.getEntityData()
+                .hasKey("PlayerPersisted"));
+        ItemStack first = LegacyCADItemScenarios.cad();
+        ItemStack second = LegacyCADItemScenarios.cad();
+        LegacyCADItemScenarios.raw(first, 10);
+        LegacyCADItemScenarios.raw(second, 10);
+        player.inventory.mainInventory[0] = first;
+        player.inventory.mainInventory[1] = second;
+        PsiEnergyRuntime.deduct(properties, 100, 7, true, true, false, sync);
+        assertEquals(10, LegacyCADItemScenarios.raw(first));
+        assertEquals(10, LegacyCADItemScenarios.raw(second));
+        assertEquals(
+            0,
+            properties.state()
+                .availablePsi());
+        assertFalse(
+            properties.state()
+                .overflowed());
+        assertEquals("deduction:20:0:7:true", sync.events.get(0));
+        player.inventory.mainInventory[0] = null;
+        player.inventory.mainInventory[1] = null;
+        state(properties, 200, 0, false);
+        sync.events.clear();
+        PsiEnergyRuntime.deduct(properties, 50, 7, false, false, false, sync);
+        assertEquals(
+            150,
+            properties.state()
+                .availablePsi());
+        assertEquals(7, saved(player).getInteger("regenCd"));
+        assertTrue(sync.events.isEmpty());
+        // No CAD still overloads, while client overload updates local energy/flag without server hurt or persisted
+        // storage.
+        state(properties, 20, 0, false);
+        PsiEnergyRuntime.deduct(properties, 100, 7, false, false, false, sync);
+        assertEquals(19.36F, player.getHealth(), 0.00001F);
+        assertTrue(
+            properties.state()
+                .overflowed());
+        assertTrue(sync.events.isEmpty());
+        assertTrue(saved(player).getBoolean("overflowed"));
+        player.setHealth(20F);
+        player.worldObj.isRemote = true;
+        player.getEntityData()
+            .removeTag("PlayerPersisted");
+        state(properties, 20, 0, false);
+        PsiEnergyRuntime.deduct(properties, 100, 7, true, false, false, sync);
+        assertEquals(
+            0,
+            properties.state()
+                .availablePsi());
+        assertTrue(
+            properties.state()
+                .overflowed());
+        assertEquals(20F, player.getHealth());
+        assertTrue(sync.events.isEmpty());
+        assertFalse(
+            player.getEntityData()
+                .hasKey("PlayerPersisted"));
+        state(properties, 4990, 1, true);
+        PsiEnergyRuntime.tick(properties, sync);
+        assertEquals(
+            5000,
+            properties.state()
+                .availablePsi());
+        assertEquals(
+            0,
+            properties.state()
+                .regenCooldown());
+        assertFalse(
+            properties.state()
+                .overflowed());
+        assertTrue(sync.events.isEmpty());
+        assertFalse(
+            player.getEntityData()
+                .hasKey("PlayerPersisted"));
+        player.worldObj.isRemote = false;
+        EntityPlayer ordinary = LegacyPlayerFixture.player(LegacyPlayerFixture.world(directory), "ordinary");
+        ordinary.setHealth(20F);
+        PsiPlayerProperties ordinaryProperties = PsiPlayerProperties.attach(ordinary);
+        state(ordinaryProperties, 20, 0, false);
+        PsiEnergyRuntime.deduct(ordinaryProperties, 100, 7, true, false, false, sync);
+        assertEquals(19.36F, ordinary.getHealth(), 0.00001F);
+        assertTrue(
+            ordinaryProperties.state()
+                .overflowed());
+        assertTrue(sync.events.isEmpty());
+        PsiPlayerProperties detached = new PsiPlayerProperties();
+        state(detached, 20, 0, false);
+        PsiEnergyRuntime.tick(detached, sync);
+        PsiEnergyRuntime.deduct(detached, 100, 7, true, false, false, sync);
+        detached.save();
+        assertNull(detached.boundPlayer());
+        assertEquals(
+            20,
+            detached.state()
+                .availablePsi());
+        assertEquals(
+            0,
+            detached.state()
+                .regenCooldown());
+        assertFalse(
+            detached.state()
+                .overflowed());
+    }
+
+    static void save(File directory) {
+        EntityPlayer player = LegacyPlayerFixture.player(LegacyPlayerFixture.world(directory), "save");
+        PsiPlayerProperties properties = PsiPlayerProperties.attach(player);
+        NBTTagCompound persisted = new NBTTagCompound();
+        persisted.setString("otherMod", "keep");
+        player.getEntityData()
+            .setTag("PlayerPersisted", persisted);
+        state(properties, 77, 9, true);
+        properties.getCustomData()
+            .setInteger("addon", 8);
+        properties.save();
+        // Catches destroying other mod keys, shallow snapshot aliases or client writes.
+        assertEquals(
+            "keep",
+            player.getEntityData()
+                .getCompoundTag("PlayerPersisted")
+                .getString("otherMod"));
+        NBTTagCompound snapshot = saved(player);
+        assertEquals(77, snapshot.getInteger("availablePsi"));
+        assertEquals(9, snapshot.getInteger("regenCd"));
+        state(properties, 3, 0, false);
+        properties.getCustomData()
+            .setInteger("addon", 9);
+        assertEquals(77, snapshot.getInteger("availablePsi"));
+        assertEquals(
+            8,
+            snapshot.getCompoundTag("customData")
+                .getInteger("addon"));
+        player.worldObj.isRemote = true;
+        properties.save();
+        assertSame(snapshot, saved(player));
+        assertEquals(77, saved(player).getInteger("availablePsi"));
+        PsiPlayerProperties detached = new PsiPlayerProperties();
+        detached.save();
+        assertNull(detached.boundPlayer());
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyServerFixture.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyServerFixture.java
new file mode 100644
index 0000000..a5ef026
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyServerFixture.java
@@ -0,0 +1,171 @@
+package vazkii.psi.common.legacy.player;
+
+import java.io.File;
+import java.net.Proxy;
+import java.util.UUID;
+
+import net.minecraft.entity.player.EntityPlayerMP;
+import net.minecraft.server.MinecraftServer;
+import net.minecraft.server.management.ItemInWorldManager;
+import net.minecraft.server.management.ServerConfigurationManager;
+import net.minecraft.world.EnumDifficulty;
+import net.minecraft.world.WorldServer;
+import net.minecraft.world.WorldSettings;
+import net.minecraft.world.WorldType;
+import net.minecraft.world.chunk.Chunk;
+import net.minecraft.world.chunk.storage.IChunkLoader;
+import net.minecraft.world.storage.SaveHandler;
+
+import com.mojang.authlib.GameProfile;
+
+/** Native constructors without starting a server thread, socket or game loop. */
+final class LegacyEnergyServerFixture {
+
+    private static WorldServer activeWorld;
+
+    static EntityPlayerMP player(File directory) {
+        try {
+            java.lang.reflect.Field side = cpw.mods.fml.relauncher.FMLRelaunchLog.class.getDeclaredField("side");
+            side.setAccessible(true);
+            side.set(null, cpw.mods.fml.relauncher.Side.SERVER);
+            java.lang.reflect.Field home = cpw.mods.fml.relauncher.FMLRelaunchLog.class
+                .getDeclaredField("minecraftHome");
+            home.setAccessible(true);
+            home.set(null, directory);
+        } catch (ReflectiveOperationException error) {
+            throw new IllegalStateException(error);
+        }
+        Server server = new Server(directory);
+        // The native constructor creates a snooper Timer; release it so its context loader does not retain worlds.
+        server.getPlayerUsageSnooper()
+            .stopSnooper();
+        server.func_152361_a(new ServerConfigurationManager(server) {});
+        server.setBuildLimit(256);
+        WorldServer world = new FixtureWorld(
+            server,
+            new MemorySaveHandler(directory),
+            "mpworld",
+            0,
+            new WorldSettings(1L, WorldSettings.GameType.SURVIVAL, false, false, WorldType.FLAT),
+            server.theProfiler);
+        activeWorld = world;
+        server.worldServers = new WorldServer[] { world };
+        EntityPlayerMP player = new EntityPlayerMP(
+            server,
+            world,
+            new GameProfile(UUID.randomUUID(), "mpenergy"),
+            new ItemInWorldManager(world));
+        // Vanilla login protection would otherwise reject overload before LivingHurt.
+        try {
+            java.lang.reflect.Field protection = EntityPlayerMP.class.getDeclaredField("field_147101_bU");
+            protection.setAccessible(true);
+            protection.setInt(player, 0);
+        } catch (ReflectiveOperationException error) {
+            throw new IllegalStateException(error);
+        }
+        player.setHealth(20F);
+        return player;
+    }
+
+    static void cleanup() {
+        if (activeWorld != null && net.minecraftforge.common.DimensionManager.getWorld(0) == activeWorld)
+            net.minecraftforge.common.DimensionManager.setWorld(0, null);
+        activeWorld = null;
+    }
+
+    /** Only chunk disk IO is replaced; vanilla generates and owns real Chunk instances. */
+    private static final class MemorySaveHandler extends SaveHandler {
+
+        private final IChunkLoader chunks = new net.minecraft.world.chunk.storage.AnvilChunkLoader(
+            getWorldDirectory()) {
+
+            private final java.util.Map<Long, Chunk> saved = new java.util.HashMap<Long, Chunk>();
+
+            private long key(int x, int z) {
+                return ((long) x << 32) | (z & 0xffffffffL);
+            }
+
+            public Chunk loadChunk(net.minecraft.world.World world, int x, int z) {
+                return saved.get(key(x, z));
+            }
+
+            public void saveChunk(net.minecraft.world.World world, Chunk chunk) {
+                saved.put(key(chunk.xPosition, chunk.zPosition), chunk);
+            }
+
+            public void saveExtraChunkData(net.minecraft.world.World world, Chunk chunk) {}
+
+            public void chunkTick() {}
+
+            public void saveExtraData() {}
+        };
+
+        MemorySaveHandler(File directory) {
+            super(directory, "mpworld", false);
+        }
+
+        public IChunkLoader getChunkLoader(net.minecraft.world.WorldProvider provider) {
+            return chunks;
+        }
+    }
+
+    private static final class FixtureWorld extends WorldServer {
+
+        FixtureWorld(MinecraftServer server, net.minecraft.world.storage.ISaveHandler save, String name, int dimension,
+            WorldSettings settings, net.minecraft.profiler.Profiler profiler) {
+            super(server, save, name, dimension, settings, profiler);
+        }
+
+        // Spawn terrain search is irrelevant to energy and can allocate hundreds of chunks in this small test JVM.
+        protected void createSpawnPosition(WorldSettings settings) {
+            worldInfo.setSpawnPosition(0, 64, 0);
+        }
+    }
+
+    private static final class Server extends MinecraftServer {
+
+        Server(File directory) {
+            super(directory, Proxy.NO_PROXY);
+        }
+
+        protected boolean startServer() {
+            return false;
+        }
+
+        public boolean canStructuresSpawn() {
+            return false;
+        }
+
+        public WorldSettings.GameType getGameType() {
+            return WorldSettings.GameType.SURVIVAL;
+        }
+
+        public EnumDifficulty func_147135_j() {
+            return EnumDifficulty.NORMAL;
+        }
+
+        public boolean isHardcore() {
+            return false;
+        }
+
+        public int getOpPermissionLevel() {
+            return 0;
+        }
+
+        public boolean func_152363_m() {
+            return false;
+        }
+
+        public boolean isDedicatedServer() {
+            return true;
+        }
+
+        public boolean isCommandBlockEnabled() {
+            return false;
+        }
+
+        public String shareToLAN(WorldSettings.GameType gameType, boolean cheats) {
+            return null;
+        }
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
index 098ff7f..3f94862 100644
--- a/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
@@ -47,20 +47,24 @@ public final class LegacyForgeFixtureRuntime {
         assertNotNull(net.minecraft.init.Blocks.fire);
         assertSame(net.minecraft.init.Blocks.fire, net.minecraft.block.Block.blockRegistry.getObject("minecraft:fire"));
         assertFalse(net.minecraft.block.Block.blockRegistry.containsKey("Minecraft:fire"));
         set(loader, "modController", controller);
         ModMetadata metadata = new ModMetadata();
         metadata.modId = "psi";
         metadata.name = "Psi fixture";
         metadata.version = "1";
         set(controller, "activeContainer", new DummyModContainer(metadata));
         if (scenario.equals("environment")) return;
+        if (scenario.startsWith("energy-runtime-")) {
+            LegacyEnergyRuntimeScenarios.run(scenario, directory);
+            return;
+        }
         if (scenario.startsWith("energy-selection-")) {
             LegacyEnergySelectionScenarios.run(scenario, directory);
             return;
         }
         if (scenario.startsWith("cad-") && !scenario.startsWith("cad-components-")) {
             LegacyCADItemScenarios.run(scenario, directory);
             return;
         }
         if (scenario.startsWith("cad-components-")) {
             LegacyCADScenarios.run(scenario, directory);
diff --git a/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyRuntimeTest.java b/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyRuntimeTest.java
new file mode 100644
index 0000000..1f1123c
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyRuntimeTest.java
@@ -0,0 +1,31 @@
+package vazkii.psi.common.legacy.player;
+
+import java.nio.file.Path;
+
+import org.junit.jupiter.api.Test;
+import org.junit.jupiter.api.io.TempDir;
+
+class PsiEnergyRuntimeTest {
+
+    @TempDir
+    Path directory;
+
+    @Test
+    void cancellableRegenerationPreservesSourceAllocationAndCooldownOrdering() throws Throwable {
+        run("regeneration-group");
+    }
+
+    @Test
+    void realOverloadHurtRetainsOrderedLiveStateAndLoopcastingSemantics() throws Throwable {
+        run("hurt-group");
+    }
+
+    @Test
+    void damagePersistenceAndDeductionHonorOwnerSideAndCadBoundaries() throws Throwable {
+        run("boundaries-group");
+    }
+
+    private void run(String scenario) throws Throwable {
+        LegacyForgeFixtureLauncher.run("energy-runtime-" + scenario, directory.toFile());
+    }
+}
