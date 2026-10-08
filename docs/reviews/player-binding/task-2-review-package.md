# Review package: d97f4db2957e3ca431a5ff16d1d16e467133cacc..54a1751c9fc7108ef1d7ed8e7abc0bc2d9110608

## Commits
54a1751 feat: bind real Psi attributes and Forge player lifecycle

## Files changed
 src/main/java/vazkii/psi/Psi.java                  |   7 +
 .../common/legacy/player/PsiPlayerAttributes.java  |  37 ++++
 .../common/legacy/player/PsiPlayerLifecycle.java   |  37 ++++
 .../common/legacy/player/PsiPlayerProperties.java  |   8 +
 .../legacy/player/LegacyForgeFixtureRuntime.java   |   4 +
 .../legacy/player/LegacyLifecycleScenarios.java    | 235 +++++++++++++++++++++
 .../legacy/player/PsiPlayerLifecycleTest.java      |  35 +++
 7 files changed, 363 insertions(+)

## Diff
diff --git a/src/main/java/vazkii/psi/Psi.java b/src/main/java/vazkii/psi/Psi.java
index 3f43a30..1a179a1 100644
--- a/src/main/java/vazkii/psi/Psi.java
+++ b/src/main/java/vazkii/psi/Psi.java
@@ -1,20 +1,27 @@
 /*
  * This class is distributed as part of the Psi Mod.
  * Get the Source Code in GitHub:
  * https://github.com/Vazkii/Psi
  * Psi is Open Source and distributed under the
  * Psi License: https://psi.vazkii.net/license.php
  */
 package vazkii.psi;
 
 import cpw.mods.fml.common.Mod;
+import cpw.mods.fml.common.event.FMLPreInitializationEvent;
+import vazkii.psi.common.legacy.player.PsiPlayerLifecycle;
 
 /** Forge identity for the independent 1.7.10 backport foundation. */
 @Mod(
     modid = "psi",
     name = "Psi",
     version = "1.7.10-0.1.0-foundation",
     acceptedMinecraftVersions = "[1.7.10]",
     dependencies = "required-after:angelica@[2.2.29,);required-after:gtnhlib@[0.11.52,)")
 public final class Psi {
+
+    @Mod.EventHandler
+    public void preInit(FMLPreInitializationEvent event) {
+        PsiPlayerLifecycle.register();
+    }
 }
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerAttributes.java b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerAttributes.java
new file mode 100644
index 0000000..865db8c
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerAttributes.java
@@ -0,0 +1,37 @@
+package vazkii.psi.common.legacy.player;
+
+import net.minecraft.entity.ai.attributes.IAttribute;
+import net.minecraft.entity.ai.attributes.IAttributeInstance;
+import net.minecraft.entity.ai.attributes.RangedAttribute;
+import net.minecraft.entity.player.EntityPlayer;
+
+/** Real watched attributes, independent of the player's persisted energy balance. */
+public final class PsiPlayerAttributes {
+
+    public static final IAttribute TOTAL_PSI = new RangedAttribute("psi.total_psi", 5000, 0, Integer.MAX_VALUE)
+        .setShouldWatch(true);
+    public static final IAttribute REGEN = new RangedAttribute("psi.regen", 25, 0, Integer.MAX_VALUE)
+        .setShouldWatch(true);
+
+    private PsiPlayerAttributes() {}
+
+    public static void register(EntityPlayer player) {
+        for (IAttribute attribute : new IAttribute[] { TOTAL_PSI, REGEN }) {
+            if (player.getEntityAttribute(attribute) == null) player.getAttributeMap()
+                .registerAttribute(attribute);
+        }
+    }
+
+    public static int totalPsi(EntityPlayer player) {
+        return value(player, TOTAL_PSI);
+    }
+
+    public static int regenPerTick(EntityPlayer player) {
+        return value(player, REGEN);
+    }
+
+    private static int value(EntityPlayer player, IAttribute attribute) {
+        IAttributeInstance instance = player == null ? null : player.getEntityAttribute(attribute);
+        return (int) (instance == null ? attribute.getDefaultValue() : instance.getAttributeValue());
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerLifecycle.java b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerLifecycle.java
new file mode 100644
index 0000000..e31695d
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerLifecycle.java
@@ -0,0 +1,37 @@
+package vazkii.psi.common.legacy.player;
+
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraftforge.common.MinecraftForge;
+import net.minecraftforge.event.entity.EntityEvent.EntityConstructing;
+import net.minecraftforge.event.entity.player.PlayerEvent.Clone;
+
+import cpw.mods.fml.common.eventhandler.SubscribeEvent;
+
+/** Forge's construction and clone lifecycle for player-owned Psi data. */
+public final class PsiPlayerLifecycle {
+
+    public static final PsiPlayerLifecycle INSTANCE = new PsiPlayerLifecycle();
+
+    @SubscribeEvent
+    public void clonePlayer(Clone event) {
+        PsiPlayerProperties original = PsiPlayerProperties.get(event.original);
+        PsiPlayerProperties current = PsiPlayerProperties.get(event.entityPlayer);
+        if (current != original) current.copyFrom(original);
+        current.init(event.entityPlayer, event.entityPlayer.worldObj);
+    }
+
+    private PsiPlayerLifecycle() {}
+
+    public static void register() {
+        MinecraftForge.EVENT_BUS.register(INSTANCE);
+    }
+
+    @SubscribeEvent
+    public void constructing(EntityConstructing event) {
+        if (event.entity instanceof EntityPlayer) {
+            EntityPlayer player = (EntityPlayer) event.entity;
+            PsiPlayerProperties.attach(player);
+            PsiPlayerAttributes.register(player);
+        }
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java
index 875a988..ca6914d 100644
--- a/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java
+++ b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java
@@ -51,20 +51,28 @@ public final class PsiPlayerProperties implements IExtendedEntityProperties {
             }
         }
         state = loaded;
     }
 
     /** Mutable owner data. The state's public accessor still returns an isolated copy. */
     public NBTTagCompound getCustomData() {
         return state.customDataForOwner();
     }
 
+    public int getTotalPsi() {
+        return PsiPlayerAttributes.totalPsi(boundPlayer());
+    }
+
+    public int getRegenPerTick() {
+        return PsiPlayerAttributes.regenPerTick(boundPlayer());
+    }
+
     public void copyFrom(PsiPlayerProperties source) {
         state = source.state.copy();
     }
 
     public static PsiPlayerProperties attach(EntityPlayer player) {
         IExtendedEntityProperties registered = player.getExtendedProperties(KEY);
         if (registered == null) {
             PsiPlayerProperties created = new PsiPlayerProperties();
             String key = player.registerExtendedProperties(KEY, created);
             if (!KEY.equals(key)) {
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
index e4c87b0..5b40075 100644
--- a/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
@@ -47,20 +47,24 @@ public final class LegacyForgeFixtureRuntime {
         assertNotNull(net.minecraft.init.Blocks.fire);
         assertSame(net.minecraft.init.Blocks.fire, net.minecraft.block.Block.blockRegistry.getObject("minecraft:fire"));
         assertFalse(net.minecraft.block.Block.blockRegistry.containsKey("Minecraft:fire"));
         set(loader, "modController", controller);
         ModMetadata metadata = new ModMetadata();
         metadata.modId = "psi_fixture";
         metadata.name = "Psi fixture";
         metadata.version = "1";
         set(controller, "activeContainer", new DummyModContainer(metadata));
         if (scenario.equals("environment")) return;
+        if (scenario.startsWith("lifecycle-")) {
+            LegacyLifecycleScenarios.run(scenario, directory);
+            return;
+        }
         World world = LegacyPlayerFixture.world(directory);
         EntityPlayer oldPlayer = LegacyPlayerFixture.player(world, "old");
         EntityPlayer newPlayer = LegacyPlayerFixture.player(world, "new");
         if (scenario.equals("owners")) {
             PsiPlayerProperties oldData = PsiPlayerProperties.attach(oldPlayer);
             assertSame(oldData, PsiPlayerProperties.attach(oldPlayer));
             assertSame(oldData, PsiPlayerProperties.get(oldPlayer));
             assertSame(oldPlayer, oldData.boundPlayer());
             oldData.state()
                 .availablePsi(100);
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyLifecycleScenarios.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyLifecycleScenarios.java
new file mode 100644
index 0000000..23fe59e
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyLifecycleScenarios.java
@@ -0,0 +1,235 @@
+package vazkii.psi.common.legacy.player;
+
+import static org.junit.jupiter.api.Assertions.*;
+
+import java.io.File;
+import java.util.UUID;
+
+import net.minecraft.entity.ai.attributes.AttributeModifier;
+import net.minecraft.entity.ai.attributes.IAttribute;
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.nbt.NBTTagCompound;
+import net.minecraft.world.World;
+import net.minecraftforge.common.MinecraftForge;
+import net.minecraftforge.event.entity.EntityEvent.EntityConstructing;
+
+import cpw.mods.fml.common.eventhandler.SubscribeEvent;
+
+public final class LegacyLifecycleScenarios {
+
+    public static void run(String scenario, File directory) throws Exception {
+        java.lang.reflect.Method preInit = vazkii.psi.Psi.class
+            .getMethod("preInit", cpw.mods.fml.common.event.FMLPreInitializationEvent.class);
+        assertNotNull(preInit.getAnnotation(cpw.mods.fml.common.Mod.EventHandler.class));
+        preInit.invoke(
+            new vazkii.psi.Psi(),
+            new cpw.mods.fml.common.event.FMLPreInitializationEvent(
+                new cpw.mods.fml.common.discovery.ASMDataTable(),
+                directory));
+        World world = LegacyPlayerFixture.world(directory);
+        if (scenario.equals("lifecycle-attributes")) {
+            ConstructionProbe probe = new ConstructionProbe();
+            MinecraftForge.EVENT_BUS.register(probe);
+            EntityPlayer player = LegacyPlayerFixture.player(world, "attributes");
+            assertTrue(probe.sawEarlyPlayer, "actual constructor event precedes inventory/profile initialization");
+            PsiPlayerProperties data = PsiPlayerProperties.get(player);
+            assertSame(player, data.boundPlayer());
+            assertEquals(
+                0,
+                data.state()
+                    .availablePsi());
+            assertEquals(
+                0,
+                data.state()
+                    .regenCooldown());
+            assertFalse(
+                data.state()
+                    .overflowed());
+            assertEquals(5000, data.getTotalPsi());
+            assertEquals(25, data.getRegenPerTick());
+            assertAttribute(player, PsiPlayerAttributes.TOTAL_PSI, "psi.total_psi", 5000);
+            assertAttribute(player, PsiPlayerAttributes.REGEN, "psi.regen", 25);
+            player.getEntityAttribute(PsiPlayerAttributes.TOTAL_PSI)
+                .setBaseValue(6000);
+            player.getEntityAttribute(PsiPlayerAttributes.REGEN)
+                .setBaseValue(30);
+            PsiPlayerAttributes.register(player);
+            assertEquals(6000, data.getTotalPsi());
+            assertEquals(30, data.getRegenPerTick());
+            AttributeModifier capacity = new AttributeModifier(UUID.randomUUID(), "capacity", 0.5, 2);
+            AttributeModifier regen = new AttributeModifier(UUID.randomUUID(), "regen", 2.75, 0);
+            player.getEntityAttribute(PsiPlayerAttributes.TOTAL_PSI)
+                .applyModifier(capacity);
+            player.getEntityAttribute(PsiPlayerAttributes.REGEN)
+                .applyModifier(regen);
+            PsiPlayerAttributes.register(player);
+            assertEquals(9000, data.getTotalPsi());
+            assertEquals(32, data.getRegenPerTick());
+            assertSame(
+                capacity,
+                player.getEntityAttribute(PsiPlayerAttributes.TOTAL_PSI)
+                    .getModifier(capacity.getID()));
+            player.getEntityAttribute(PsiPlayerAttributes.TOTAL_PSI)
+                .removeModifier(capacity);
+            player.getEntityAttribute(PsiPlayerAttributes.REGEN)
+                .removeModifier(regen);
+            for (IAttribute attribute : new IAttribute[] { PsiPlayerAttributes.TOTAL_PSI, PsiPlayerAttributes.REGEN }) {
+                player.getEntityAttribute(attribute)
+                    .setBaseValue(-1);
+                assertEquals(
+                    0,
+                    attribute == PsiPlayerAttributes.TOTAL_PSI ? data.getTotalPsi() : data.getRegenPerTick());
+                player.getEntityAttribute(attribute)
+                    .setBaseValue((double) Integer.MAX_VALUE + 100);
+                assertEquals(
+                    Integer.MAX_VALUE,
+                    attribute == PsiPlayerAttributes.TOTAL_PSI ? data.getTotalPsi() : data.getRegenPerTick());
+                player.getEntityAttribute(attribute)
+                    .setBaseValue(12.9);
+                assertEquals(
+                    12,
+                    attribute == PsiPlayerAttributes.TOTAL_PSI ? data.getTotalPsi() : data.getRegenPerTick());
+            }
+            assertEquals(
+                0,
+                data.state()
+                    .availablePsi());
+            PsiPlayerProperties unbound = new PsiPlayerProperties();
+            assertEquals(5000, unbound.getTotalPsi());
+            assertEquals(25, unbound.getRegenPerTick());
+            assertEquals(5000, PsiPlayerAttributes.totalPsi(null));
+            assertEquals(25, PsiPlayerAttributes.regenPerTick(null));
+            net.minecraft.entity.item.EntityItem item = new net.minecraft.entity.item.EntityItem(world);
+            assertNull(item.getExtendedProperties(PsiPlayerProperties.KEY));
+            net.minecraft.entity.monster.EntityZombie mob = new net.minecraft.entity.monster.EntityZombie(world);
+            assertNull(mob.getEntityAttribute(PsiPlayerAttributes.TOTAL_PSI));
+            assertNull(mob.getEntityAttribute(PsiPlayerAttributes.REGEN));
+            MinecraftForge.EVENT_BUS.unregister(probe);
+            MinecraftForge.EVENT_BUS.unregister(PsiPlayerLifecycle.INSTANCE);
+            EntityPlayer unregistered = LegacyPlayerFixture.player(world, "unregistered");
+            assertNull(unregistered.getEntityAttribute(PsiPlayerAttributes.TOTAL_PSI));
+            assertNull(unregistered.getEntityAttribute(PsiPlayerAttributes.REGEN));
+            assertEquals(5000, PsiPlayerAttributes.totalPsi(unregistered));
+            assertEquals(25, PsiPlayerAttributes.regenPerTick(unregistered));
+        } else {
+            boolean transfer = scenario.equals("lifecycle-transfer");
+            world.getGameRules()
+                .setOrCreateGameRule("keepInventory", String.valueOf(scenario.equals("lifecycle-keep")));
+            EntityPlayer oldPlayer = LegacyPlayerFixture.player(world, "old");
+            EntityPlayer newPlayer = LegacyPlayerFixture.player(world, "new");
+            PsiPlayerProperties oldData = PsiPlayerProperties.get(oldPlayer);
+            NBTTagCompound tag = new NBTTagCompound();
+            NBTTagCompound state = new NBTTagCompound();
+            state.setInteger("availablePsi", 1234);
+            state.setInteger("regenCd", 17);
+            state.setBoolean("overflowed", true);
+            state.setDouble("eidosAnchorX", 1.25);
+            state.setDouble("eidosAnchorY", -2.5);
+            state.setDouble("eidosAnchorZ", 3.75);
+            state.setDouble("eidosAnchorPitch", -45.5);
+            state.setDouble("eidosAnchorYaw", 120.25);
+            state.setInteger("eidosAnchorTime", 97);
+            NBTTagCompound extension = new NBTTagCompound();
+            extension.setString("value", "future");
+            state.setTag("external", extension);
+            tag.setTag("PsiData", state);
+            oldData.loadNBTData(tag);
+            NBTTagCompound nested = new NBTTagCompound();
+            nested.setInteger("addon", 8);
+            oldData.getCustomData()
+                .setTag("nested", nested);
+            PlayerPsiState oldState = oldData.state();
+            NBTTagCompound before = oldData.state()
+                .write();
+            newPlayer.clonePlayer(oldPlayer, transfer);
+            PsiPlayerProperties newData = PsiPlayerProperties.get(newPlayer);
+            assertSame(newPlayer, newData.boundPlayer());
+            assertEquals(
+                before,
+                newData.state()
+                    .write());
+            assertEquals(
+                1234,
+                newData.state()
+                    .availablePsi());
+            assertEquals(
+                17,
+                newData.state()
+                    .regenCooldown());
+            assertTrue(
+                newData.state()
+                    .overflowed());
+            NBTTagCompound copied = newData.state()
+                .write();
+            assertEquals(1.25, copied.getDouble("eidosAnchorX"));
+            assertEquals(-2.5, copied.getDouble("eidosAnchorY"));
+            assertEquals(3.75, copied.getDouble("eidosAnchorZ"));
+            assertEquals(-45.5, copied.getDouble("eidosAnchorPitch"));
+            assertEquals(120.25, copied.getDouble("eidosAnchorYaw"));
+            assertEquals(97, copied.getInteger("eidosAnchorTime"));
+            assertEquals(
+                "future",
+                copied.getCompoundTag("external")
+                    .getString("value"));
+            if (transfer) {
+                assertSame(oldData, newData);
+                assertSame(oldState, newData.state());
+                assertSame(newData, PsiPlayerProperties.get(oldPlayer));
+                assertSame(newPlayer, newData.boundPlayer());
+            } else {
+                assertNotSame(oldData, newData);
+                assertNotSame(oldData.state(), newData.state());
+                assertSame(oldPlayer, oldData.boundPlayer());
+                newData.getCustomData()
+                    .getCompoundTag("nested")
+                    .setInteger("addon", 9);
+                newData.state()
+                    .availablePsi(100);
+                assertEquals(
+                    8,
+                    oldData.getCustomData()
+                        .getCompoundTag("nested")
+                        .getInteger("addon"));
+                assertEquals(
+                    1234,
+                    oldData.state()
+                        .availablePsi());
+                oldData.getCustomData()
+                    .getCompoundTag("nested")
+                    .setInteger("addon", 7);
+                assertEquals(
+                    9,
+                    newData.getCustomData()
+                        .getCompoundTag("nested")
+                        .getInteger("addon"));
+            }
+        }
+    }
+
+    private static void assertAttribute(EntityPlayer player, IAttribute attribute, String name, double value) {
+        assertEquals(name, attribute.getAttributeUnlocalizedName());
+        assertEquals(value, attribute.getDefaultValue());
+        assertEquals(
+            value,
+            player.getEntityAttribute(attribute)
+                .getBaseValue());
+        assertTrue(attribute.getShouldWatch());
+        assertEquals(0, attribute.clampValue(-1));
+        assertEquals(Integer.MAX_VALUE, attribute.clampValue((double) Integer.MAX_VALUE + 100));
+    }
+
+    public static final class ConstructionProbe {
+
+        boolean sawEarlyPlayer;
+
+        @SubscribeEvent
+        public void constructing(EntityConstructing event) {
+            if (event.entity instanceof EntityPlayer) {
+                EntityPlayer player = (EntityPlayer) event.entity;
+                assertNull(player.inventory);
+                assertNull(player.getGameProfile());
+                sawEarlyPlayer = true;
+            }
+        }
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/PsiPlayerLifecycleTest.java b/src/test/java/vazkii/psi/common/legacy/player/PsiPlayerLifecycleTest.java
new file mode 100644
index 0000000..f82c85b
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/PsiPlayerLifecycleTest.java
@@ -0,0 +1,35 @@
+package vazkii.psi.common.legacy.player;
+
+import static org.junit.jupiter.api.Assertions.*;
+
+import java.nio.file.Path;
+
+import org.junit.jupiter.api.Test;
+import org.junit.jupiter.api.io.TempDir;
+
+class PsiPlayerLifecycleTest {
+
+    @TempDir
+    Path directory;
+
+    @Test
+    void constructorRegistersRealAttributesWithoutFillingEnergy() throws Throwable {
+        LegacyForgeFixtureLauncher.run("lifecycle-attributes", directory.toFile());
+    }
+
+    @Test
+    void deathCloneDeepCopiesState() throws Throwable {
+        LegacyForgeFixtureLauncher.run("lifecycle-death", directory.toFile());
+    }
+
+    @Test
+    void keepInventoryDeathCloneDeepCopiesState() throws Throwable {
+        LegacyForgeFixtureLauncher.run("lifecycle-keep", directory.toFile());
+    }
+
+    @Test
+    void dimensionCloneTransfersOwnershipWithoutLookupRebinding() throws Throwable {
+        LegacyForgeFixtureLauncher.run("lifecycle-transfer", directory.toFile());
+    }
+
+}
