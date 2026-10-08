# Review package: 9c8ae9e5d80f59a2a03f2a6032031f4f5f045277..2f05da153288c93c5de5189c7b0620e883f45aec

## Commits
2f05da1 feat: persist Psi state in real Forge player properties

## Files changed
 .../psi/common/legacy/player/PlayerPsiState.java   |   6 +-
 .../common/legacy/player/PsiPlayerProperties.java  |  91 ++++++++
 .../legacy/player/LegacyForgeFixtureLauncher.java  |  75 +++++++
 .../legacy/player/LegacyForgeFixtureRuntime.java   | 150 +++++++++++++
 .../common/legacy/player/LegacyPlayerFixture.java  |  70 ++++++
 .../legacy/player/PsiPlayerPropertiesTest.java     | 239 +++++++++++++++++++++
 6 files changed, 630 insertions(+), 1 deletion(-)

## Diff
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java b/src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java
index 7ad1e6a..fecf01f 100644
--- a/src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java
+++ b/src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java
@@ -42,24 +42,28 @@ public final class PlayerPsiState {
         PlayerPsiState result = new PlayerPsiState();
         result.availablePsi = availablePsi;
         result.regenCooldown = regenCooldown;
         result.overflowed = overflowed;
         result.root = (NBTTagCompound) root.copy();
         result.customData = customData == null ? null : (NBTTagCompound) customData.copy();
         return result;
     }
 
     public NBTTagCompound customData() {
+        return (NBTTagCompound) customDataForOwner().copy();
+    }
+
+    NBTTagCompound customDataForOwner() {
         if (customData == null) {
             customData = new NBTTagCompound();
         }
-        return (NBTTagCompound) customData.copy();
+        return customData;
     }
 
     public void customData(NBTTagCompound tag) {
         customData = (NBTTagCompound) tag.copy();
     }
 
     public int availablePsi() {
         return availablePsi;
     }
 
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java
new file mode 100644
index 0000000..875a988
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java
@@ -0,0 +1,91 @@
+package vazkii.psi.common.legacy.player;
+
+import java.lang.ref.WeakReference;
+
+import net.minecraft.entity.Entity;
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.nbt.NBTTagCompound;
+import net.minecraft.world.World;
+import net.minecraftforge.common.IExtendedEntityProperties;
+
+/** Player-owned persisted state; rebinding never resets progress. */
+public final class PsiPlayerProperties implements IExtendedEntityProperties {
+
+    public static final String KEY = "psi.player_data";
+    private PlayerPsiState state = new PlayerPsiState();
+    private WeakReference<EntityPlayer> owner = new WeakReference<>(null);
+
+    public PlayerPsiState state() {
+        return state;
+    }
+
+    public EntityPlayer boundPlayer() {
+        return owner.get();
+    }
+
+    @Override
+    public void init(Entity entity, World world) {
+        if (!(entity instanceof EntityPlayer)) {
+            throw new IllegalArgumentException("Psi properties require a player");
+        }
+        owner = new WeakReference<>((EntityPlayer) entity);
+    }
+
+    @Override
+    public void saveNBTData(NBTTagCompound tag) {
+        tag.setTag("PsiData", state.write());
+    }
+
+    @Override
+    public void loadNBTData(NBTTagCompound tag) {
+        PlayerPsiState loaded = new PlayerPsiState();
+        if (tag.hasKey("PsiData", 10)) {
+            loaded.read(tag.getCompoundTag("PsiData"));
+        } else if (tag.hasKey("ForgeData", 10)) {
+            NBTTagCompound forge = tag.getCompoundTag("ForgeData");
+            if (forge.hasKey("PlayerPersisted", 10)) {
+                NBTTagCompound persisted = forge.getCompoundTag("PlayerPersisted");
+                if (persisted.hasKey("PsiData", 10)) {
+                    loaded.read(persisted.getCompoundTag("PsiData"));
+                }
+            }
+        }
+        state = loaded;
+    }
+
+    /** Mutable owner data. The state's public accessor still returns an isolated copy. */
+    public NBTTagCompound getCustomData() {
+        return state.customDataForOwner();
+    }
+
+    public void copyFrom(PsiPlayerProperties source) {
+        state = source.state.copy();
+    }
+
+    public static PsiPlayerProperties attach(EntityPlayer player) {
+        IExtendedEntityProperties registered = player.getExtendedProperties(KEY);
+        if (registered == null) {
+            PsiPlayerProperties created = new PsiPlayerProperties();
+            String key = player.registerExtendedProperties(KEY, created);
+            if (!KEY.equals(key)) {
+                throw new IllegalStateException("Psi properties registered under unexpected key: " + key);
+            }
+            registered = created;
+        }
+        PsiPlayerProperties properties = checked(registered);
+        properties.init(player, player.worldObj);
+        return properties;
+    }
+
+    /** Lookup only: a transferred instance must not be rebound to its previous player. */
+    public static PsiPlayerProperties get(EntityPlayer player) {
+        return checked(player.getExtendedProperties(KEY));
+    }
+
+    private static PsiPlayerProperties checked(IExtendedEntityProperties registered) {
+        if (!(registered instanceof PsiPlayerProperties)) {
+            throw new IllegalStateException("Missing or invalid Psi player properties at " + KEY);
+        }
+        return (PsiPlayerProperties) registered;
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java
new file mode 100644
index 0000000..6a23aa8
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java
@@ -0,0 +1,75 @@
+package vazkii.psi.common.legacy.player;
+
+import java.io.File;
+import java.lang.reflect.InvocationTargetException;
+import java.net.URL;
+import java.net.URLClassLoader;
+import java.util.LinkedHashSet;
+import java.util.Map;
+import java.util.Set;
+
+import net.minecraft.launchwrapper.Launch;
+import net.minecraft.launchwrapper.LaunchClassLoader;
+
+final class LegacyForgeFixtureLauncher {
+
+    static void run(String scenario, File directory) throws Throwable {
+        ClassLoader context = Thread.currentThread()
+            .getContextClassLoader();
+        LaunchClassLoader original = Launch.classLoader;
+        Map<String, Object> blackboard = Launch.blackboard;
+        Set<URL> urls = new LinkedHashSet<>();
+        for (ClassLoader loader = LegacyForgeFixtureLauncher.class.getClassLoader(); loader
+            != null; loader = loader.getParent()) {
+            if (loader instanceof URLClassLoader) {
+                for (URL url : ((URLClassLoader) loader).getURLs()) {
+                    urls.add(url);
+                }
+            }
+        }
+        // JDK 9+ application loaders expose their runtime paths through this property.
+        if (urls.isEmpty()) {
+            for (String path : System.getProperty("java.class.path")
+                .split(java.util.regex.Pattern.quote(File.pathSeparator))) {
+                urls.add(
+                    new File(path).toURI()
+                        .toURL());
+            }
+        }
+        urls.add(
+            LegacyForgeFixtureLauncher.class.getProtectionDomain()
+                .getCodeSource()
+                .getLocation());
+        for (Class<?> type : new Class<?>[] { PlayerPsiState.class, net.minecraft.entity.player.EntityPlayer.class,
+            net.minecraftforge.common.IExtendedEntityProperties.class, LaunchClassLoader.class }) {
+            URL source = type.getProtectionDomain()
+                .getCodeSource()
+                .getLocation();
+            if (!urls.contains(source)) {
+                throw new IllegalStateException("Missing runtime code source: " + source);
+            }
+        }
+        try (LaunchClassLoader runtime = new LaunchClassLoader(urls.toArray(new URL[0]))) {
+            runtime.addClassLoaderExclusion("org.junit.");
+            runtime.addClassLoaderExclusion("org.opentest4j.");
+            runtime.addTransformerExclusion("vazkii.psi.");
+            Launch.classLoader = runtime;
+            Launch.blackboard = new java.util.HashMap<>();
+            Thread.currentThread()
+                .setContextClassLoader(runtime);
+            runtime.registerTransformer("cpw.mods.fml.common.asm.transformers.EventSubscriptionTransformer");
+            try {
+                runtime.loadClass("vazkii.psi.common.legacy.player.LegacyForgeFixtureRuntime")
+                    .getMethod("run", String.class, File.class)
+                    .invoke(null, scenario, directory);
+            } catch (InvocationTargetException exception) {
+                throw exception.getCause();
+            }
+        } finally {
+            Launch.classLoader = original;
+            Launch.blackboard = blackboard;
+            Thread.currentThread()
+                .setContextClassLoader(context);
+        }
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
new file mode 100644
index 0000000..e4c87b0
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
@@ -0,0 +1,150 @@
+package vazkii.psi.common.legacy.player;
+
+import static org.junit.jupiter.api.Assertions.*;
+
+import java.io.File;
+import java.lang.reflect.Field;
+import java.lang.reflect.Method;
+
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.init.Bootstrap;
+import net.minecraft.launchwrapper.LaunchClassLoader;
+import net.minecraft.nbt.NBTTagCompound;
+import net.minecraft.world.World;
+import net.minecraftforge.common.IExtendedEntityProperties;
+import net.minecraftforge.event.entity.EntityEvent.EntityConstructing;
+import net.minecraftforge.event.entity.player.PlayerEvent.Clone;
+
+import cpw.mods.fml.common.DummyModContainer;
+import cpw.mods.fml.common.LoadController;
+import cpw.mods.fml.common.Loader;
+import cpw.mods.fml.common.ModMetadata;
+import cpw.mods.fml.relauncher.FMLInjectionData;
+
+public final class LegacyForgeFixtureRuntime {
+
+    public static void run(String scenario, File directory) throws Exception {
+        assertSame(
+            LegacyForgeFixtureRuntime.class.getClassLoader(),
+            cpw.mods.fml.common.asm.transformers.EventSubscriptionTransformer.class.getClassLoader());
+        EntityConstructing constructing = EntityConstructing.class.getConstructor()
+            .newInstance();
+        Clone clone = Clone.class.getConstructor()
+            .newInstance();
+        assertNotSame(
+            constructing.getListenerList(),
+            clone.getListenerList(),
+            "Official event transformation required");
+        Method build = FMLInjectionData.class.getDeclaredMethod("build", File.class, LaunchClassLoader.class);
+        build.setAccessible(true);
+        build.invoke(null, directory, LegacyForgeFixtureRuntime.class.getClassLoader());
+        Loader.injectData(FMLInjectionData.data());
+        Loader loader = Loader.instance();
+        LoadController controller = new LoadController(loader);
+        // Vanilla bootstraps before FML installs its controller; null chooses minecraft: keys.
+        set(loader, "modController", null);
+        Bootstrap.func_151354_b();
+        assertNotNull(net.minecraft.init.Blocks.fire);
+        assertSame(net.minecraft.init.Blocks.fire, net.minecraft.block.Block.blockRegistry.getObject("minecraft:fire"));
+        assertFalse(net.minecraft.block.Block.blockRegistry.containsKey("Minecraft:fire"));
+        set(loader, "modController", controller);
+        ModMetadata metadata = new ModMetadata();
+        metadata.modId = "psi_fixture";
+        metadata.name = "Psi fixture";
+        metadata.version = "1";
+        set(controller, "activeContainer", new DummyModContainer(metadata));
+        if (scenario.equals("environment")) return;
+        World world = LegacyPlayerFixture.world(directory);
+        EntityPlayer oldPlayer = LegacyPlayerFixture.player(world, "old");
+        EntityPlayer newPlayer = LegacyPlayerFixture.player(world, "new");
+        if (scenario.equals("owners")) {
+            PsiPlayerProperties oldData = PsiPlayerProperties.attach(oldPlayer);
+            assertSame(oldData, PsiPlayerProperties.attach(oldPlayer));
+            assertSame(oldData, PsiPlayerProperties.get(oldPlayer));
+            assertSame(oldPlayer, oldData.boundPlayer());
+            oldData.state()
+                .availablePsi(100);
+            NBTTagCompound nested = new NBTTagCompound();
+            nested.setInteger("addon", 8);
+            oldData.getCustomData()
+                .setTag("nested", nested);
+            oldData.init(oldPlayer, world);
+            assertEquals(
+                100,
+                oldData.state()
+                    .availablePsi());
+            assertEquals(
+                8,
+                oldData.getCustomData()
+                    .getCompoundTag("nested")
+                    .getInteger("addon"));
+            PsiPlayerProperties newData = PsiPlayerProperties.attach(newPlayer);
+            newData.copyFrom(oldData);
+            assertEquals(
+                oldData.state()
+                    .write(),
+                newData.state()
+                    .write());
+            assertSame(newPlayer, newData.boundPlayer());
+            assertEquals(
+                100,
+                newData.state()
+                    .availablePsi());
+            newData.state()
+                .availablePsi(50);
+            newData.getCustomData()
+                .getCompoundTag("nested")
+                .setInteger("addon", 9);
+            assertEquals(
+                100,
+                oldData.state()
+                    .availablePsi());
+            assertEquals(
+                8,
+                oldData.getCustomData()
+                    .getCompoundTag("nested")
+                    .getInteger("addon"));
+            oldData.state()
+                .availablePsi(200);
+            oldData.getCustomData()
+                .getCompoundTag("nested")
+                .setInteger("addon", 7);
+            assertEquals(
+                50,
+                newData.state()
+                    .availablePsi());
+            assertEquals(
+                9,
+                newData.getCustomData()
+                    .getCompoundTag("nested")
+                    .getInteger("addon"));
+            oldData.init(newPlayer, world);
+            assertSame(oldData, PsiPlayerProperties.get(oldPlayer));
+            assertSame(newPlayer, oldData.boundPlayer(), "get must never rebind shared properties");
+            assertThrows(IllegalArgumentException.class, () -> oldData.init(null, world));
+            assertThrows(
+                IllegalArgumentException.class,
+                () -> oldData.init(new net.minecraft.entity.item.EntityItem(world), world));
+        } else if (scenario.equals("collision")) {
+            assertThrows(IllegalStateException.class, () -> PsiPlayerProperties.get(oldPlayer));
+            oldPlayer.registerExtendedProperties(PsiPlayerProperties.KEY, new IExtendedEntityProperties() {
+
+                public void init(net.minecraft.entity.Entity entity, World ownerWorld) {}
+
+                public void saveNBTData(NBTTagCompound tag) {}
+
+                public void loadNBTData(NBTTagCompound tag) {}
+            });
+            assertThrows(IllegalStateException.class, () -> PsiPlayerProperties.get(oldPlayer));
+            assertThrows(IllegalStateException.class, () -> PsiPlayerProperties.attach(oldPlayer));
+            assertNull(oldPlayer.getExtendedProperties(PsiPlayerProperties.KEY + "1"));
+        } else throw new IllegalArgumentException(scenario);
+    }
+
+    private static void set(Object target, String name, Object value) throws Exception {
+        Field field = target.getClass()
+            .getDeclaredField(name);
+        field.setAccessible(true);
+        field.set(target, value);
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyPlayerFixture.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyPlayerFixture.java
new file mode 100644
index 0000000..d7bc342
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyPlayerFixture.java
@@ -0,0 +1,70 @@
+package vazkii.psi.common.legacy.player;
+
+import java.io.File;
+import java.util.UUID;
+
+import net.minecraft.entity.Entity;
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.profiler.Profiler;
+import net.minecraft.util.IChatComponent;
+import net.minecraft.world.World;
+import net.minecraft.world.WorldProviderSurface;
+import net.minecraft.world.WorldSettings;
+import net.minecraft.world.WorldType;
+import net.minecraft.world.chunk.IChunkProvider;
+import net.minecraft.world.gen.ChunkProviderFlat;
+import net.minecraft.world.storage.SaveHandler;
+
+import com.mojang.authlib.GameProfile;
+
+final class LegacyPlayerFixture {
+
+    static World world(File directory) {
+        return new FixtureWorld(directory);
+    }
+
+    static EntityPlayer player(World world, String name) {
+        return new FixturePlayer(world, name);
+    }
+
+    private static final class FixtureWorld extends World {
+
+        FixtureWorld(File directory) {
+            super(
+                new SaveHandler(directory, "world", false),
+                "world",
+                new WorldSettings(1L, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
+                new WorldProviderSurface(),
+                new Profiler());
+        }
+
+        protected IChunkProvider createChunkProvider() {
+            return new ChunkProviderFlat(this, 1L, false, null);
+        }
+
+        protected int func_152379_p() {
+            return 0;
+        }
+
+        public Entity getEntityByID(int id) {
+            return null;
+        }
+    }
+
+    private static final class FixturePlayer extends EntityPlayer {
+
+        FixturePlayer(World world, String name) {
+            super(world, new GameProfile(UUID.randomUUID(), name));
+        }
+
+        public void addChatMessage(IChatComponent message) {}
+
+        public boolean canCommandSenderUseCommand(int permissionLevel, String command) {
+            return false;
+        }
+
+        public net.minecraft.util.ChunkCoordinates getPlayerCoordinates() {
+            return new net.minecraft.util.ChunkCoordinates(0, 64, 0);
+        }
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/PsiPlayerPropertiesTest.java b/src/test/java/vazkii/psi/common/legacy/player/PsiPlayerPropertiesTest.java
new file mode 100644
index 0000000..6974e7e
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/PsiPlayerPropertiesTest.java
@@ -0,0 +1,239 @@
+package vazkii.psi.common.legacy.player;
+
+import static org.junit.jupiter.api.Assertions.*;
+
+import java.nio.file.Path;
+
+import net.minecraft.nbt.NBTTagCompound;
+
+import org.junit.jupiter.api.Test;
+import org.junit.jupiter.api.io.TempDir;
+
+class PsiPlayerPropertiesTest {
+
+    @TempDir
+    Path directory;
+
+    @Test
+    void officialForgeEnvironmentIsReady() throws Throwable {
+        LegacyForgeFixtureLauncher.run("environment", directory.toFile());
+    }
+
+    @Test
+    void bindsRealPlayersAndCopiesWithoutSharingOwnersOrData() throws Throwable {
+        LegacyForgeFixtureLauncher.run("owners", directory.toFile());
+    }
+
+    @Test
+    void rejectsMissingAndWrongTypedRegistration() throws Throwable {
+        LegacyForgeFixtureLauncher.run("collision", directory.toFile());
+    }
+
+    @Test
+    void canonicalRoundTripPreservesExtensionsAndDoesNotAliasInputsOrOutputs() {
+        PsiPlayerProperties properties = new PsiPlayerProperties();
+        assertNull(properties.boundPlayer());
+        NBTTagCompound input = canonical();
+        properties.loadNBTData(input);
+        assertEquals(
+            1234,
+            properties.state()
+                .availablePsi());
+        assertEquals(
+            17,
+            properties.state()
+                .regenCooldown());
+        assertTrue(
+            properties.state()
+                .overflowed());
+        input.getCompoundTag("PsiData")
+            .getCompoundTag("external")
+            .setString("value", "changed");
+        input.getCompoundTag("PsiData")
+            .getCompoundTag("customData")
+            .getCompoundTag("nested")
+            .setInteger("addon", 0);
+        properties.state()
+            .availablePsi(900);
+        NBTTagCompound saved = new NBTTagCompound();
+        saved.setString("CustomHost", "keep");
+        saved.setTag("ForgeData", legacy(50).getCompoundTag("ForgeData"));
+        NBTTagCompound priorLegacy = (NBTTagCompound) saved.getCompoundTag("ForgeData")
+            .copy();
+        properties.saveNBTData(saved);
+        assertEquals("keep", saved.getString("CustomHost"));
+        assertEquals(priorLegacy, saved.getCompoundTag("ForgeData"));
+        NBTTagCompound data = saved.getCompoundTag("PsiData");
+        assertEquals(900, data.getInteger("availablePsi"));
+        assertEquals(17, data.getInteger("regenCd"));
+        assertTrue(data.getBoolean("overflowed"));
+        assertEquals(1.25, data.getDouble("eidosAnchorX"));
+        assertEquals(-2.5, data.getDouble("eidosAnchorY"));
+        assertEquals(3.75, data.getDouble("eidosAnchorZ"));
+        assertEquals(-45.5, data.getDouble("eidosAnchorPitch"));
+        assertEquals(120.25, data.getDouble("eidosAnchorYaw"));
+        assertEquals(97, data.getInteger("eidosAnchorTime"));
+        assertEquals(
+            "future",
+            data.getCompoundTag("external")
+                .getString("value"));
+        assertEquals(
+            8,
+            data.getCompoundTag("customData")
+                .getCompoundTag("nested")
+                .getInteger("addon"));
+        data.getCompoundTag("customData")
+            .getCompoundTag("nested")
+            .setInteger("addon", 0);
+        data.getCompoundTag("external")
+            .setString("value", "changed");
+        NBTTagCompound again = new NBTTagCompound();
+        properties.saveNBTData(again);
+        assertEquals(
+            "future",
+            again.getCompoundTag("PsiData")
+                .getCompoundTag("external")
+                .getString("value"));
+        assertEquals(
+            8,
+            properties.getCustomData()
+                .getCompoundTag("nested")
+                .getInteger("addon"));
+    }
+
+    @Test
+    void legacyFallbackCanonicalPriorityAndInvalidPathsReplaceStateWithoutMutatingInput() {
+        PsiPlayerProperties properties = new PsiPlayerProperties();
+        NBTTagCompound input = legacy(50);
+        NBTTagCompound before = (NBTTagCompound) input.copy();
+        properties.loadNBTData(input);
+        assertEquals(
+            50,
+            properties.state()
+                .availablePsi());
+        assertEquals(before, input);
+        input.setTag("PsiData", canonical().getCompoundTag("PsiData"));
+        properties.loadNBTData(input);
+        assertEquals(
+            1234,
+            properties.state()
+                .availablePsi());
+        input.setString("PsiData", "wrong");
+        properties.loadNBTData(input);
+        assertEquals(
+            50,
+            properties.state()
+                .availablePsi());
+        for (String path : new String[] { "missing", "canonical", "forge", "persisted", "data" }) {
+            properties.loadNBTData(canonical());
+            NBTTagCompound invalid = new NBTTagCompound();
+            if (path.equals("canonical")) invalid.setString("PsiData", "wrong");
+            if (path.equals("forge")) invalid.setString("ForgeData", "wrong");
+            if (path.equals("persisted")) {
+                NBTTagCompound forge = new NBTTagCompound();
+                forge.setString("PlayerPersisted", "wrong");
+                invalid.setTag("ForgeData", forge);
+            }
+            if (path.equals("data")) {
+                invalid = legacy(50);
+                invalid.getCompoundTag("ForgeData")
+                    .getCompoundTag("PlayerPersisted")
+                    .setString("PsiData", "wrong");
+            }
+            NBTTagCompound unchanged = (NBTTagCompound) invalid.copy();
+            properties.loadNBTData(invalid);
+            assertEquals(
+                0,
+                properties.state()
+                    .availablePsi(),
+                path);
+            assertEquals(
+                0,
+                properties.state()
+                    .regenCooldown(),
+                path);
+            assertFalse(
+                properties.state()
+                    .overflowed(),
+                path);
+            assertTrue(
+                properties.getCustomData()
+                    .hasNoTags(),
+                path);
+            assertFalse(
+                properties.state()
+                    .write()
+                    .hasKey("external"),
+                path);
+            assertEquals(unchanged, invalid);
+        }
+    }
+
+    @Test
+    void ownerCustomDataIsMutableLazyAndTracksStateSetterWhilePublicGetterIsIsolated() {
+        PsiPlayerProperties properties = new PsiPlayerProperties();
+        assertFalse(
+            properties.state()
+                .write()
+                .hasKey("customData"));
+        NBTTagCompound ownerData = properties.getCustomData();
+        assertSame(ownerData, properties.getCustomData());
+        ownerData.setInteger("addon", 8);
+        properties.state()
+            .customData()
+            .setInteger("addon", 0);
+        NBTTagCompound saved = new NBTTagCompound();
+        properties.saveNBTData(saved);
+        assertEquals(
+            8,
+            saved.getCompoundTag("PsiData")
+                .getCompoundTag("customData")
+                .getInteger("addon"));
+        NBTTagCompound replacement = new NBTTagCompound();
+        replacement.setInteger("addon", 9);
+        properties.state()
+            .customData(replacement);
+        replacement.setInteger("addon", 0);
+        assertEquals(
+            9,
+            properties.getCustomData()
+                .getInteger("addon"));
+        assertNotSame(ownerData, properties.getCustomData());
+    }
+
+    private static NBTTagCompound legacy(int energy) {
+        NBTTagCompound entity = new NBTTagCompound();
+        NBTTagCompound forge = new NBTTagCompound();
+        NBTTagCompound persisted = new NBTTagCompound();
+        NBTTagCompound data = canonical().getCompoundTag("PsiData");
+        data.setInteger("availablePsi", energy);
+        persisted.setTag("PsiData", data);
+        forge.setTag("PlayerPersisted", persisted);
+        entity.setTag("ForgeData", forge);
+        return entity;
+    }
+
+    private static NBTTagCompound canonical() {
+        NBTTagCompound entity = new NBTTagCompound();
+        NBTTagCompound data = new NBTTagCompound();
+        data.setInteger("availablePsi", 1234);
+        data.setInteger("regenCd", 17);
+        data.setBoolean("overflowed", true);
+        data.setDouble("eidosAnchorX", 1.25);
+        data.setDouble("eidosAnchorY", -2.5);
+        data.setDouble("eidosAnchorZ", 3.75);
+        data.setDouble("eidosAnchorPitch", -45.5);
+        data.setDouble("eidosAnchorYaw", 120.25);
+        data.setInteger("eidosAnchorTime", 97);
+        NBTTagCompound external = new NBTTagCompound();
+        external.setString("value", "future");
+        data.setTag("external", external);
+        NBTTagCompound custom = new NBTTagCompound();
+        NBTTagCompound nested = new NBTTagCompound();
+        nested.setInteger("addon", 8);
+        custom.setTag("nested", nested);
+        data.setTag("customData", custom);
+        entity.setTag("PsiData", data);
+        return entity;
+    }
+}
