package vazkii.psi.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.INetHandler;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import vazkii.psi.common.CommonProxy;
import vazkii.psi.common.network.message.EnergyMessage;

/** The only boundary that links Minecraft's client singleton. */
public final class ClientProxy extends CommonProxy {

    private final ClientEnergyInbox inbox = new ClientEnergyInbox();
    private boolean registered;

    @Override
    public synchronized void registerHandlers() {
        if (registered) return;
        FMLCommonHandler.instance()
            .bus()
            .register(this);
        registered = true;
    }

    @Override
    public void enqueue(INetHandler connection, EnergyMessage message) {
        inbox.enqueue(connection, message);
    }

    @SubscribeEvent
    public void connected(FMLNetworkEvent.ClientConnectedToServerEvent event) {
        inbox.connected(event.handler);
    }

    @SubscribeEvent
    public void disconnected(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        inbox.disconnected(event.handler);
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        inbox.drain(minecraft.getNetHandler(), minecraft.thePlayer);
    }
}
