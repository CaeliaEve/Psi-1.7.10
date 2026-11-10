package vazkii.psi.common.legacy.programmer;

import java.util.concurrent.ConcurrentLinkedQueue;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import vazkii.psi.common.block.tile.TileProgrammer;
import vazkii.psi.common.network.message.MessageSpellModified;

/** Network threads capture edits; only the server END tick reads the target world. */
public final class ProgrammerEditQueue {

    private static final ProgrammerEditQueue INSTANCE = new ProgrammerEditQueue();
    private static final ConcurrentLinkedQueue<Edit> EDITS = new ConcurrentLinkedQueue<Edit>();
    private static boolean registered;

    private ProgrammerEditQueue() {}

    public static synchronized void register() {
        if (registered) return;
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
        registered = true;
    }

    public static void enqueue(NetHandlerPlayServer connection, MessageSpellModified message) {
        if (connection == null || message == null) return;
        EntityPlayerMP player = connection.playerEntity;
        if (player != null) EDITS.add(new Edit(connection, player, message.snapshot()));
    }

    public static void clear() {
        EDITS.clear();
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Edit edit;
        while ((edit = EDITS.poll()) != null) apply(edit);
    }

    private static void apply(Edit edit) {
        EntityPlayerMP player = edit.player;
        NetHandlerPlayServer connection = edit.connection;
        if (connection.playerEntity != player || player.playerNetServerHandler != connection
            || connection.netManager.getNetHandler() != connection
            || !connection.netManager.isChannelOpen()
            || !player.isEntityAlive()
            || !(player.worldObj instanceof WorldServer)) return;
        WorldServer world = (WorldServer) player.worldObj;
        MessageSpellModified message = edit.message;
        if (world.isRemote || player.dimension != message.dimension()
            || world.provider.dimensionId != message.dimension()) return;
        int x = message.x();
        int y = message.y();
        int z = message.z();
        if (x < -30000000 || x >= 30000000 || z < -30000000 || z >= 30000000 || y < 0 || y > 255) return;
        // blockExists checks the loaded chunk map; target lookup must follow this guard.
        if (!world.blockExists(x, y, z)) return;
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileProgrammer)) return;
        TileProgrammer programmer = (TileProgrammer) tile;
        if (!programmer.getEditId()
            .equals(message.editId())) return;
        programmer.setSpellFromEditor(player, message.spell());
    }

    private static final class Edit {

        final NetHandlerPlayServer connection;
        final EntityPlayerMP player;
        final MessageSpellModified message;

        Edit(NetHandlerPlayServer connection, EntityPlayerMP player, MessageSpellModified message) {
            this.connection = connection;
            this.player = player;
            this.message = message;
        }
    }
}
