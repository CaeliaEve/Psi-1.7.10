package vazkii.psi.common.legacy.player;

import java.io.File;
import java.net.Proxy;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ItemInWorldManager;
import net.minecraft.server.management.ServerConfigurationManager;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.IChunkLoader;
import net.minecraft.world.storage.SaveHandler;

import com.mojang.authlib.GameProfile;

/** Native constructors without starting a server thread, socket or game loop. */
final class LegacyEnergyServerFixture {

    private static WorldServer activeWorld;

    static EntityPlayerMP player(File directory) {
        try {
            java.lang.reflect.Field side = cpw.mods.fml.relauncher.FMLRelaunchLog.class.getDeclaredField("side");
            side.setAccessible(true);
            side.set(null, cpw.mods.fml.relauncher.Side.SERVER);
            java.lang.reflect.Field home = cpw.mods.fml.relauncher.FMLRelaunchLog.class
                .getDeclaredField("minecraftHome");
            home.setAccessible(true);
            home.set(null, directory);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(error);
        }
        Server server = new Server(directory);
        // The native constructor creates a snooper Timer; release it so its context loader does not retain worlds.
        server.getPlayerUsageSnooper()
            .stopSnooper();
        server.func_152361_a(new ServerConfigurationManager(server) {});
        server.setBuildLimit(256);
        WorldServer world = new FixtureWorld(
            server,
            new MemorySaveHandler(directory),
            "mpworld",
            0,
            new WorldSettings(1L, WorldSettings.GameType.SURVIVAL, false, false, WorldType.FLAT),
            server.theProfiler);
        activeWorld = world;
        server.worldServers = new WorldServer[] { world };
        EntityPlayerMP player = new EntityPlayerMP(
            server,
            world,
            new GameProfile(UUID.randomUUID(), "mpenergy"),
            new ItemInWorldManager(world));
        // Vanilla login protection would otherwise reject overload before LivingHurt.
        try {
            java.lang.reflect.Field protection = EntityPlayerMP.class.getDeclaredField("field_147101_bU");
            protection.setAccessible(true);
            protection.setInt(player, 0);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(error);
        }
        player.setHealth(20F);
        return player;
    }

    static void cleanup() {
        if (activeWorld != null && net.minecraftforge.common.DimensionManager.getWorld(0) == activeWorld)
            net.minecraftforge.common.DimensionManager.setWorld(0, null);
        activeWorld = null;
    }

    /** Only chunk disk IO is replaced; vanilla generates and owns real Chunk instances. */
    private static final class MemorySaveHandler extends SaveHandler {

        private final IChunkLoader chunks = new net.minecraft.world.chunk.storage.AnvilChunkLoader(
            getWorldDirectory()) {

            private final java.util.Map<Long, Chunk> saved = new java.util.HashMap<Long, Chunk>();

            private long key(int x, int z) {
                return ((long) x << 32) | (z & 0xffffffffL);
            }

            public Chunk loadChunk(net.minecraft.world.World world, int x, int z) {
                return saved.get(key(x, z));
            }

            public void saveChunk(net.minecraft.world.World world, Chunk chunk) {
                saved.put(key(chunk.xPosition, chunk.zPosition), chunk);
            }

            public void saveExtraChunkData(net.minecraft.world.World world, Chunk chunk) {}

            public void chunkTick() {}

            public void saveExtraData() {}
        };

        MemorySaveHandler(File directory) {
            super(directory, "mpworld", false);
        }

        public IChunkLoader getChunkLoader(net.minecraft.world.WorldProvider provider) {
            return chunks;
        }
    }

    private static final class FixtureWorld extends WorldServer {

        FixtureWorld(MinecraftServer server, net.minecraft.world.storage.ISaveHandler save, String name, int dimension,
            WorldSettings settings, net.minecraft.profiler.Profiler profiler) {
            super(server, save, name, dimension, settings, profiler);
        }

        // Spawn terrain search is irrelevant to energy and can allocate hundreds of chunks in this small test JVM.
        protected void createSpawnPosition(WorldSettings settings) {
            worldInfo.setSpawnPosition(0, 64, 0);
        }
    }

    private static final class Server extends MinecraftServer {

        Server(File directory) {
            super(directory, Proxy.NO_PROXY);
        }

        protected boolean startServer() {
            return false;
        }

        public boolean canStructuresSpawn() {
            return false;
        }

        public WorldSettings.GameType getGameType() {
            return WorldSettings.GameType.SURVIVAL;
        }

        public EnumDifficulty func_147135_j() {
            return EnumDifficulty.NORMAL;
        }

        public boolean isHardcore() {
            return false;
        }

        public int getOpPermissionLevel() {
            return 0;
        }

        public boolean func_152363_m() {
            return false;
        }

        public boolean isDedicatedServer() {
            return true;
        }

        public boolean isCommandBlockEnabled() {
            return false;
        }

        public String shareToLAN(WorldSettings.GameType gameType, boolean cheats) {
            return null;
        }
    }
}
