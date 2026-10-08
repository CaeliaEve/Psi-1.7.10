package vazkii.psi.client;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.INetHandler;
import vazkii.psi.common.network.message.EnergyMessage;

public final class ClientEnergyInbox {
    public void connected(INetHandler connection) {}
    public void disconnected(INetHandler connection) {}
    public void enqueue(INetHandler connection, EnergyMessage message) {}
    public void drain(INetHandler connection, EntityPlayer player) {}
}
