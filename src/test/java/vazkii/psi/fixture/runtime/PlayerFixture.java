package vazkii.psi.fixture.runtime;

import java.io.File;
import java.util.UUID;
import java.util.function.Consumer;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;
import net.minecraft.world.WorldProviderSurface;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.ChunkProviderFlat;
import net.minecraft.world.storage.SaveHandler;

import com.mojang.authlib.GameProfile;

public final class PlayerFixture {

    public static World world(File directory) {
        return new FixtureWorld(directory);
    }

    public static EntityPlayer player(World world, String name) {
        return player(world, name, ignored -> {});
    }

    public static EntityPlayer player(World world, String name, Consumer<IChatComponent> chat) {
        return new FixturePlayer(world, name, chat);
    }

    private static final class FixtureWorld extends World {

        FixtureWorld(File directory) {
            super(
                new SaveHandler(directory, "world", false),
                "world",
                new WorldSettings(1L, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
                new WorldProviderSurface(),
                new Profiler());
        }

        protected IChunkProvider createChunkProvider() {
            return new ChunkProviderFlat(this, 1L, false, null);
        }

        protected int func_152379_p() {
            return 0;
        }

        public Entity getEntityByID(int id) {
            return null;
        }
    }

    private static final class FixturePlayer extends EntityPlayer {

        private final Consumer<IChatComponent> chat;

        FixturePlayer(World world, String name, Consumer<IChatComponent> chat) {
            super(world, new GameProfile(UUID.randomUUID(), name));
            this.chat = chat;
        }

        public void addChatMessage(IChatComponent message) {
            chat.accept(message);
        }

        public boolean canCommandSenderUseCommand(int permissionLevel, String command) {
            return false;
        }

        public net.minecraft.util.ChunkCoordinates getPlayerCoordinates() {
            return new net.minecraft.util.ChunkCoordinates(0, 64, 0);
        }
    }
}
