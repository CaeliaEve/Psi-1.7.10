package vazkii.psi.common.network;

import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.world.WorldServer;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Defers inventory changes and spell triggers from Netty to the server END tick. */
public final class ServerPacketQueue {

    private static final ServerPacketQueue INSTANCE = new ServerPacketQueue();
    private static final ConcurrentLinkedQueue<Pending> PACKETS = new ConcurrentLinkedQueue<>();
    private static boolean registered;

    private ServerPacketQueue() {}

    static synchronized void register() {
        if (registered) return;
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
        registered = true;
    }

    static void enqueue(NetHandlerPlayServer connection, Consumer<EntityPlayerMP> apply) {
        if (connection == null) return;
        EntityPlayerMP player = connection.playerEntity;
        if (player != null) PACKETS.add(new Pending(connection, player, apply));
    }

    public static void clear() {
        PACKETS.clear();
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Pending packet;
        while ((packet = PACKETS.poll()) != null) packet.applyIfCurrent();
    }

    private static final class Pending {

        private final NetHandlerPlayServer connection;
        private final EntityPlayerMP player;
        private final Consumer<EntityPlayerMP> apply;

        private Pending(NetHandlerPlayServer connection, EntityPlayerMP player, Consumer<EntityPlayerMP> apply) {
            this.connection = connection;
            this.player = player;
            this.apply = apply;
        }

        private void applyIfCurrent() {
            if (connection.playerEntity != player || player.playerNetServerHandler != connection
                || connection.netManager.getNetHandler() != connection
                || !connection.netManager.isChannelOpen()
                || !player.isEntityAlive()
                || !(player.worldObj instanceof WorldServer)
                || player.worldObj.isRemote) return;
            apply.accept(player);
        }
    }
}
