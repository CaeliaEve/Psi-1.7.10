# Task 1 review package
BASE=4c40d2ccc0de262e4cb94817917287c70bf52272
HEAD=514b6d1a440c7d498ea78947506cd5d67104bb8f

514b6d1 feat: preserve unique CAD selection and pre-hurt energy phase

 src/main/java/vazkii/psi/api/PsiAPI.java           | 30 +++++++
 .../common/legacy/player/PsiEnergyDeduction.java   | 11 ++-
 .../player/LegacyEnergySelectionScenarios.java     | 91 ++++++++++++++++++++++
 .../legacy/player/LegacyForgeFixtureRuntime.java   |  4 +
 .../common/legacy/player/PsiCADSelectionTest.java  | 27 +++++++
 .../legacy/player/PsiEnergyDeductionTest.java      | 39 ++++++++++
 6 files changed, 201 insertions(+), 1 deletion(-)

diff --git a/src/main/java/vazkii/psi/api/PsiAPI.java b/src/main/java/vazkii/psi/api/PsiAPI.java
new file mode 100644
index 0000000..8190261
--- /dev/null
+++ b/src/main/java/vazkii/psi/api/PsiAPI.java
@@ -0,0 +1,30 @@
+package vazkii.psi.api;
+
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.item.ItemStack;
+
+import vazkii.psi.api.cad.ICAD;
+
+/** Player CAD queries preserve the unique inventory stack's identity. */
+public final class PsiAPI {
+
+    private PsiAPI() {}
+
+    public static ItemStack getPlayerCAD(EntityPlayer player) {
+        int slot = getPlayerCADSlot(player);
+        return slot == -1 ? null : player.inventory.getStackInSlot(slot);
+    }
+
+    public static int getPlayerCADSlot(EntityPlayer player) {
+        if (player == null) return -1;
+        int slot = -1;
+        for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
+            ItemStack stack = player.inventory.getStackInSlot(i);
+            if (stack != null && stack.stackSize > 0 && stack.getItem() instanceof ICAD) {
+                if (slot != -1) return -1;
+                slot = i;
+            }
+        }
+        return slot;
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java b/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java
index 23724e4..2b18158 100644
--- a/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java
+++ b/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java
@@ -1,20 +1,30 @@
 package vazkii.psi.common.legacy.player;
 
 import java.util.function.IntUnaryOperator;
 
 /** Pure player-energy deduction, with battery consumption supplied by the adapter. */
 public final class PsiEnergyDeduction {
 
     private PsiEnergyDeduction() {}
 
     public static Result deduct(PlayerPsiState state, int amount, int cooldown, int cadStoredPsi,
+        IntUnaryOperator consumeBattery, boolean loopcasting, boolean shatter) {
+        Result result = prepare(state, amount, cooldown, cadStoredPsi, consumeBattery, loopcasting, shatter);
+        if (result.becameOverflowed()) {
+            state.overflowed(true);
+        }
+        return result;
+    }
+
+    /** Applies payment before hurt listeners run, preserving the original overflow flag. */
+    static Result prepare(PlayerPsiState state, int amount, int cooldown, int cadStoredPsi,
         IntUnaryOperator consumeBattery, boolean loopcasting, boolean shatter) {
         int previousPsi = state.availablePsi();
         if (consumeBattery != null && cadStoredPsi == -1) {
             return new Result(previousPsi, previousPsi, state.regenCooldown(), 0, 0, 0F, false, true);
         }
 
         state.availablePsi(previousPsi - amount);
         if (state.regenCooldown() < cooldown) {
             state.regenCooldown(cooldown);
         }
@@ -25,21 +35,20 @@ public final class PsiEnergyDeduction {
         boolean becameOverflowed = false;
         if (state.availablePsi() < 0) {
             overflow = -state.availablePsi();
             state.availablePsi(0);
             if (consumeBattery != null) {
                 batteryRequested = overflow;
                 overflow = consumeBattery.applyAsInt(overflow);
             }
             if (!shatter && overflow > 0) {
                 damage = (float) overflow / (loopcasting ? 50 : 125);
-                state.overflowed(true);
                 becameOverflowed = true;
             }
         }
         return new Result(
             previousPsi,
             state.availablePsi(),
             state.regenCooldown(),
             batteryRequested,
             overflow,
             damage,
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergySelectionScenarios.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergySelectionScenarios.java
new file mode 100644
index 0000000..90f9469
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergySelectionScenarios.java
@@ -0,0 +1,91 @@
+package vazkii.psi.common.legacy.player;
+
+import static org.junit.jupiter.api.Assertions.*;
+
+import java.io.DataInputStream;
+import java.io.File;
+
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.item.ItemStack;
+import net.minecraft.nbt.NBTTagCompound;
+
+import vazkii.psi.api.PsiAPI;
+
+public final class LegacyEnergySelectionScenarios {
+
+    public static void run(String scenario, File directory) throws Exception {
+        new vazkii.psi.Psi().preInit(
+            new cpw.mods.fml.common.event.FMLPreInitializationEvent(
+                new cpw.mods.fml.common.discovery.ASMDataTable(),
+                directory));
+        EntityPlayer player = LegacyPlayerFixture.player(LegacyPlayerFixture.world(directory), "selection");
+        // Ensures the new API executes fresh downgraded production under the official fixture loader.
+        try (DataInputStream stream = new DataInputStream(PsiAPI.class.getResourceAsStream("PsiAPI.class"))) {
+            assertEquals(0xCAFEBABE, stream.readInt());
+            stream.readUnsignedShort();
+            assertEquals(52, stream.readUnsignedShort());
+        }
+        assertTrue(
+            PsiAPI.class.getProtectionDomain()
+                .getCodeSource()
+                .getLocation()
+                .toString()
+                .contains("downgradeMainClasses/main"));
+        ItemStack cad = LegacyCADItemScenarios.cad();
+        if (scenario.equals("energy-selection-unique")) {
+            // Catches hand-only scans, missed armor slots, copying the stack, or query-time NBT writes.
+            player.inventory.mainInventory[17] = cad;
+            assertSame(cad, PsiAPI.getPlayerCAD(player));
+            assertEquals(17, PsiAPI.getPlayerCADSlot(player));
+            NBTTagCompound before = (NBTTagCompound) cad.getTagCompound()
+                .copy();
+            int count = cad.stackSize;
+            assertSame(cad, PsiAPI.getPlayerCAD(player));
+            assertEquals(before, cad.getTagCompound());
+            assertEquals(count, cad.stackSize);
+            player.inventory.mainInventory[17] = null;
+            player.inventory.armorInventory[3] = cad;
+            assertSame(cad, PsiAPI.getPlayerCAD(player));
+            assertEquals(39, PsiAPI.getPlayerCADSlot(player));
+            assertEquals(before, cad.getTagCompound());
+            assertEquals(count, cad.stackSize);
+        } else if (scenario.equals("energy-selection-duplicates")) {
+            // Catches accepting two CAD slots, including aliasing the same object in both slots.
+            player.inventory.mainInventory[17] = cad;
+            ItemStack second = LegacyCADItemScenarios.cad();
+            player.inventory.armorInventory[0] = second;
+            assertNull(PsiAPI.getPlayerCAD(player));
+            assertEquals(-1, PsiAPI.getPlayerCADSlot(player));
+            player.inventory.armorInventory[0] = cad;
+            assertNull(PsiAPI.getPlayerCAD(player));
+            assertEquals(-1, PsiAPI.getPlayerCADSlot(player));
+            player.inventory.armorInventory[0] = null;
+            assertSame(cad, PsiAPI.getPlayerCAD(player));
+            assertEquals(17, PsiAPI.getPlayerCADSlot(player));
+        } else if (scenario.equals("energy-selection-empty")) {
+            // Catches counting ordinary items or nonpositive CAD stacks, and null-player crashes.
+            assertNull(PsiAPI.getPlayerCAD(null));
+            assertEquals(-1, PsiAPI.getPlayerCADSlot(null));
+            player.inventory.mainInventory[0] = LegacyCADItemScenarios.component("cad_battery_basic");
+            ItemStack zero = LegacyCADItemScenarios.cad();
+            zero.stackSize = 0;
+            ItemStack negative = LegacyCADItemScenarios.cad();
+            negative.stackSize = -1;
+            player.inventory.mainInventory[1] = zero;
+            player.inventory.armorInventory[2] = negative;
+            assertNull(PsiAPI.getPlayerCAD(player));
+            assertEquals(-1, PsiAPI.getPlayerCADSlot(player));
+            player.inventory.mainInventory[17] = cad;
+            assertSame(cad, PsiAPI.getPlayerCAD(player));
+            assertEquals(17, PsiAPI.getPlayerCADSlot(player));
+            assertEquals(0, zero.stackSize);
+            assertEquals(-1, negative.stackSize);
+        } else throw new IllegalArgumentException(scenario);
+        System.out.println(
+            "ENERGY_SELECTION_EVIDENCE scenario=" + scenario
+                + " major=52 source="
+                + PsiAPI.class.getProtectionDomain()
+                    .getCodeSource()
+                    .getLocation());
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
index c2d154c..098ff7f 100644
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
+        if (scenario.startsWith("energy-selection-")) {
+            LegacyEnergySelectionScenarios.run(scenario, directory);
+            return;
+        }
         if (scenario.startsWith("cad-") && !scenario.startsWith("cad-components-")) {
             LegacyCADItemScenarios.run(scenario, directory);
             return;
         }
         if (scenario.startsWith("cad-components-")) {
             LegacyCADScenarios.run(scenario, directory);
             return;
         }
         if (scenario.startsWith("lifecycle-")) {
             LegacyLifecycleScenarios.run(scenario, directory);
diff --git a/src/test/java/vazkii/psi/common/legacy/player/PsiCADSelectionTest.java b/src/test/java/vazkii/psi/common/legacy/player/PsiCADSelectionTest.java
new file mode 100644
index 0000000..c5dba50
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/PsiCADSelectionTest.java
@@ -0,0 +1,27 @@
+package vazkii.psi.common.legacy.player;
+
+import java.nio.file.Path;
+
+import org.junit.jupiter.api.Test;
+import org.junit.jupiter.api.io.TempDir;
+
+class PsiCADSelectionTest {
+
+    @TempDir
+    Path directory;
+
+    @Test
+    void uniqueCadIncludesEveryInventorySlotWithoutMutatingStack() throws Throwable {
+        LegacyForgeFixtureLauncher.run("energy-selection-unique", directory.toFile());
+    }
+
+    @Test
+    void duplicateCadSlotsAreRejectedEvenWhenTheyShareIdentity() throws Throwable {
+        LegacyForgeFixtureLauncher.run("energy-selection-duplicates", directory.toFile());
+    }
+
+    @Test
+    void emptyInvalidAndOrdinaryStacksAreIgnored() throws Throwable {
+        LegacyForgeFixtureLauncher.run("energy-selection-empty", directory.toFile());
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java b/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java
index 5b5b78e..346e6ae 100644
--- a/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java
+++ b/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java
@@ -1,20 +1,59 @@
 package vazkii.psi.common.legacy.player;
 
 import static org.junit.jupiter.api.Assertions.*;
 
 import java.util.function.IntUnaryOperator;
 
 import org.junit.jupiter.api.Test;
 
 class PsiEnergyDeductionTest {
 
+    // Catches setting overflow before damage listeners can observe the original flag.
+    @Test
+    void prepareAppliesEnergyAndBatteryBeforeHurtWithoutSettingOverflow() {
+        PlayerPsiState state = state(20, 0, false);
+        Battery battery = new Battery(10, state, 7);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.prepare(state, 100, 7, 10, battery, false, false);
+        assertResult(result, 20, 0, 7, 80, 70, 0.56F, true, false);
+        assertState(state, 0, 7, false);
+        assertEquals(0, battery.balance);
+        assertEquals(80, battery.requested);
+    }
+
+    // Catches resetting an existing flag or suppressing a repeated overflow branch.
+    @Test
+    void prepareRetainsExistingOverflow() {
+        PlayerPsiState state = state(20, 0, true);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.prepare(state, 100, 7, 10, n -> n - 10, false, false);
+        assertResult(result, 20, 0, 7, 80, 70, 0.56F, true, false);
+        assertState(state, 0, 7, true);
+    }
+
+    // Catches bypassing battery consumption in shatter or creating overload damage/flag.
+    @Test
+    void prepareShatterConsumesWithoutDamageOrNewOverflow() {
+        PlayerPsiState state = state(20, 0, false);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.prepare(state, 100, 7, 10, n -> n - 10, false, true);
+        assertResult(result, 20, 0, 7, 80, 70, 0F, false, false);
+        assertState(state, 0, 7, false);
+    }
+
+    // Catches breaking the public adapter's previously accepted overflow mutation.
+    @Test
+    void publicDeductStillSetsOverflowWithThePreHurtFixture() {
+        PlayerPsiState state = state(20, 0, false);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 100, 7, 10, n -> n - 10, false, false);
+        assertResult(result, 20, 0, 7, 80, 70, 0.56F, true, false);
+        assertState(state, 0, 7, true);
+    }
+
     // Catches missing player deduction, wrong battery request, or reversed mutation order.
     @Test
     void normalOverflowConsumesPlayerThenBatteryAndRaisesCooldown() {
         PlayerPsiState state = state(100, 5, false);
         Battery battery = new Battery(20, state, 20);
         PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, 20, battery, false, false);
         assertResult(result, 100, 0, 20, 50, 30, 0.24F, true, false);
         assertState(state, 0, 20, true);
         assertEquals(0, battery.balance);
         assertEquals(50, battery.requested);
