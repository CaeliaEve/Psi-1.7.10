package vazkii.psi.client;

import net.minecraft.network.INetHandler;
import vazkii.psi.common.CommonProxy;
import vazkii.psi.common.network.message.EnergyMessage;

public final class ClientProxy extends CommonProxy {
    private final ClientEnergyInbox inbox = new ClientEnergyInbox();
    public void enqueue(INetHandler connection, EnergyMessage message) {}
}
