package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;

import org.junit.jupiter.api.Test;

class PlayerPsiStateTest {

    @Test
    void newPlayerStartsWithoutEnergyCooldownOrOverflow() {
        PlayerPsiState state = new PlayerPsiState();
        assertEquals(0, state.availablePsi());
        assertEquals(0, state.regenCooldown());
        assertFalse(state.overflowed());
    }

    @Test
    void freshSaveHasOriginalAnchorDefaultsAndLazyCustomData() {
        PlayerPsiState state = new PlayerPsiState();
        NBTTagCompound saved = state.write();
        assertEquals(0, saved.getInteger("availablePsi"));
        assertEquals(0, saved.getInteger("regenCd"));
        assertFalse(saved.getBoolean("overflowed"));
        for (String key : new String[] { "eidosAnchorX", "eidosAnchorY", "eidosAnchorZ", "eidosAnchorPitch",
            "eidosAnchorYaw" }) {
            assertTrue(saved.hasKey(key, 6), key);
            assertEquals(0.0, saved.getDouble(key), key);
        }
        assertTrue(saved.hasKey("eidosAnchorTime", 3));
        assertEquals(0, saved.getInteger("eidosAnchorTime"));
        assertFalse(saved.hasKey("customData"));
        assertFalse(
            state.copy()
                .write()
                .hasKey("customData"));
        assertTrue(
            state.customData()
                .hasNoTags());
        assertTrue(
            state.write()
                .hasKey("customData", 10));
    }

    @Test
    void roundTripPreservesAnchorsCustomDataAndRootExtensionsWhileUpdatingEnergy() {
        PlayerPsiState state = new PlayerPsiState();
        state.read(fixture());
        assertEquals(1234, state.availablePsi());
        assertEquals(17, state.regenCooldown());
        assertTrue(state.overflowed());
        state.availablePsi(-3);
        state.regenCooldown(8);
        state.overflowed(false);
        NBTTagCompound saved = state.write();
        assertEquals(-3, saved.getInteger("availablePsi"));
        assertEquals(8, saved.getInteger("regenCd"));
        assertFalse(saved.getBoolean("overflowed"));
        assertEquals(1.25, saved.getDouble("eidosAnchorX"));
        assertEquals(-2.5, saved.getDouble("eidosAnchorY"));
        assertEquals(3.75, saved.getDouble("eidosAnchorZ"));
        assertEquals(-45.5, saved.getDouble("eidosAnchorPitch"));
        assertEquals(120.25, saved.getDouble("eidosAnchorYaw"));
        assertEquals(97, saved.getInteger("eidosAnchorTime"));
        assertEquals(
            "inside",
            saved.getCompoundTag("customData")
                .getCompoundTag("nested")
                .getString("value"));
        assertEquals(
            "future",
            saved.getCompoundTag("external")
                .getString("value"));
        assertEquals(
            "entry",
            saved.getCompoundTag("customData")
                .getTagList("list", 8)
                .getStringTagAt(0));
        PlayerPsiState restored = new PlayerPsiState();
        restored.read(saved);
        assertEquals(saved, restored.write());
    }

    @Test
    void missingAndWrongTypedEnergyUseOriginalNbtGetterSemanticsAndReplacePriorState() {
        PlayerPsiState state = new PlayerPsiState();
        state.read(fixture());
        state.read(new NBTTagCompound());
        assertEquals(0, state.availablePsi());
        assertEquals(0, state.regenCooldown());
        assertFalse(state.overflowed());
        assertTrue(
            state.write()
                .hasKey("customData", 10));
        assertFalse(
            state.write()
                .hasKey("external"));
        NBTTagCompound numeric = new NBTTagCompound();
        numeric.setDouble("availablePsi", 12.9);
        numeric.setShort("regenCd", (short) -4);
        numeric.setByte("overflowed", (byte) 2);
        state.read(numeric);
        assertEquals(12, state.availablePsi());
        assertEquals(-4, state.regenCooldown());
        assertTrue(state.overflowed());
        numeric.setString("availablePsi", "99");
        numeric.setString("regenCd", "9");
        numeric.setString("overflowed", "true");
        state.read(numeric);
        assertEquals(0, state.availablePsi());
        assertEquals(0, state.regenCooldown());
        assertFalse(state.overflowed());
    }

    @Test
    void readAndWriteDeepCopyRootNestedCompoundsAndLists() {
        NBTTagCompound input = fixture();
        PlayerPsiState state = new PlayerPsiState();
        state.read(input);
        mutate(input);
        assertUnchanged(state);
        NBTTagCompound output = state.write();
        mutate(output);
        assertUnchanged(state);
    }

    @Test
    void customDataSetterAndGetterAreIsolatedAndInitializeTheSaveTag() {
        PlayerPsiState state = new PlayerPsiState();
        NBTTagCompound data = fixture().getCompoundTag("customData");
        state.customData(data);
        data.getCompoundTag("nested")
            .setString("value", "changed");
        data.getTagList("list", 8)
            .appendTag(new NBTTagString("changed"));
        NBTTagCompound returned = state.customData();
        returned.getCompoundTag("nested")
            .setString("value", "changed");
        returned.getTagList("list", 8)
            .appendTag(new NBTTagString("changed"));
        assertEquals(
            "inside",
            state.customData()
                .getCompoundTag("nested")
                .getString("value"));
        assertEquals(
            1,
            state.customData()
                .getTagList("list", 8)
                .tagCount());
        assertTrue(
            state.write()
                .hasKey("customData", 10));
    }

    @Test
    void copiesOwnIndependentEnergyCustomDataAndRootExtensions() {
        PlayerPsiState original = new PlayerPsiState();
        original.read(fixture());
        PlayerPsiState copy = original.copy();
        assertEquals(original.write(), copy.write());
        copy.availablePsi(7);
        copy.regenCooldown(9);
        copy.overflowed(false);
        NBTTagCompound data = copy.customData();
        data.getCompoundTag("nested")
            .setString("value", "copy");
        copy.customData(data);
        assertUnchanged(original);
        assertEquals(7, copy.availablePsi());
        assertEquals(9, copy.regenCooldown());
        assertFalse(copy.overflowed());
        original.read(new NBTTagCompound());
        assertEquals(
            "future",
            copy.write()
                .getCompoundTag("external")
                .getString("value"));
        assertEquals(
            "copy",
            copy.customData()
                .getCompoundTag("nested")
                .getString("value"));
    }

    private static void assertUnchanged(PlayerPsiState state) {
        assertEquals(1234, state.availablePsi());
        assertEquals(17, state.regenCooldown());
        assertTrue(state.overflowed());
        NBTTagCompound saved = state.write();
        assertEquals(1.25, saved.getDouble("eidosAnchorX"));
        assertEquals(
            "future",
            saved.getCompoundTag("external")
                .getString("value"));
        assertEquals(
            "inside",
            saved.getCompoundTag("customData")
                .getCompoundTag("nested")
                .getString("value"));
        assertEquals(
            1,
            saved.getCompoundTag("customData")
                .getTagList("list", 8)
                .tagCount());
    }

    private static void mutate(NBTTagCompound root) {
        root.setInteger("availablePsi", 99);
        root.setInteger("regenCd", 99);
        root.setBoolean("overflowed", false);
        root.setDouble("eidosAnchorX", 99);
        root.getCompoundTag("external")
            .setString("value", "changed");
        root.getCompoundTag("customData")
            .getCompoundTag("nested")
            .setString("value", "changed");
        root.getCompoundTag("customData")
            .getTagList("list", 8)
            .appendTag(new NBTTagString("changed"));
    }

    private static NBTTagCompound fixture() {
        NBTTagCompound root = new NBTTagCompound();
        root.setInteger("availablePsi", 1234);
        root.setInteger("regenCd", 17);
        root.setBoolean("overflowed", true);
        root.setDouble("eidosAnchorX", 1.25);
        root.setDouble("eidosAnchorY", -2.5);
        root.setDouble("eidosAnchorZ", 3.75);
        root.setDouble("eidosAnchorPitch", -45.5);
        root.setDouble("eidosAnchorYaw", 120.25);
        root.setInteger("eidosAnchorTime", 97);
        NBTTagCompound data = new NBTTagCompound();
        NBTTagCompound nested = new NBTTagCompound();
        nested.setString("value", "inside");
        data.setTag("nested", nested);
        NBTTagList list = new NBTTagList();
        list.appendTag(new NBTTagString("entry"));
        data.setTag("list", list);
        root.setTag("customData", data);
        NBTTagCompound external = new NBTTagCompound();
        external.setString("value", "future");
        root.setTag("external", external);
        return root;
    }
}
