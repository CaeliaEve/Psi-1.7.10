package vazkii.psi.common;

import net.minecraft.network.INetHandler;

import vazkii.psi.common.network.message.EnergyMessage;

/** Dedicated-server boundary; only the injected client proxy may accept client packets. */
public class CommonProxy {

    public void registerHandlers() {}

    public void enqueue(INetHandler connection, EnergyMessage message) {
        throw new IllegalStateException("Client energy packet received through the server proxy");
    }
}
