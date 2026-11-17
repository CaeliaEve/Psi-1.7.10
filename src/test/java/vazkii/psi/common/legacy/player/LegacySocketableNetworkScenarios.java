package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.network.FMLEmbeddedChannel;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import cpw.mods.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import vazkii.psi.common.item.base.ModCADItem;
import vazkii.psi.common.network.PsiNetwork;
import vazkii.psi.common.network.message.MessageChangeSocketableSlot;

/** Focused native codec/handler coverage for the serverbound CAD slot message. */
final class LegacySocketableNetworkScenarios {

    static void run(String scenario, File directory) throws Exception {
        if (!scenario.endsWith("selected-slot")) throw new IllegalArgumentException(scenario);
        PsiNetwork.initialize();

        FMLEmbeddedChannel client = NetworkRegistry.INSTANCE.getChannel("psi", Side.CLIENT);
        FMLEmbeddedChannel server = NetworkRegistry.INSTANCE.getChannel("psi", Side.SERVER);
        assertNotNull(client);
        assertNotNull(server);
        assertEquals(5, LegacyEnergyNetworkScenarios.handlerCount(client));
        assertEquals(2, LegacyEnergyNetworkScenarios.handlerCount(server));

        MessageChangeSocketableSlot message = new MessageChangeSocketableSlot(7);
        FMLProxyPacket packet = (FMLProxyPacket) PsiNetwork.channel().getPacketFrom(message);
        try {
            ByteBuf wire = packet.payload();
            assertEquals("psi", packet.channel());
            assertEquals(6, wire.readUnsignedByte());
            assertEquals(7, wire.readInt());
            assertEquals(0, wire.readableBytes());
        } finally {
            packet.payload().release();
        }

        MessageChangeSocketableSlot decoded = new MessageChangeSocketableSlot();
        io.netty.buffer.ByteBuf bytes = io.netty.buffer.Unpooled.buffer().writeInt(-3);
        try {
            decoded.fromBytes(bytes);
        } finally {
            bytes.release();
        }
        assertEquals(-3, decoded.slot());

        EntityPlayer player = LegacyPlayerFixture.player(LegacyPlayerFixture.world(directory), "socketable");
        ItemStack cad = new ItemStack(ModCADItem.CAD);
        player.inventory.setInventorySlotContents(player.inventory.currentItem, cad);
        decoded.apply(player);
        assertEquals(-3, vazkii.psi.api.cad.ISocketable.socketable(cad).getSelectedSlot());

        player.inventory.setInventorySlotContents(player.inventory.currentItem, new ItemStack(net.minecraft.init.Items.stick));
        new MessageChangeSocketableSlot(9).apply(player);
        assertEquals(-3, vazkii.psi.api.cad.ISocketable.socketable(cad).getSelectedSlot());
        System.out.println("SOCKETABLE_NETWORK_EVIDENCE registered codec/server handler and held-CAD mutation");
    }
}
