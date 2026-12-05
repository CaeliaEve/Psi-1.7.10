package vazkii.psi.common.player;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vazkii.psi.common.legacy.player.LegacyForgeFixtureLauncher;

class PsiPlayerPropertiesTest {

    @TempDir
    Path directory;

    @Test
    void officialForgeEnvironmentIsReady() throws Throwable {
        LegacyForgeFixtureLauncher.run("environment", directory.toFile());
    }

    @Test
    void bindsRealPlayersAndCopiesWithoutSharingOwnersOrData() throws Throwable {
        LegacyForgeFixtureLauncher.run("owners", directory.toFile());
    }

    @Test
    void rejectsMissingAndWrongTypedRegistration() throws Throwable {
        LegacyForgeFixtureLauncher.run("collision", directory.toFile());
    }

    @Test
    void clientEidosCountdownsExpireIndependently() {
        PsiPlayerProperties properties = new PsiPlayerProperties();
        properties.state().eidosAnchorTime(3);
        properties.beginEidosReversal(2);
        properties.tickEidosDisplay();
        assertTrue(properties.eidosReverting());
        assertEquals(1, properties.eidosReversionTime());
        assertEquals(2, properties.state().eidosAnchorTime());

        properties.tickEidosDisplay();
        assertFalse(properties.eidosReverting());
        assertEquals(0, properties.eidosReversionTime());
        assertEquals(1, properties.state().eidosAnchorTime());
        properties.tickEidosDisplay();
        assertEquals(0, properties.state().eidosAnchorTime());
    }

    @Test
    void canonicalRoundTripPreservesExtensionsAndDoesNotAliasInputsOrOutputs() {
        PsiPlayerProperties properties = new PsiPlayerProperties();
        assertNull(properties.boundPlayer());
        NBTTagCompound input = canonical();
        properties.loadNBTData(input);
        assertEquals(
            1234,
            properties.state()
                .availablePsi());
        assertEquals(
            17,
            properties.state()
                .regenCooldown());
        assertTrue(
            properties.state()
                .overflowed());
        input.getCompoundTag("PsiData")
            .getCompoundTag("external")
            .setString("value", "changed");
        input.getCompoundTag("PsiData")
            .getCompoundTag("customData")
            .getCompoundTag("nested")
            .setInteger("addon", 0);
        properties.state()
            .availablePsi(900);
        NBTTagCompound saved = new NBTTagCompound();
        saved.setString("CustomHost", "keep");
        saved.setTag("ForgeData", legacy(50).getCompoundTag("ForgeData"));
        NBTTagCompound priorLegacy = (NBTTagCompound) saved.getCompoundTag("ForgeData")
            .copy();
        properties.saveNBTData(saved);
        assertEquals("keep", saved.getString("CustomHost"));
        assertEquals(priorLegacy, saved.getCompoundTag("ForgeData"));
        NBTTagCompound data = saved.getCompoundTag("PsiData");
        assertEquals(900, data.getInteger("availablePsi"));
        assertEquals(17, data.getInteger("regenCd"));
        assertTrue(data.getBoolean("overflowed"));
        assertEquals(1.25, data.getDouble("eidosAnchorX"));
        assertEquals(-2.5, data.getDouble("eidosAnchorY"));
        assertEquals(3.75, data.getDouble("eidosAnchorZ"));
        assertEquals(-45.5, data.getDouble("eidosAnchorPitch"));
        assertEquals(120.25, data.getDouble("eidosAnchorYaw"));
        assertEquals(97, data.getInteger("eidosAnchorTime"));
        assertEquals(
            "future",
            data.getCompoundTag("external")
                .getString("value"));
        assertEquals(
            8,
            data.getCompoundTag("customData")
                .getCompoundTag("nested")
                .getInteger("addon"));
        data.getCompoundTag("customData")
            .getCompoundTag("nested")
            .setInteger("addon", 0);
        data.getCompoundTag("external")
            .setString("value", "changed");
        NBTTagCompound again = new NBTTagCompound();
        properties.saveNBTData(again);
        assertEquals(
            "future",
            again.getCompoundTag("PsiData")
                .getCompoundTag("external")
                .getString("value"));
        assertEquals(
            8,
            properties.getCustomData()
                .getCompoundTag("nested")
                .getInteger("addon"));
    }

    @Test
    void legacyFallbackCanonicalPriorityAndInvalidPathsReplaceStateWithoutMutatingInput() {
        PsiPlayerProperties properties = new PsiPlayerProperties();
        NBTTagCompound input = legacy(50);
        NBTTagCompound before = (NBTTagCompound) input.copy();
        properties.loadNBTData(input);
        assertEquals(
            50,
            properties.state()
                .availablePsi());
        assertEquals(before, input);
        input.setTag("PsiData", canonical().getCompoundTag("PsiData"));
        properties.loadNBTData(input);
        assertEquals(
            1234,
            properties.state()
                .availablePsi());
        input.setString("PsiData", "wrong");
        properties.loadNBTData(input);
        assertEquals(
            50,
            properties.state()
                .availablePsi());
        for (String path : new String[] { "missing", "canonical", "forge", "persisted", "data" }) {
            properties.loadNBTData(canonical());
            NBTTagCompound invalid = new NBTTagCompound();
            if (path.equals("canonical")) invalid.setString("PsiData", "wrong");
            if (path.equals("forge")) invalid.setString("ForgeData", "wrong");
            if (path.equals("persisted")) {
                NBTTagCompound forge = new NBTTagCompound();
                forge.setString("PlayerPersisted", "wrong");
                invalid.setTag("ForgeData", forge);
            }
            if (path.equals("data")) {
                invalid = legacy(50);
                invalid.getCompoundTag("ForgeData")
                    .getCompoundTag("PlayerPersisted")
                    .setString("PsiData", "wrong");
            }
            NBTTagCompound unchanged = (NBTTagCompound) invalid.copy();
            properties.loadNBTData(invalid);
            assertEquals(
                0,
                properties.state()
                    .availablePsi(),
                path);
            assertEquals(
                0,
                properties.state()
                    .regenCooldown(),
                path);
            assertFalse(
                properties.state()
                    .overflowed(),
                path);
            assertTrue(
                properties.getCustomData()
                    .hasNoTags(),
                path);
            assertFalse(
                properties.state()
                    .write()
                    .hasKey("external"),
                path);
            assertEquals(unchanged, invalid);
        }
    }

    @Test
    void ownerCustomDataIsMutableLazyAndTracksStateSetterWhilePublicGetterIsIsolated() {
        PsiPlayerProperties properties = new PsiPlayerProperties();
        assertFalse(
            properties.state()
                .write()
                .hasKey("customData"));
        NBTTagCompound ownerData = properties.getCustomData();
        assertSame(ownerData, properties.getCustomData());
        ownerData.setInteger("addon", 8);
        properties.state()
            .customData()
            .setInteger("addon", 0);
        NBTTagCompound saved = new NBTTagCompound();
        properties.saveNBTData(saved);
        assertEquals(
            8,
            saved.getCompoundTag("PsiData")
                .getCompoundTag("customData")
                .getInteger("addon"));
        NBTTagCompound replacement = new NBTTagCompound();
        replacement.setInteger("addon", 9);
        properties.state()
            .customData(replacement);
        replacement.setInteger("addon", 0);
        assertEquals(
            9,
            properties.getCustomData()
                .getInteger("addon"));
        assertNotSame(ownerData, properties.getCustomData());
    }

    private static NBTTagCompound legacy(int energy) {
        NBTTagCompound entity = new NBTTagCompound();
        NBTTagCompound forge = new NBTTagCompound();
        NBTTagCompound persisted = new NBTTagCompound();
        NBTTagCompound data = canonical().getCompoundTag("PsiData");
        data.setInteger("availablePsi", energy);
        persisted.setTag("PsiData", data);
        forge.setTag("PlayerPersisted", persisted);
        entity.setTag("ForgeData", forge);
        return entity;
    }

    private static NBTTagCompound canonical() {
        NBTTagCompound entity = new NBTTagCompound();
        NBTTagCompound data = new NBTTagCompound();
        data.setInteger("availablePsi", 1234);
        data.setInteger("regenCd", 17);
        data.setBoolean("overflowed", true);
        data.setDouble("eidosAnchorX", 1.25);
        data.setDouble("eidosAnchorY", -2.5);
        data.setDouble("eidosAnchorZ", 3.75);
        data.setDouble("eidosAnchorPitch", -45.5);
        data.setDouble("eidosAnchorYaw", 120.25);
        data.setInteger("eidosAnchorTime", 97);
        NBTTagCompound external = new NBTTagCompound();
        external.setString("value", "future");
        data.setTag("external", external);
        NBTTagCompound custom = new NBTTagCompound();
        NBTTagCompound nested = new NBTTagCompound();
        nested.setInteger("addon", 8);
        custom.setTag("nested", nested);
        data.setTag("customData", custom);
        entity.setTag("PsiData", data);
        return entity;
    }
}
