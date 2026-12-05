package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.lang.reflect.Field;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.INetHandler;
import net.minecraft.util.IChatComponent;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.discovery.ASMDataTable;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.FMLEmbeddedChannel;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import cpw.mods.fml.common.network.simpleimpl.SimpleChannelHandlerWrapper;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import vazkii.psi.Psi;
import vazkii.psi.client.ClientBlinkInbox;
import vazkii.psi.client.ClientEnergyInbox;
import vazkii.psi.client.ClientMotionInbox;
import vazkii.psi.common.network.PsiNetwork;
import vazkii.psi.common.network.message.EnergyMessage;
import vazkii.psi.common.network.message.MessageAdditiveMotion;
import vazkii.psi.common.network.message.MessageBlink;
import vazkii.psi.common.network.message.MessageDataSync;
import vazkii.psi.common.network.message.MessageDeductPsi;
import vazkii.psi.common.network.message.MessagePsiOverflow;
import vazkii.psi.common.player.NetworkPlayerPsiSync;
import vazkii.psi.common.player.PsiEnergyRuntime;
import vazkii.psi.common.player.PsiPlayerEnergyView;
import vazkii.psi.common.player.PsiPlayerProperties;
import vazkii.psi.fixture.runtime.EnergyServerFixture;
import vazkii.psi.fixture.runtime.PlayerFixture;

/** Exercises production packets/queues through the wrapper's registered native codec. */
public final class LegacyEnergyNetworkScenarios {

    public static void run(String scenario, File directory) throws Exception {
        // Native Forge exception logging needs the same relaunch-side context as the MP fixture.
        Field logSide = cpw.mods.fml.relauncher.FMLRelaunchLog.class.getDeclaredField("side");
        logSide.setAccessible(true);
        logSide.set(null, Side.SERVER);
        try {
            if (scenario.endsWith("lifecycle")) {
                lifecycle(directory);
                return;
            }
            if (scenario.endsWith("gameplay")) {
                gameplay(directory);
                return;
            }
            PsiNetwork.initialize();
            if (scenario.endsWith("outbound")) {
                outbound(directory);
                return;
            }
            if (scenario.endsWith("codec")) codec();
            else {
                EntityPlayer player = PlayerFixture.player(PlayerFixture.world(directory), "clientenergy");
                PsiPlayerProperties properties = PsiPlayerProperties.attach(player);
                if (scenario.endsWith("application")) application(properties);
                else if (scenario.endsWith("handlers")) {
                    EntityPlayer nativePlayer = EnergyServerFixture.player(directory);
                    ((net.minecraft.world.WorldServer) nativePlayer.worldObj).onEntityAdded(nativePlayer);
                    nativePlayer.worldObj.isRemote = true;
                    handlers(nativePlayer, PsiPlayerProperties.attach(nativePlayer));
                } else inbox(player, properties);
            }
            System.out.println(
                "ENERGY_NETWORK_EVIDENCE " + scenario
                    + " native registered codec/production messages/inbox; no game acceptance");
        } finally {
            net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
            EnergyServerFixture.cleanup();
        }
    }

    static NBTTagCompound full() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("availablePsi", 321);
        tag.setInteger("regenCd", 7);
        tag.setBoolean("overflowed", true);
        NBTTagCompound custom = new NBTTagCompound();
        custom.setInteger("addon", 8);
        tag.setTag("customData", custom);
        tag.setDouble("eidosAnchorX", 12.5);
        tag.setString("extension", "unknown");
        return tag;
    }

    static EmbeddedChannel codecChannel() throws Exception {
        Field field = SimpleNetworkWrapper.class.getDeclaredField("packetCodec");
        field.setAccessible(true);
        EmbeddedChannel channel = new EmbeddedChannel(
            (io.netty.channel.ChannelHandler) field.get(PsiNetwork.channel()));
        channel.attr(NetworkRegistry.FML_CHANNEL)
            .set("psi");
        return channel;
    }

    static EnergyMessage roundtrip(EnergyMessage message) throws Exception {
        EmbeddedChannel channel = codecChannel();
        FMLProxyPacket packet = null;
        try {
            assertTrue(channel.writeOutbound(message));
            packet = (FMLProxyPacket) channel.readOutbound();
            assertEquals("psi", packet.channel());
            assertTrue(channel.writeInbound(packet));
            EnergyMessage decoded = (EnergyMessage) channel.readInbound();
            assertNotSame(message, decoded);
            assertNull(channel.readInbound());
            return decoded;
        } finally {
            if (packet != null) packet.payload()
                .release();
            channel.finish();
        }
    }

    static void codec() throws Exception {
        // Catches wire omission, wrong discriminator/field order and sharing the source NBT.
        NBTTagCompound source = full();
        MessageDataSync full = new MessageDataSync(source);
        source.setInteger("availablePsi", 1);
        source.getCompoundTag("customData")
            .setInteger("addon", 9);
        source.setString("extension", "changed");
        FMLProxyPacket packet = (FMLProxyPacket) PsiNetwork.channel()
            .getPacketFrom(full);
        try {
            ByteBuf wire = packet.payload();
            assertEquals("psi", packet.channel());
            assertEquals(0, wire.readUnsignedByte());
            assertTrue(wire.readableBytes() > 2, "full packet must contain an independent NBT snapshot");
            NBTTagCompound tag = ByteBufUtils.readTag(wire);
            assertFull(tag);
            assertEquals(0, wire.readableBytes());
        } finally {
            packet.payload()
                .release();
        }
        assertTrue(roundtrip(full) instanceof MessageDataSync);
        for (boolean flag : new boolean[] { true, false }) {
            packet = (FMLProxyPacket) PsiNetwork.channel()
                .getPacketFrom(new MessageDeductPsi(321, -9, 4, flag));
            try {
                ByteBuf wire = packet.payload();
                assertEquals(1, wire.readUnsignedByte());
                assertEquals(321, wire.readInt());
                assertEquals(-9, wire.readInt());
                assertEquals(4, wire.readInt());
                assertEquals(flag, wire.readBoolean());
                assertEquals(0, wire.readableBytes());
            } finally {
                packet.payload()
                    .release();
            }
            PsiPlayerProperties data = new PsiPlayerProperties();
            roundtrip(new MessageDeductPsi(321, -9, 4, flag)).apply(data);
            assertEquals(
                -9,
                data.state()
                    .availablePsi());
            assertEquals(
                4,
                data.state()
                    .regenCooldown());
            assertEquals(
                flag,
                data.energyView()
                    .deductions()
                    .get(0).shatter);
            packet = (FMLProxyPacket) PsiNetwork.channel()
                .getPacketFrom(new MessagePsiOverflow(flag));
            try {
                ByteBuf wire = packet.payload();
                assertEquals(2, wire.readUnsignedByte());
                assertEquals(flag, wire.readBoolean());
                assertEquals(0, wire.readableBytes());
            } finally {
                packet.payload()
                    .release();
            }
            data.state()
                .overflowed(!flag);
            roundtrip(new MessagePsiOverflow(flag)).apply(data);
            assertEquals(
                flag,
                data.state()
                    .overflowed());
        }
        // Catches a truncated payload being accepted as a usable default-valued message.
        for (int discriminator : new int[] { 0, 1, 2, 5 }) {
            EmbeddedChannel channel = codecChannel();
            ByteBuf wire = Unpooled.buffer()
                .writeByte(discriminator);
            try {
                assertThrows(
                    io.netty.handler.codec.DecoderException.class,
                    () -> channel.writeInbound(new FMLProxyPacket(wire, "psi")));
                assertNull(channel.readInbound());
            } finally {
                wire.release();
                channel.finish();
            }
        }
        FMLEmbeddedChannel client = NetworkRegistry.INSTANCE.getChannel("psi", Side.CLIENT);
        FMLEmbeddedChannel server = NetworkRegistry.INSTANCE.getChannel("psi", Side.SERVER);
        assertEquals(11, handlerCount(client));
        assertEquals(5, handlerCount(server));
    }

    static int handlerCount(FMLEmbeddedChannel channel) {
        int count = 0;
        for (java.util.Map.Entry<String, io.netty.channel.ChannelHandler> handler : channel.pipeline())
            if (handler.getValue() instanceof SimpleChannelHandlerWrapper) count++;
        return count;
    }

    static void assertFull(NBTTagCompound tag) {
        assertEquals(321, tag.getInteger("availablePsi"));
        assertEquals(7, tag.getInteger("regenCd"));
        assertTrue(tag.getBoolean("overflowed"));
        assertEquals(
            8,
            tag.getCompoundTag("customData")
                .getInteger("addon"));
        assertEquals(12.5, tag.getDouble("eidosAnchorX"));
        assertEquals("unknown", tag.getString("extension"));
    }

    static void application(PsiPlayerProperties properties) throws Exception {
        // Catches skipping previous-energy capture, deductTick, or source animation clamp/expiration ordering.
        properties.state()
            .availablePsi(77);
        EnergyMessage full = roundtrip(new MessageDataSync(full()));
        full.apply(properties);
        assertEquals(
            321,
            properties.state()
                .availablePsi());
        assertEquals(
            77,
            properties.energyView()
                .lastAvailablePsi());
        assertFull(
            properties.state()
                .write());
        properties.getCustomData()
            .setInteger("addon", 44);
        PsiPlayerProperties independent = new PsiPlayerProperties();
        full.apply(independent);
        assertFull(
            independent.state()
                .write());
        properties.state()
            .availablePsi(77);
        roundtrip(new MessageDeductPsi(100, 30, 4, true)).apply(properties);
        assertEquals(
            77,
            properties.energyView()
                .lastAvailablePsi());
        assertEquals(
            30,
            properties.state()
                .availablePsi());
        assertEquals(
            4,
            properties.state()
                .regenCooldown());
        assertTrue(
            properties.energyView()
                .deductTick());
        PsiPlayerEnergyView.Deduction d = properties.energyView()
            .deductions()
            .get(0);
        assertEquals(100, d.current);
        assertEquals(70, d.deduct);
        assertEquals(20, d.cd);
        assertTrue(d.shatter);
        roundtrip(new MessagePsiOverflow(false)).apply(properties);
        assertFalse(
            properties.state()
                .overflowed());
        assertEquals(
            30,
            properties.state()
                .availablePsi());
        assertEquals(
            4,
            properties.state()
                .regenCooldown());
        LegacyEnergyRuntimeScenarios.RecordingSync sync = new LegacyEnergyRuntimeScenarios.RecordingSync(null);
        PsiEnergyRuntime.tick(properties, sync);
        assertFalse(
            properties.energyView()
                .deductTick());
        assertEquals(
            77,
            properties.energyView()
                .lastAvailablePsi());
        int after = properties.state()
            .availablePsi();
        PsiEnergyRuntime.tick(properties, sync);
        assertEquals(
            after,
            properties.energyView()
                .lastAvailablePsi());
        for (int tick = 2; tick < 20; tick++) PsiEnergyRuntime.tick(properties, sync);
        assertEquals(20, d.elapsed);
        assertTrue(d.invalid);
        assertEquals(
            1,
            properties.energyView()
                .deductions()
                .size());
        PsiEnergyRuntime.tick(properties, sync);
        assertTrue(
            properties.energyView()
                .deductions()
                .isEmpty());
        int[][] values = { { 100, 110, 0 }, { 100, -30, 100 }, { 0, -5, 0 }, { -5, -10, 0 },
            { Integer.MAX_VALUE, -1, 0 }, { Integer.MIN_VALUE, 1, 0 } };
        for (int[] value : values) {
            PsiPlayerProperties data = new PsiPlayerProperties();
            roundtrip(new MessageDeductPsi(value[0], value[1], 0, false)).apply(data);
            assertEquals(
                value[2] == 0 ? 0 : 1,
                data.energyView()
                    .deductions()
                    .size());
            if (value[2] > 0) assertEquals(
                value[2],
                data.energyView()
                    .deductions()
                    .get(0).deduct);
        }
        assertFalse(
            properties.state()
                .write()
                .hasKey("deductTick"));
        assertFalse(
            properties.state()
                .write()
                .hasKey("lastAvailablePsi"));
    }

    static final class Connection implements INetHandler {

        public void onDisconnect(IChatComponent reason) {}

        public void onNetworkTick() {}

        public void onConnectionStateTransition(net.minecraft.network.EnumConnectionState oldState,
            net.minecraft.network.EnumConnectionState newState) {}
    }

    static void inbox(EntityPlayer player, PsiPlayerProperties properties) throws Exception {
        // Catches network-thread mutation, non-FIFO application, stale connection writes and lost initial login data.
        ClientEnergyInbox inbox = new ClientEnergyInbox();
        Connection old = new Connection(), fresh = new Connection();
        inbox.connected(old);
        properties.state()
            .availablePsi(77);
        final EnergyMessage full = roundtrip(new MessageDataSync(full()));
        Thread worker = new Thread(() -> inbox.enqueue(old, full), "psi-network-fixture");
        worker.start();
        worker.join();
        assertEquals(
            77,
            properties.state()
                .availablePsi());
        inbox.drain(old, player);
        assertEquals(
            321,
            properties.state()
                .availablePsi());
        inbox.enqueue(old, roundtrip(new MessageDataSync(full())));
        inbox.enqueue(old, roundtrip(new MessagePsiOverflow(false)));
        inbox.enqueue(old, roundtrip(new MessageDeductPsi(100, 30, 4, true)));
        inbox.drain(old, player);
        assertEquals(
            30,
            properties.state()
                .availablePsi());
        assertFalse(
            properties.state()
                .overflowed());
        assertEquals(
            321,
            properties.energyView()
                .lastAvailablePsi());
        inbox.enqueue(old, roundtrip(new MessageDataSync(full())));
        inbox.disconnected(old);
        inbox.connected(fresh);
        inbox.enqueue(old, full);
        inbox.drain(fresh, player);
        assertEquals(
            30,
            properties.state()
                .availablePsi());
        inbox.enqueue(null, full);
        inbox.drain(null, player);
        assertEquals(
            30,
            properties.state()
                .availablePsi());
        inbox.enqueue(fresh, full);
        inbox.drain(null, null);
        inbox.drain(fresh, null);
        assertEquals(
            30,
            properties.state()
                .availablePsi());
        inbox.drain(fresh, player);
        assertEquals(
            321,
            properties.state()
                .availablePsi());
        inbox.enqueue(fresh, roundtrip(new MessageDeductPsi(321, 20, 4, false)));
        inbox.drain(old, player);
        assertEquals(
            321,
            properties.state()
                .availablePsi(),
            "old game handler must not apply new connection data");
        inbox.drain(fresh, player);
        assertEquals(
            20,
            properties.state()
                .availablePsi());
        inbox.connected(fresh);
        inbox.enqueue(fresh, full);
        inbox.disconnected(old);
        inbox.drain(fresh, player);
        assertEquals(
            321,
            properties.state()
                .availablePsi());
        // Reusing native decoder objects after enqueue must not mutate an already accepted snapshot.
        inbox.enqueue(fresh, full);
        ByteBuf changed = Unpooled.buffer();
        try {
            NBTTagCompound tag = full();
            tag.setInteger("availablePsi", 999);
            tag.getCompoundTag("customData")
                .setInteger("addon", 99);
            ByteBufUtils.writeTag(changed, tag);
            full.fromBytes(changed);
        } finally {
            changed.release();
        }
        inbox.drain(fresh, player);
        assertFull(
            properties.state()
                .write());
        EnergyMessage deduction = roundtrip(new MessageDeductPsi(100, 30, 4, true));
        inbox.enqueue(fresh, deduction);
        changed = Unpooled.buffer()
            .writeInt(10)
            .writeInt(9)
            .writeInt(1)
            .writeBoolean(false);
        try {
            deduction.fromBytes(changed);
        } finally {
            changed.release();
        }
        inbox.drain(fresh, player);
        assertEquals(
            30,
            properties.state()
                .availablePsi());
        assertEquals(
            4,
            properties.state()
                .regenCooldown());
        EnergyMessage overflow = roundtrip(new MessagePsiOverflow(false));
        inbox.enqueue(fresh, overflow);
        changed = Unpooled.buffer()
            .writeBoolean(true);
        try {
            overflow.fromBytes(changed);
        } finally {
            changed.release();
        }
        inbox.drain(fresh, player);
        assertFalse(
            properties.state()
                .overflowed());
    }

    static void gameplay(File directory) throws Exception {
        Psi psi = new Psi();
        FMLPreInitializationEvent event = new FMLPreInitializationEvent(new ASMDataTable(), directory);
        psi.preInit(event);
        psi.preInit(event);
        EntityPlayer player = PlayerFixture.player(PlayerFixture.world(directory), "tickenergy");
        PsiPlayerProperties properties = PsiPlayerProperties.get(player);
        FMLCommonHandler.instance()
            .bus()
            .post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, player));
        assertEquals(
            0,
            properties.state()
                .availablePsi());
        FMLCommonHandler.instance()
            .bus()
            .post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        assertEquals(
            25,
            properties.state()
                .availablePsi(),
            "END must regenerate once after repeated preInit");
        assertNotNull(PsiNetwork.channel());
    }

    static void handlers(EntityPlayer player, PsiPlayerProperties properties) throws Exception {
        // Catches an installed message handler dropping a decoded update, replying, or applying it off-thread.
        vazkii.psi.client.ClientProxy proxy = new vazkii.psi.client.ClientProxy();
        Psi.proxy = proxy;
        Field field = proxy.getClass()
            .getDeclaredField("inbox");
        field.setAccessible(true);
        ClientEnergyInbox inbox = (ClientEnergyInbox) field.get(proxy);
        net.minecraft.network.NetworkManager manager = new net.minecraft.network.NetworkManager(true);
        net.minecraft.client.network.NetHandlerPlayClient connection = new net.minecraft.client.network.NetHandlerPlayClient(
            null,
            null,
            manager);
        manager.setNetHandler(connection);
        // Register native event subscribers without bootstrapping the unrelated GTNHLib rendering/model loader.
        FMLCommonHandler.instance()
            .bus()
            .register(proxy);
        FMLCommonHandler.instance()
            .bus()
            .post(new FMLNetworkEvent.ClientConnectedToServerEvent(manager, "MODDED"));
        properties.state()
            .availablePsi(77);
        FMLEmbeddedChannel client = NetworkRegistry.INSTANCE.getChannel("psi", Side.CLIENT);
        client.attr(NetworkRegistry.NET_HANDLER)
            .set(connection);
        FMLProxyPacket packet = (FMLProxyPacket) PsiNetwork.channel()
            .getPacketFrom(new MessageDataSync(full()));
        try {
            final FMLProxyPacket incoming = packet;
            Thread worker = new Thread(() -> client.writeInbound(incoming), "psi-codec-thread");
            worker.start();
            worker.join();
            client.checkException();
            assertEquals(
                77,
                properties.state()
                    .availablePsi());
            inbox.drain(connection, player);
            assertEquals(
                321,
                properties.state()
                    .availablePsi());
            assertNull(client.readOutbound());
            assertNull(client.readInbound());
        } finally {
            packet.payload()
                .release();
        }
        for (EnergyMessage message : new EnergyMessage[] { new MessagePsiOverflow(false),
            new MessageDeductPsi(100, 30, 4, true) }) {
            packet = (FMLProxyPacket) PsiNetwork.channel()
                .getPacketFrom(message);
            try {
                client.writeInbound(packet);
            } finally {
                packet.payload()
                    .release();
            }
        }
        assertEquals(
            321,
            properties.state()
                .availablePsi());
        inbox.drain(connection, player);
        assertEquals(
            30,
            properties.state()
                .availablePsi());
        assertEquals(
            321,
            properties.energyView()
                .lastAvailablePsi());
        assertFalse(
            properties.state()
                .overflowed());
        packet = (FMLProxyPacket) PsiNetwork.channel()
            .getPacketFrom(new MessageDataSync(full()));
        try {
            client.writeInbound(packet);
        } finally {
            packet.payload()
                .release();
        }
        java.lang.reflect.Field motionField = proxy.getClass()
            .getDeclaredField("motionInbox");
        motionField.setAccessible(true);
        ClientMotionInbox motion = (ClientMotionInbox) motionField.get(proxy);
        player.motionX = player.motionY = player.motionZ = 0;
        player.isAirBorne = false;
        player.ticksExisted = 200;
        motion.record(200, 0.1, 0, 0);
        motion.record(200, 0.2, 0, 0);
        player.motionX = 0.3;
        packet = (FMLProxyPacket) PsiNetwork.channel()
            .getPacketFrom(new MessageAdditiveMotion(player.getEntityId(), 0.3, 0.125, 9.75, true));
        try {
            final FMLProxyPacket incoming = packet;
            Thread worker = new Thread(() -> client.writeInbound(incoming), "psi-motion-codec-thread");
            worker.start();
            worker.join();
            client.checkException();
            assertEquals(0.3, player.motionX);
            assertEquals(0D, player.motionY);
            motion.drain(connection, player);
            assertEquals(0.3, player.motionX, 1e-12);
            assertEquals(0.125, player.motionY);
            assertEquals(9.75, player.motionZ);
            assertFalse(player.isAirBorne, "packet application must not call addVelocity");
        } finally {
            packet.payload()
                .release();
        }
        // Reused decoder objects cannot mutate queued payloads; ordinary packets do not consume predictions.
        MessageAdditiveMotion decoder = new MessageAdditiveMotion(player.getEntityId(), 1, 0, 0, false);
        motion.record(200, 2, 0, 0);
        motion.enqueue(connection, decoder);
        ByteBuf replacement = Unpooled.buffer();
        try {
            new MessageAdditiveMotion(-1, 99, 0, 0, true).toBytes(replacement);
            decoder.fromBytes(replacement);
        } finally {
            replacement.release();
        }
        motion.enqueue(connection, decoder); // Missing entity does not consume the ledger.
        motion.enqueue(connection, new MessageAdditiveMotion(player.getEntityId(), 2, 0, 0, true));
        motion.drain(connection, null);
        assertEquals(0.3, player.motionX, 1e-12);
        motion.drain(connection, player);
        assertEquals(1.3, player.motionX, 1e-12);
        motion.record(99, 9, 0, 0); // Age 101: discarded at reconciliation only.
        motion.record(100, 4, 0, 0); // Exact age 100: retained.
        motion.enqueue(connection, new MessageAdditiveMotion(player.getEntityId(), 5, 0, 0, true));
        motion.drain(connection, player);
        assertEquals(2.3, player.motionX, 1e-12);
        Field blinkField = proxy.getClass()
            .getDeclaredField("blinkInbox");
        blinkField.setAccessible(true);
        ClientBlinkInbox blink = (ClientBlinkInbox) blinkField.get(proxy);
        player.setPosition(0, 64, 0);
        blink.record(200, 0.5, 0, 0);
        blink.record(200, 1.5, 0, 0);
        motion.record(200, 7, 0, 0);
        player.setPosition(2, 64, 0);
        player.motionX += 7;
        packet = (FMLProxyPacket) PsiNetwork.channel()
            .getPacketFrom(new MessageBlink(3, 0.125, -2, true));
        try {
            final FMLProxyPacket incoming = packet;
            Thread worker = new Thread(() -> client.writeInbound(incoming), "psi-blink-codec-thread");
            worker.start();
            worker.join();
            client.checkException();
            assertEquals(2D, player.posX, "network thread only enqueues");
            blink.drain(connection, null);
            assertEquals(2D, player.posX);
            blink.drain(connection, player);
            assertEquals(3D, player.posX);
            assertEquals(64.125, player.posY);
            assertEquals(-2D, player.posZ);
            assertEquals(9.3, player.motionX, 1e-12);
            assertFalse(player.isAirBorne);
        } finally {
            packet.payload()
                .release();
        }
        motion.enqueue(connection, new MessageAdditiveMotion(player.getEntityId(), 8, 0, 0, true));
        motion.drain(connection, player);
        assertEquals(10.3, player.motionX, 1e-12, "Blink cannot consume motion's prediction");
        player.motionX = 2.3;
        blink.record(99, 90, 0, 0);
        blink.record(100, 4, 0, 0);
        MessageBlink blinkDecoder = new MessageBlink(1, 0, 0, false);
        blink.enqueue(connection, blinkDecoder);
        replacement = Unpooled.buffer();
        try {
            new MessageBlink(5, 0, 0, true).toBytes(replacement);
            blinkDecoder.fromBytes(replacement);
        } finally {
            replacement.release();
        }
        blink.enqueue(connection, blinkDecoder);
        blink.drain(connection, player);
        assertEquals(5D, player.posX, "snapshot + nonpredicted does not consume + exact age100 retained");
        blink.enqueue(connection, new MessageBlink(9, 0, 0, false));
        motion.enqueue(connection, new MessageAdditiveMotion(player.getEntityId(), 7, 0, 0, false));
        FMLCommonHandler.instance()
            .bus()
            .post(new FMLNetworkEvent.ClientDisconnectionFromServerEvent(manager));
        inbox.drain(connection, player);
        assertEquals(
            30,
            properties.state()
                .availablePsi());
        motion.drain(connection, player);
        assertEquals(2.3, player.motionX, 1e-12, "disconnect discards queued packets");
        blink.drain(connection, player);
        assertEquals(5D, player.posX, "disconnect discards queued Blink");
        INetHandler fresh = new net.minecraft.client.network.NetHandlerPlayClient(
            null,
            null,
            new net.minecraft.network.NetworkManager(true));
        motion.connected(fresh);
        motion.enqueue(connection, new MessageAdditiveMotion(player.getEntityId(), 99, 0, 0, false));
        motion.enqueue(fresh, new MessageAdditiveMotion(player.getEntityId(), 1, 0, 0, true));
        motion.disconnected(connection);
        motion.drain(connection, player);
        assertEquals(2.3, player.motionX, 1e-12);
        motion.drain(fresh, player);
        assertEquals(3.3, player.motionX, 1e-12, "no prediction applies the full authoritative delta");
        blink.connected(fresh);
        blink.enqueue(connection, new MessageBlink(99, 0, 0, false));
        blink.enqueue(fresh, new MessageBlink(1, 0, 0, true));
        blink.disconnected(connection);
        blink.drain(connection, player);
        assertEquals(5D, player.posX);
        blink.drain(fresh, player);
        assertEquals(6D, player.posX, "fresh connection applies full delta without prediction");
        FMLCommonHandler.instance()
            .bus()
            .unregister(proxy);
    }

    public static EmbeddedChannel transport(net.minecraft.entity.player.EntityPlayerMP player) throws Exception {
        net.minecraft.network.NetworkManager manager = new net.minecraft.network.NetworkManager(false);
        EmbeddedChannel channel = new EmbeddedChannel(manager);
        manager.setConnectionState(net.minecraft.network.EnumConnectionState.PLAY);
        new net.minecraft.network.NetHandlerPlayServer(player.mcServer, manager, player);
        cpw.mods.fml.common.network.handshake.NetworkDispatcher
            .allocAndSet(manager, player.mcServer.getConfigurationManager());
        return channel;
    }

    static void outbound(File directory) throws Exception {
        // Catches send-to-owner being omitted or using the wrong packet/side, through native MP/dispatcher/codec.
        net.minecraft.entity.player.EntityPlayerMP player = EnergyServerFixture.player(directory);
        PsiPlayerProperties properties = PsiPlayerProperties.attach(player);
        properties.state()
            .read(full());
        EmbeddedChannel channel = transport(player);
        net.minecraft.entity.player.EntityPlayerMP neighbor = new net.minecraft.entity.player.EntityPlayerMP(
            player.mcServer,
            (net.minecraft.world.WorldServer) player.worldObj,
            new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "neighbor"),
            new net.minecraft.server.management.ItemInWorldManager(player.worldObj));
        EmbeddedChannel neighborChannel = transport(neighbor);
        try {
            NetworkPlayerPsiSync.INSTANCE.sendFull(player);
            FMLProxyPacket packet = (FMLProxyPacket) channel.readOutbound();
            assertNotNull(packet, "full must reach the owning native network channel");
            try {
                assertEquals(
                    0,
                    packet.payload()
                        .readUnsignedByte());
                assertFull(ByteBufUtils.readTag(packet.payload()));
            } finally {
                packet.payload()
                    .release();
            }
            NetworkPlayerPsiSync.INSTANCE.sendDeduction(player, 321, -9, 4, true);
            packet = (FMLProxyPacket) channel.readOutbound();
            assertNotNull(packet);
            try {
                ByteBuf wire = packet.payload();
                assertEquals(1, wire.readUnsignedByte());
                assertEquals(321, wire.readInt());
                assertEquals(-9, wire.readInt());
                assertEquals(4, wire.readInt());
                assertTrue(wire.readBoolean());
                assertEquals(0, wire.readableBytes());
            } finally {
                packet.payload()
                    .release();
            }
            NetworkPlayerPsiSync.INSTANCE.sendOverflow(player, false);
            packet = (FMLProxyPacket) channel.readOutbound();
            assertNotNull(packet);
            try {
                assertEquals(
                    2,
                    packet.payload()
                        .readUnsignedByte());
                assertFalse(
                    packet.payload()
                        .readBoolean());
            } finally {
                packet.payload()
                    .release();
            }
            player.worldObj.isRemote = true;
            NetworkPlayerPsiSync.INSTANCE.sendFull(player);
            NetworkPlayerPsiSync.INSTANCE.sendDeduction(player, 321, 30, 4, false);
            NetworkPlayerPsiSync.INSTANCE.sendOverflow(player, true);
            assertNull(channel.readOutbound());
            player.worldObj.isRemote = false;
            PsiEnergyRuntime.deduct(properties, 400, 7, true, false, false, NetworkPlayerPsiSync.INSTANCE);
            packet = (FMLProxyPacket) channel.readOutbound();
            assertNotNull(packet);
            try {
                assertEquals(
                    2,
                    packet.payload()
                        .readUnsignedByte());
                assertTrue(
                    packet.payload()
                        .readBoolean());
            } finally {
                packet.payload()
                    .release();
            }
            packet = (FMLProxyPacket) channel.readOutbound();
            assertNotNull(packet);
            try {
                ByteBuf wire = packet.payload();
                assertEquals(1, wire.readUnsignedByte());
                assertEquals(321, wire.readInt());
                assertEquals(0, wire.readInt());
                assertEquals(7, wire.readInt());
                assertFalse(wire.readBoolean());
            } finally {
                packet.payload()
                    .release();
            }
            assertNull(channel.readOutbound());
            assertNull(neighborChannel.readOutbound(), "energy only synchronizes to its owning player");
        } finally {
            player.worldObj.isRemote = false;
            channel.finish();
            neighborChannel.finish();
        }
    }

    static void lifecycle(File directory) throws Exception {
        // Catches missing login/respawn/dimension synchronization or duplicated FML registration.
        Psi psi = new Psi();
        FMLPreInitializationEvent preInit = new FMLPreInitializationEvent(new ASMDataTable(), directory);
        psi.preInit(preInit);
        SimpleNetworkWrapper initial = PsiNetwork.channel();
        psi.preInit(preInit);
        assertSame(initial, PsiNetwork.channel());
        net.minecraft.entity.player.EntityPlayerMP player = EnergyServerFixture.player(directory);
        PsiPlayerProperties properties = PsiPlayerProperties.get(player);
        properties.state()
            .read(full());
        EmbeddedChannel channel = transport(player);
        cpw.mods.fml.common.eventhandler.Event[] events = {
            new cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent(player),
            new cpw.mods.fml.common.gameevent.PlayerEvent.PlayerRespawnEvent(player),
            new cpw.mods.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent(player, 0, 1) };
        try {
            for (cpw.mods.fml.common.eventhandler.Event event : events) {
                FMLCommonHandler.instance()
                    .bus()
                    .post(event);
                FMLProxyPacket packet = (FMLProxyPacket) channel.readOutbound();
                assertNotNull(packet, "lifecycle must send full state");
                try {
                    assertEquals(
                        0,
                        packet.payload()
                            .readUnsignedByte());
                    assertFull(ByteBufUtils.readTag(packet.payload()));
                } finally {
                    packet.payload()
                        .release();
                }
                assertNull(channel.readOutbound(), "registering twice must not duplicate full synchronization");
            }
            properties.state()
                .availablePsi(0);
            properties.state()
                .regenCooldown(0);
            FMLCommonHandler.instance()
                .bus()
                .post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, player));
            assertEquals(
                0,
                properties.state()
                    .availablePsi());
            assertNull(channel.readOutbound());
            FMLCommonHandler.instance()
                .bus()
                .post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
            assertEquals(
                25,
                properties.state()
                    .availablePsi());
            FMLProxyPacket packet = (FMLProxyPacket) channel.readOutbound();
            assertNotNull(packet);
            try {
                ByteBuf wire = packet.payload();
                assertEquals(1, wire.readUnsignedByte());
                assertEquals(0, wire.readInt());
                assertEquals(25, wire.readInt());
                assertEquals(0, wire.readInt());
                assertFalse(wire.readBoolean());
            } finally {
                packet.payload()
                    .release();
            }
            assertNull(channel.readOutbound());
        } finally {
            channel.finish();
        }
    }
}
