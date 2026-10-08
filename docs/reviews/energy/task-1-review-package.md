# Review package: 60b07e7ea6241665221c156d94c2055aeccc7234..d804370363cf2ea374f977097370e83488986455

## Commits
d804370 feat: add isolated legacy player psi state

## Files changed
 .../psi/common/legacy/player/PlayerPsiState.java   |  85 +++++++
 .../common/legacy/player/PlayerPsiStateTest.java   | 250 +++++++++++++++++++++
 2 files changed, 335 insertions(+)

## Diff
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java b/src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java
new file mode 100644
index 0000000..7ad1e6a
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java
@@ -0,0 +1,85 @@
+package vazkii.psi.common.legacy.player;
+
+import net.minecraft.nbt.NBTTagCompound;
+
+/** Isolated persisted player energy, without player or world side effects. */
+public final class PlayerPsiState {
+
+    private int availablePsi;
+    private int regenCooldown;
+    private boolean overflowed;
+
+    private NBTTagCompound root = new NBTTagCompound();
+    private NBTTagCompound customData;
+
+    public void read(NBTTagCompound tag) {
+        root = (NBTTagCompound) tag.copy();
+        availablePsi = root.getInteger("availablePsi");
+        regenCooldown = root.getInteger("regenCd");
+        overflowed = root.getBoolean("overflowed");
+        customData = (NBTTagCompound) root.getCompoundTag("customData")
+            .copy();
+    }
+
+    public NBTTagCompound write() {
+        NBTTagCompound result = (NBTTagCompound) root.copy();
+        result.setInteger("availablePsi", availablePsi);
+        result.setInteger("regenCd", regenCooldown);
+        result.setBoolean("overflowed", overflowed);
+        result.setDouble("eidosAnchorX", root.getDouble("eidosAnchorX"));
+        result.setDouble("eidosAnchorY", root.getDouble("eidosAnchorY"));
+        result.setDouble("eidosAnchorZ", root.getDouble("eidosAnchorZ"));
+        result.setDouble("eidosAnchorPitch", root.getDouble("eidosAnchorPitch"));
+        result.setDouble("eidosAnchorYaw", root.getDouble("eidosAnchorYaw"));
+        result.setInteger("eidosAnchorTime", root.getInteger("eidosAnchorTime"));
+        if (customData != null) {
+            result.setTag("customData", customData.copy());
+        }
+        return result;
+    }
+
+    public PlayerPsiState copy() {
+        PlayerPsiState result = new PlayerPsiState();
+        result.availablePsi = availablePsi;
+        result.regenCooldown = regenCooldown;
+        result.overflowed = overflowed;
+        result.root = (NBTTagCompound) root.copy();
+        result.customData = customData == null ? null : (NBTTagCompound) customData.copy();
+        return result;
+    }
+
+    public NBTTagCompound customData() {
+        if (customData == null) {
+            customData = new NBTTagCompound();
+        }
+        return (NBTTagCompound) customData.copy();
+    }
+
+    public void customData(NBTTagCompound tag) {
+        customData = (NBTTagCompound) tag.copy();
+    }
+
+    public int availablePsi() {
+        return availablePsi;
+    }
+
+    public void availablePsi(int value) {
+        availablePsi = value;
+    }
+
+    public int regenCooldown() {
+        return regenCooldown;
+    }
+
+    public void regenCooldown(int value) {
+        regenCooldown = value;
+    }
+
+    public boolean overflowed() {
+        return overflowed;
+    }
+
+    public void overflowed(boolean value) {
+        overflowed = value;
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/PlayerPsiStateTest.java b/src/test/java/vazkii/psi/common/legacy/player/PlayerPsiStateTest.java
new file mode 100644
index 0000000..38f4fea
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/PlayerPsiStateTest.java
@@ -0,0 +1,250 @@
+package vazkii.psi.common.legacy.player;
+
+import static org.junit.jupiter.api.Assertions.*;
+
+import net.minecraft.nbt.NBTTagCompound;
+import net.minecraft.nbt.NBTTagList;
+import net.minecraft.nbt.NBTTagString;
+
+import org.junit.jupiter.api.Test;
+
+class PlayerPsiStateTest {
+
+    @Test
+    void newPlayerStartsWithoutEnergyCooldownOrOverflow() {
+        PlayerPsiState state = new PlayerPsiState();
+        assertEquals(0, state.availablePsi());
+        assertEquals(0, state.regenCooldown());
+        assertFalse(state.overflowed());
+    }
+
+    @Test
+    void freshSaveHasOriginalAnchorDefaultsAndLazyCustomData() {
+        PlayerPsiState state = new PlayerPsiState();
+        NBTTagCompound saved = state.write();
+        assertEquals(0, saved.getInteger("availablePsi"));
+        assertEquals(0, saved.getInteger("regenCd"));
+        assertFalse(saved.getBoolean("overflowed"));
+        for (String key : new String[] { "eidosAnchorX", "eidosAnchorY", "eidosAnchorZ", "eidosAnchorPitch",
+            "eidosAnchorYaw" }) {
+            assertTrue(saved.hasKey(key, 6), key);
+            assertEquals(0.0, saved.getDouble(key), key);
+        }
+        assertTrue(saved.hasKey("eidosAnchorTime", 3));
+        assertEquals(0, saved.getInteger("eidosAnchorTime"));
+        assertFalse(saved.hasKey("customData"));
+        assertFalse(
+            state.copy()
+                .write()
+                .hasKey("customData"));
+        assertTrue(
+            state.customData()
+                .hasNoTags());
+        assertTrue(
+            state.write()
+                .hasKey("customData", 10));
+    }
+
+    @Test
+    void roundTripPreservesAnchorsCustomDataAndRootExtensionsWhileUpdatingEnergy() {
+        PlayerPsiState state = new PlayerPsiState();
+        state.read(fixture());
+        assertEquals(1234, state.availablePsi());
+        assertEquals(17, state.regenCooldown());
+        assertTrue(state.overflowed());
+        state.availablePsi(-3);
+        state.regenCooldown(8);
+        state.overflowed(false);
+        NBTTagCompound saved = state.write();
+        assertEquals(-3, saved.getInteger("availablePsi"));
+        assertEquals(8, saved.getInteger("regenCd"));
+        assertFalse(saved.getBoolean("overflowed"));
+        assertEquals(1.25, saved.getDouble("eidosAnchorX"));
+        assertEquals(-2.5, saved.getDouble("eidosAnchorY"));
+        assertEquals(3.75, saved.getDouble("eidosAnchorZ"));
+        assertEquals(-45.5, saved.getDouble("eidosAnchorPitch"));
+        assertEquals(120.25, saved.getDouble("eidosAnchorYaw"));
+        assertEquals(97, saved.getInteger("eidosAnchorTime"));
+        assertEquals(
+            "inside",
+            saved.getCompoundTag("customData")
+                .getCompoundTag("nested")
+                .getString("value"));
+        assertEquals(
+            "future",
+            saved.getCompoundTag("external")
+                .getString("value"));
+        assertEquals(
+            "entry",
+            saved.getCompoundTag("customData")
+                .getTagList("list", 8)
+                .getStringTagAt(0));
+        PlayerPsiState restored = new PlayerPsiState();
+        restored.read(saved);
+        assertEquals(saved, restored.write());
+    }
+
+    @Test
+    void missingAndWrongTypedEnergyUseOriginalNbtGetterSemanticsAndReplacePriorState() {
+        PlayerPsiState state = new PlayerPsiState();
+        state.read(fixture());
+        state.read(new NBTTagCompound());
+        assertEquals(0, state.availablePsi());
+        assertEquals(0, state.regenCooldown());
+        assertFalse(state.overflowed());
+        assertTrue(
+            state.write()
+                .hasKey("customData", 10));
+        assertFalse(
+            state.write()
+                .hasKey("external"));
+        NBTTagCompound numeric = new NBTTagCompound();
+        numeric.setDouble("availablePsi", 12.9);
+        numeric.setShort("regenCd", (short) -4);
+        numeric.setByte("overflowed", (byte) 2);
+        state.read(numeric);
+        assertEquals(12, state.availablePsi());
+        assertEquals(-4, state.regenCooldown());
+        assertTrue(state.overflowed());
+        numeric.setString("availablePsi", "99");
+        numeric.setString("regenCd", "9");
+        numeric.setString("overflowed", "true");
+        state.read(numeric);
+        assertEquals(0, state.availablePsi());
+        assertEquals(0, state.regenCooldown());
+        assertFalse(state.overflowed());
+    }
+
+    @Test
+    void readAndWriteDeepCopyRootNestedCompoundsAndLists() {
+        NBTTagCompound input = fixture();
+        PlayerPsiState state = new PlayerPsiState();
+        state.read(input);
+        mutate(input);
+        assertUnchanged(state);
+        NBTTagCompound output = state.write();
+        mutate(output);
+        assertUnchanged(state);
+    }
+
+    @Test
+    void customDataSetterAndGetterAreIsolatedAndInitializeTheSaveTag() {
+        PlayerPsiState state = new PlayerPsiState();
+        NBTTagCompound data = fixture().getCompoundTag("customData");
+        state.customData(data);
+        data.getCompoundTag("nested")
+            .setString("value", "changed");
+        data.getTagList("list", 8)
+            .appendTag(new NBTTagString("changed"));
+        NBTTagCompound returned = state.customData();
+        returned.getCompoundTag("nested")
+            .setString("value", "changed");
+        returned.getTagList("list", 8)
+            .appendTag(new NBTTagString("changed"));
+        assertEquals(
+            "inside",
+            state.customData()
+                .getCompoundTag("nested")
+                .getString("value"));
+        assertEquals(
+            1,
+            state.customData()
+                .getTagList("list", 8)
+                .tagCount());
+        assertTrue(
+            state.write()
+                .hasKey("customData", 10));
+    }
+
+    @Test
+    void copiesOwnIndependentEnergyCustomDataAndRootExtensions() {
+        PlayerPsiState original = new PlayerPsiState();
+        original.read(fixture());
+        PlayerPsiState copy = original.copy();
+        assertEquals(original.write(), copy.write());
+        copy.availablePsi(7);
+        copy.regenCooldown(9);
+        copy.overflowed(false);
+        NBTTagCompound data = copy.customData();
+        data.getCompoundTag("nested")
+            .setString("value", "copy");
+        copy.customData(data);
+        assertUnchanged(original);
+        assertEquals(7, copy.availablePsi());
+        assertEquals(9, copy.regenCooldown());
+        assertFalse(copy.overflowed());
+        original.read(new NBTTagCompound());
+        assertEquals(
+            "future",
+            copy.write()
+                .getCompoundTag("external")
+                .getString("value"));
+        assertEquals(
+            "copy",
+            copy.customData()
+                .getCompoundTag("nested")
+                .getString("value"));
+    }
+
+    private static void assertUnchanged(PlayerPsiState state) {
+        assertEquals(1234, state.availablePsi());
+        assertEquals(17, state.regenCooldown());
+        assertTrue(state.overflowed());
+        NBTTagCompound saved = state.write();
+        assertEquals(1.25, saved.getDouble("eidosAnchorX"));
+        assertEquals(
+            "future",
+            saved.getCompoundTag("external")
+                .getString("value"));
+        assertEquals(
+            "inside",
+            saved.getCompoundTag("customData")
+                .getCompoundTag("nested")
+                .getString("value"));
+        assertEquals(
+            1,
+            saved.getCompoundTag("customData")
+                .getTagList("list", 8)
+                .tagCount());
+    }
+
+    private static void mutate(NBTTagCompound root) {
+        root.setInteger("availablePsi", 99);
+        root.setInteger("regenCd", 99);
+        root.setBoolean("overflowed", false);
+        root.setDouble("eidosAnchorX", 99);
+        root.getCompoundTag("external")
+            .setString("value", "changed");
+        root.getCompoundTag("customData")
+            .getCompoundTag("nested")
+            .setString("value", "changed");
+        root.getCompoundTag("customData")
+            .getTagList("list", 8)
+            .appendTag(new NBTTagString("changed"));
+    }
+
+    private static NBTTagCompound fixture() {
+        NBTTagCompound root = new NBTTagCompound();
+        root.setInteger("availablePsi", 1234);
+        root.setInteger("regenCd", 17);
+        root.setBoolean("overflowed", true);
+        root.setDouble("eidosAnchorX", 1.25);
+        root.setDouble("eidosAnchorY", -2.5);
+        root.setDouble("eidosAnchorZ", 3.75);
+        root.setDouble("eidosAnchorPitch", -45.5);
+        root.setDouble("eidosAnchorYaw", 120.25);
+        root.setInteger("eidosAnchorTime", 97);
+        NBTTagCompound data = new NBTTagCompound();
+        NBTTagCompound nested = new NBTTagCompound();
+        nested.setString("value", "inside");
+        data.setTag("nested", nested);
+        NBTTagList list = new NBTTagList();
+        list.appendTag(new NBTTagString("entry"));
+        data.setTag("list", list);
+        root.setTag("customData", data);
+        NBTTagCompound external = new NBTTagCompound();
+        external.setString("value", "future");
+        root.setTag("external", external);
+        return root;
+    }
+}
