package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLEmbeddedChannel;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import vazkii.psi.Psi;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.exosuit.PsiArmorEvent;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.common.item.ItemExosuitController;
import vazkii.psi.common.item.armor.ItemPsimetalArmor;
import vazkii.psi.common.item.armor.ItemPsimetalExosuitBoots;
import vazkii.psi.common.item.armor.ItemPsimetalExosuitHelmet;
import vazkii.psi.common.item.base.ModCADItem;
import vazkii.psi.common.item.base.ModSpellItems;
import vazkii.psi.common.spell.SpellDocument;
import vazkii.psi.common.network.PsiNetwork;
import vazkii.psi.common.network.message.MessageChangeControllerSlot;
import vazkii.psi.common.network.message.MessageChangeSocketableSlot;
import vazkii.psi.common.network.message.MessageFlashRingSync;
import vazkii.psi.common.network.message.MessageTriggerJumpSpell;
import vazkii.psi.fixture.runtime.EnergyServerFixture;

/** Exercise the registered client-to-server handlers through Forge on a worker thread. */
public final class LegacySocketableNetworkScenarios {

    public static void run(String scenario, File directory) throws Exception {
        if (!scenario.endsWith("selected-slot")) throw new IllegalArgumentException(scenario);
        PsiNetwork.initialize();

        FMLEmbeddedChannel server = NetworkRegistry.INSTANCE.getChannel("psi", Side.SERVER);
        assertNotNull(server);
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

        EntityPlayerMP player = EnergyServerFixture.player(directory);
        EmbeddedChannel transport = LegacyEnergyNetworkScenarios.transport(player);
        server.attr(NetworkRegistry.NET_HANDLER).set(player.playerNetServerHandler);
        try {
            ItemStack cad = hold(player, new ItemStack(ModCADItem.CAD));
            assertDeferred(server, decoded, () -> assertEquals(0, ISocketable.socketable(cad).getSelectedSlot()));
            assertEquals(-3, ISocketable.socketable(cad).getSelectedSlot());

            ItemStack controller = hold(player, new ItemStack(ModSpellItems.EXOSUIT_CONTROLLER));
            MessageChangeControllerSlot mapping = new MessageChangeControllerSlot(2, 4);
            assertDeferred(server, mapping, () -> assertFalse(controller.hasTagCompound()));
            assertEquals(2, ItemExosuitController.selectedControlSlot(controller));
            assertEquals(4, ItemExosuitController.mappedSlot(controller, 2));

            ItemStack helmet = new ItemStack(new ItemPsimetalExosuitHelmet(ItemArmor.ArmorMaterial.IRON, 0));
            ItemStack exosuitBoots = new ItemStack(new ItemPsimetalExosuitBoots(ItemArmor.ArmorMaterial.IRON, 0));
            player.inventory.armorInventory[3] = helmet;
            player.inventory.armorInventory[0] = exosuitBoots;
            ISocketable helmetMagazine = ISocketable.socketable(helmet);
            ISocketable bootsMagazine = ISocketable.socketable(exosuitBoots);
            assertDeferred(server, new MessageChangeControllerSlot(0, 2), () -> {
                assertEquals(2, ItemExosuitController.selectedControlSlot(controller));
                assertEquals(0, helmetMagazine.getSelectedSlot());
            });
            assertEquals(0, ItemExosuitController.selectedControlSlot(controller));
            assertEquals(2, ItemExosuitController.mappedSlot(controller, 0));
            assertEquals(2, helmetMagazine.getSelectedSlot());
            assertEquals(0, bootsMagazine.getSelectedSlot());

            assertDeferred(server, new MessageChangeControllerSlot(3, 1), () -> {
                assertEquals(0, ItemExosuitController.selectedControlSlot(controller));
                assertEquals(0, bootsMagazine.getSelectedSlot());
            });
            assertEquals(3, ItemExosuitController.selectedControlSlot(controller));
            assertEquals(1, ItemExosuitController.mappedSlot(controller, 3));
            assertEquals(1, bootsMagazine.getSelectedSlot());
            assertEquals(2, helmetMagazine.getSelectedSlot());

            new MessageChangeControllerSlot(0, 99).apply(player);
            new MessageChangeControllerSlot(4, 0).apply(player);
            assertEquals(3, ItemExosuitController.selectedControlSlot(controller));
            assertEquals(2, helmetMagazine.getSelectedSlot());

            ItemStack ring = hold(player, new ItemStack(ModSpellItems.FLASH_RING));
            player.setSneaking(true);
            MessageFlashRingSync spell = new MessageFlashRingSync(new SpellDocument("queued", new UUID(1, 2)));
            assertDeferred(server, spell, () -> assertFalse(ISpellAcceptor.hasSpell(ring)));
            assertEquals("queued", ISpellAcceptor.acceptor(ring).getSpell().name());

            JumpRecorder boots = new JumpRecorder();
            player.inventory.armorInventory[0] = new ItemStack(boots);
            MessageTriggerJumpSpell jump = new MessageTriggerJumpSpell();
            assertDeferred(server, jump, () -> assertNull(boots.triggeredOn));
            assertSame(Thread.currentThread(), boots.triggeredOn);

            hold(player, controller);
            deliver(server, new MessageChangeControllerSlot(2, 9));
            Psi.INSTANCE.serverStopped(new FMLServerStoppedEvent());
            tick(TickEvent.Phase.END);
            assertEquals(4, ItemExosuitController.mappedSlot(controller, 2), "discard packets on server stop");

            deliver(server, new MessageChangeControllerSlot(2, 9));
            player.playerNetServerHandler.netManager.closeChannel(new ChatComponentText("fixture disconnected"));
            tick(TickEvent.Phase.END);
            assertEquals(4, ItemExosuitController.mappedSlot(controller, 2), "discard packets from a closed connection");
        } finally {
            Psi.INSTANCE.serverStopped(new FMLServerStoppedEvent());
            server.attr(NetworkRegistry.NET_HANDLER).set(null);
            transport.finish();
            EnergyServerFixture.cleanup();
            net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
        }
    }

    private static ItemStack hold(EntityPlayer player, ItemStack stack) {
        player.inventory.setInventorySlotContents(player.inventory.currentItem, stack);
        return stack;
    }

    private static void assertDeferred(FMLEmbeddedChannel server, IMessage message, Runnable unchanged)
        throws InterruptedException {
        deliver(server, message);
        unchanged.run();
        tick(TickEvent.Phase.START);
        unchanged.run();
        tick(TickEvent.Phase.END);
    }

    private static void deliver(FMLEmbeddedChannel server, IMessage message) throws InterruptedException {
        FMLProxyPacket packet = (FMLProxyPacket) PsiNetwork.channel().getPacketFrom(message);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        try {
            Thread worker = new Thread(() -> {
                try {
                    server.writeInbound(packet);
                } catch (Throwable error) {
                    failure.set(error);
                }
            }, "psi-serverbound-codec");
            worker.start();
            worker.join();
            assertNull(failure.get(), "native worker delivery failed");
            server.checkException();
        } finally {
            packet.payload().release();
        }
    }

    private static void tick(TickEvent.Phase phase) {
        FMLCommonHandler.instance().bus().post(new TickEvent.ServerTickEvent(phase));
    }

    private static final class JumpRecorder extends ItemPsimetalArmor {

        private Thread triggeredOn;

        private JumpRecorder() {
            super(ItemArmor.ArmorMaterial.IRON, 0, 3, "test_boots");
        }

        @Override
        public void onPsiEvent(ItemStack armor, EntityPlayer player, PsiArmorEvent event) {
            if (PsiArmorEvent.JUMP.equals(event.type)) triggeredOn = Thread.currentThread();
        }
    }
}
