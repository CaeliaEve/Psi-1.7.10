package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.world.WorldServer;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.discovery.ASMDataTable;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.FMLEmbeddedChannel;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import cpw.mods.fml.common.network.simpleimpl.SimpleChannelHandlerWrapper;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.handler.codec.DecoderException;
import vazkii.psi.Psi;
import vazkii.psi.common.block.tile.TileProgrammer;
import vazkii.psi.common.legacy.programmer.ProgrammerEditQueue;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;
import vazkii.psi.common.network.PsiNetwork;
import vazkii.psi.common.network.message.MessageSpellModified;

/** Real registered codec/handler/MP connection and native SERVER bus; no launched game. */
public final class LegacyProgrammerNetworkScenarios {

    public static void run(String scenario, File directory) throws Exception {
        Psi psi = new Psi();
        FMLPreInitializationEvent event = new FMLPreInitializationEvent(new ASMDataTable(), directory);
        psi.preInit(event);
        psi.preInit(event);
        FMLEmbeddedChannel server = NetworkRegistry.INSTANCE.getChannel("psi", Side.SERVER);
        // Missing protocol registration must be AssertionFailedError, before touching declaration-only messages.
        assertNotNull(server);
        assertEquals(2, LegacyEnergyNetworkScenarios.handlerCount(server), "register the SERVER edit and socketable-slot handlers");
        assertEquals(
            5,
            LegacyEnergyNetworkScenarios.handlerCount(NetworkRegistry.INSTANCE.getChannel("psi", Side.CLIENT)));
        handlerName(server);
        EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
        WorldServer world = (WorldServer) player.worldObj;
        player.setPosition(0.5, 64.5, 0.5);
        EmbeddedChannel transport = LegacyEnergyNetworkScenarios.transport(player);
        NetHandlerPlayServer connection = player.playerNetServerHandler;
        assertSame(connection, connection.netManager.getNetHandler());
        assertTrue(connection.netManager.isChannelOpen());
        try {
            Block block = GameRegistry.findBlock("psi", "programmer");
            assertNotNull(block);
            assertTrue(world.setBlock(0, 64, 0, block, 5, 3));
            assertInstanceOf(TileProgrammer.class, world.getTileEntity(0, 64, 0));
            TileProgrammer tile = (TileProgrammer) world.getTileEntity(0, 64, 0);
            assertTrue(tile.setSpellFromDrive(player, debug("4")));
            if (scenario.endsWith("application")) application(server, transport, player, world, tile);
            else if (scenario.endsWith("rejection")) rejection(psi, server, player, world, tile);
            else throw new IllegalArgumentException(scenario);
            System.out.println(
                "PROGRAMMER_NETWORK_EVIDENCE " + scenario
                    + " registered Forge codec/handler/native MessageContext/MP connection/SERVER START+END;"
                    + " S35 is direct snapshot/send only; no chunk-watcher broadcast or launched-game claim");
        } finally {
            ProgrammerEditQueue.clear();
            player.playerNetServerHandler = connection;
            connection.playerEntity = player;
            player.worldObj = world;
            player.dimension = 0;
            player.isDead = false;
            world.isRemote = false;
            server.attr(NetworkRegistry.NET_HANDLER)
                .set(null);
            transport.finish();
            net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
            LegacyEnergyServerFixture.cleanup();
        }
    }

    // Catches missing registration/wire fields, off-thread/START writes, mutable queued payload and lost tile sync.
    private static void application(FMLEmbeddedChannel server, EmbeddedChannel transport, EntityPlayerMP player,
        WorldServer world, TileProgrammer tile) throws Exception {
        UUID editId = synchronizedId(tile);
        NBTTagCompound before = saved(tile);
        SpellDocument source = debug("7");
        NBTTagCompound expected = SpellDocumentCodec.write(source);
        MessageSpellModified message = new MessageSpellModified(0, 0, 64, 0, editId, source);
        source.put(5, 4, number("99"));
        assertWire(new MessageSpellModified(12, 23, 65, -45, new UUID(11, 19), debug("7")), expected);
        MessageSpellModified decoded = roundtrip(message);
        assertEquals(0, decoded.dimension());
        assertEquals(0, decoded.x());
        assertEquals(64, decoded.y());
        assertEquals(0, decoded.z());
        assertEquals(editId, decoded.editId());
        assertEquals(expected, SpellDocumentCodec.write(decoded.spell()));
        decoded.spell()
            .put(5, 4, number("99"));
        assertEquals(expected, SpellDocumentCodec.write(decoded.spell()), "packet getter must isolate its document");
        world.getChunkFromChunkCoords(0, 0).isModified = false;
        MessageSpellModified queued = deliver(server, player.playerNetServerHandler, decoded);
        assertEquals(before, saved(tile), "the actual worker handler must only enqueue");
        MessageSpellModified independent = queued.snapshot();
        ByteBuf changed = body(new MessageSpellModified(0, 0, 64, 0, editId, debug("99")));
        try {
            queued.fromBytes(changed);
        } finally {
            changed.release();
        }
        assertEquals(expected, SpellDocumentCodec.write(independent.spell()));
        tick(TickEvent.Phase.START);
        assertEquals(before, saved(tile), "SERVER START must not apply the edit");
        tick(TickEvent.Phase.END);
        assertNotNull(tile.getSpellForDrive(), "SERVER END must apply the registered edit");
        assertEquals(expected, SpellDocumentCodec.write(tile.getSpellForDrive()));
        assertEquals(
            "psi:trick_debug",
            tile.getSpellForDrive()
                .get(4, 4)
                .data()
                .getString("key"));
        assertEquals(
            "7",
            tile.getSpellForDrive()
                .get(5, 4)
                .data()
                .getString("constantValue"));
        assertEquals("mpenergy", tile.getPlayerLock());
        assertEquals(13, world.getBlockMetadata(0, 64, 0), "enabled bit preserves facing 5");
        assertSame(tile, world.getTileEntity(0, 64, 0));
        assertTrue(world.getChunkFromChunkCoords(0, 0).isModified);
        assertEquals(editId, tile.getEditId());
        assertTrue(tile.canCompile(player));
        assertNull(transport.readOutbound(), "handler must not fabricate a transport reply");
        // Deliberate direct snapshot/send: this does not assert chunk-watcher broadcast delivery.
        player.playerNetServerHandler.sendPacket(tile.getDescriptionPacket());
        Object outbound = transport.readOutbound();
        assertInstanceOf(S35PacketUpdateTileEntity.class, outbound);
        PacketBuffer wire = new PacketBuffer(Unpooled.buffer());
        try {
            ((S35PacketUpdateTileEntity) outbound).writePacketData(wire);
            assertEquals(0, wire.readInt());
            assertEquals(64, wire.readShort());
            assertEquals(0, wire.readInt());
            assertEquals(0, wire.readUnsignedByte());
            NBTTagCompound tag = wire.readNBTTagCompoundFromBuffer();
            assertEquals(expected, tag.getCompoundTag("spell"));
            assertEquals("mpenergy", tag.getString("playerLock"));
            assertEquals(editId.getMostSignificantBits(), tag.getLong("editIdMost"));
            assertEquals(editId.getLeastSignificantBits(), tag.getLong("editIdLeast"));
            assertEquals(0, wire.readableBytes());
        } finally {
            wire.release();
        }
        assertNull(transport.readOutbound());
    }

    // Small sequential guards use state at END, plus rejected decoding and stopped-server queue disposal.
    private static void rejection(Psi psi, FMLEmbeddedChannel server, EntityPlayerMP player, WorldServer world,
        TileProgrammer tile) throws Exception {
        NetHandlerPlayServer connection = player.playerNetServerHandler;
        NBTTagCompound original = saved(tile);
        MessageSpellModified message = new MessageSpellModified(0, 0, 64, 0, synchronizedId(tile), debug("7"));
        deliver(server, connection, message);
        NBTTagCompound locked = (NBTTagCompound) original.copy();
        locked.setString("playerLock", "other");
        tile.readFromNBT(locked);
        tick(TickEvent.Phase.END);
        assertEquals(locked, saved(tile), "lock changed after enqueue must still deny the editor");
        tile.readFromNBT(original);
        deliver(server, connection, message);
        player.setPosition(8.51, 64.5, 0.5);
        tick(TickEvent.Phase.END);
        assertEquals(original, saved(tile), "range must be checked at END");
        player.setPosition(0.5, 64.5, 0.5);
        deliver(server, connection, message);
        player.dimension = 1;
        tick(TickEvent.Phase.END);
        assertEquals(original, saved(tile), "dimension must be checked at END");
        player.dimension = 0;
        deliver(server, connection, message);
        player.isDead = true;
        tick(TickEvent.Phase.END);
        assertEquals(original, saved(tile), "death after enqueue must deny the editor");
        player.isDead = false;
        deliver(server, connection, message);
        player.playerNetServerHandler = null;
        tick(TickEvent.Phase.END);
        assertEquals(original, saved(tile), "a superseded handler cannot edit");
        player.playerNetServerHandler = connection;
        deliver(server, connection, message);
        connection.playerEntity = null;
        tick(TickEvent.Phase.END);
        assertEquals(original, saved(tile), "the queued player's identity must still match the connection");
        connection.playerEntity = player;
        deliver(server, connection, message);
        world.removeTileEntity(0, 64, 0);
        TileProgrammer replacement = new TileProgrammer();
        replacement.readFromNBT(original);
        world.setTileEntity(0, 64, 0, replacement);
        assertNotEquals(tile.getEditId(), replacement.getEditId());
        tick(TickEvent.Phase.END);
        assertEquals(original, saved(replacement), "the old editId must not address a replacement tile");
        tile = replacement;
        assertFalse(
            world.getChunkProvider()
                .chunkExists(10000, 10000));
        player.setPosition(160000.5, 64.5, 160000.5);
        deliver(server, connection, new MessageSpellModified(0, 160000, 64, 160000, tile.getEditId(), debug("7")));
        tick(TickEvent.Phase.END);
        assertFalse(
            world.getChunkProvider()
                .chunkExists(10000, 10000),
            "rejection must not generate a chunk");
        assertEquals(original, saved(tile));
        player.setPosition(0.5, 64.5, 0.5);
        deliver(server, connection, new MessageSpellModified(0, 1, 64, 0, tile.getEditId(), debug("7")));
        tick(TickEvent.Phase.END);
        assertEquals(original, saved(tile), "an air target cannot edit a neighboring Programmer");
        deliver(server, connection, new MessageSpellModified(0, 30000000, 64, 0, tile.getEditId(), debug("7")));
        deliver(server, connection, new MessageSpellModified(0, 0, 256, 0, tile.getEditId(), debug("7")));
        tick(TickEvent.Phase.END);
        assertEquals(original, saved(tile));
        malformed(tile.getEditId());
        message = new MessageSpellModified(0, 0, 64, 0, tile.getEditId(), debug("7"));
        deliver(server, connection, message);
        Method stopped = Psi.class.getDeclaredMethod("serverStopped", FMLServerStoppedEvent.class);
        assertNotNull(stopped.getAnnotation(Mod.EventHandler.class));
        stopped.invoke(psi, new FMLServerStoppedEvent());
        tick(TickEvent.Phase.END);
        assertEquals(original, saved(tile), "serverStopped must discard already queued requests");
        deliver(server, connection, message);
        connection.netManager.closeChannel(new net.minecraft.util.ChatComponentText("fixture disconnected"));
        assertFalse(connection.netManager.isChannelOpen());
        tick(TickEvent.Phase.END);
        assertEquals(original, saved(tile), "a closed real transport must deny the queued edit");
        assertEquals(13, world.getBlockMetadata(0, 64, 0));
    }

    private static void malformed(UUID editId) throws Exception {
        MessageSpellModified valid = new MessageSpellModified(0, 0, 64, 0, editId, debug("7"));
        SpellDocument invalid = debug("7");
        NBTTagCompound data = invalid.get(4, 4)
            .data();
        data.getCompoundTag("params")
            .setInteger("psi.spellparam.target", 6);
        invalid.put(4, 4, new PieceDocument(data));
        assertThrows(IllegalArgumentException.class, () -> new MessageSpellModified(0, 0, 64, 0, editId, invalid));
        NBTTagCompound badTag = SpellDocumentCodec.write(debug("7"));
        badTag.getTagList("spellList", 10)
            .getCompoundTagAt(0)
            .getCompoundTag("data")
            .getCompoundTag("params")
            .setInteger("psi.spellparam.target", 6);
        ByteBuf badDirection = Unpooled.buffer()
            .writeInt(0)
            .writeInt(0)
            .writeInt(64)
            .writeInt(0)
            .writeLong(editId.getMostSignificantBits())
            .writeLong(editId.getLeastSignificantBits());
        ByteBuf validBody = body(valid);
        ByteBuf truncated = validBody.copy(0, validBody.readableBytes() - 1);
        try {
            ByteBufUtils.writeTag(badDirection, badTag);
            rejectedWire(badDirection);
            rejectedWire(truncated);
            MessageSpellModified reused = roundtrip(valid);
            assertThrows(IllegalArgumentException.class, () -> reused.fromBytes(badDirection));
            assertThrows(IllegalStateException.class, reused::dimension);
            assertThrows(IllegalStateException.class, reused::x);
            assertThrows(IllegalStateException.class, reused::y);
            assertThrows(IllegalStateException.class, reused::z);
            assertThrows(IllegalStateException.class, reused::editId);
            assertThrows(IllegalStateException.class, reused::spell);
            assertThrows(IllegalStateException.class, reused::snapshot);
            ByteBuf output = Unpooled.buffer();
            try {
                assertThrows(IllegalStateException.class, () -> reused.toBytes(output));
                reused.fromBytes(validBody);
                assertEquals(editId, reused.editId());
                assertThrows(IndexOutOfBoundsException.class, () -> reused.fromBytes(truncated));
                assertThrows(IllegalStateException.class, reused::spell);
                assertThrows(IllegalStateException.class, () -> reused.toBytes(output));
            } finally {
                output.release();
            }
        } finally {
            badDirection.release();
            validBody.release();
            truncated.release();
        }
    }

    private static String handlerName(FMLEmbeddedChannel server) throws Exception {
        for (Map.Entry<String, ChannelHandler> entry : server.pipeline()) {
            if (!(entry.getValue() instanceof SimpleChannelHandlerWrapper)) continue;
            Field field = SimpleChannelHandlerWrapper.class.getDeclaredField("messageHandler");
            field.setAccessible(true);
            assertEquals(
                "vazkii.psi.common.network.PsiNetwork$SpellModifiedHandler",
                field.get(entry.getValue())
                    .getClass()
                    .getName());
            return entry.getKey();
        }
        fail("missing registered native SERVER edit handler");
        return null;
    }

    private static MessageSpellModified deliver(FMLEmbeddedChannel server, NetHandlerPlayServer connection,
        MessageSpellModified message) throws Exception {
        AtomicReference<MessageSpellModified> decoded = new AtomicReference<MessageSpellModified>();
        AtomicReference<Throwable> failure = new AtomicReference<Throwable>();
        server.attr(NetworkRegistry.NET_HANDLER)
            .set(connection);
        server.pipeline()
            .addBefore(handlerName(server), "programmer-decoded", new ChannelInboundHandlerAdapter() {

                @Override
                public void channelRead(ChannelHandlerContext context, Object incoming) throws Exception {
                    if (incoming instanceof MessageSpellModified) decoded.set((MessageSpellModified) incoming);
                    context.fireChannelRead(incoming);
                }
            });
        FMLProxyPacket packet = (FMLProxyPacket) PsiNetwork.channel()
            .getPacketFrom(message);
        try {
            Thread worker = new Thread(() -> {
                try {
                    server.writeInbound(packet);
                } catch (Throwable error) {
                    failure.set(error);
                }
            }, "psi-programmer-codec");
            worker.start();
            worker.join();
            assertNull(failure.get(), "native worker delivery failed");
            server.checkException();
            assertNotNull(decoded.get(), "registered codec must decode before native handler invocation");
            assertNotSame(message, decoded.get());
            assertNull(server.readInbound());
            assertNull(server.readOutbound(), "edit handler returns no reply");
            return decoded.get();
        } finally {
            packet.payload()
                .release();
            server.pipeline()
                .remove("programmer-decoded");
        }
    }

    private static MessageSpellModified roundtrip(MessageSpellModified message) throws Exception {
        EmbeddedChannel codec = LegacyEnergyNetworkScenarios.codecChannel();
        FMLProxyPacket packet = null;
        try {
            assertTrue(codec.writeOutbound(message));
            packet = (FMLProxyPacket) codec.readOutbound();
            assertTrue(codec.writeInbound(packet));
            MessageSpellModified decoded = (MessageSpellModified) codec.readInbound();
            assertNotSame(message, decoded);
            assertNull(codec.readInbound());
            return decoded;
        } finally {
            if (packet != null) packet.payload()
                .release();
            codec.finish();
        }
    }

    private static void rejectedWire(ByteBuf body) throws Exception {
        EmbeddedChannel codec = LegacyEnergyNetworkScenarios.codecChannel();
        ByteBuf wire = Unpooled.buffer()
            .writeByte(3)
            .writeBytes(body, body.readerIndex(), body.readableBytes());
        try {
            assertThrows(DecoderException.class, () -> codec.writeInbound(new FMLProxyPacket(wire, "psi")));
            assertNull(codec.readInbound());
        } finally {
            wire.release();
            codec.finish();
        }
    }

    private static void assertWire(MessageSpellModified message, NBTTagCompound expected) throws Exception {
        FMLProxyPacket packet = (FMLProxyPacket) PsiNetwork.channel()
            .getPacketFrom(message);
        try {
            assertEquals("psi", packet.channel());
            ByteBuf wire = packet.payload();
            assertEquals(3, wire.readUnsignedByte());
            assertEquals(12, wire.readInt());
            assertEquals(23, wire.readInt());
            assertEquals(65, wire.readInt());
            assertEquals(-45, wire.readInt());
            assertEquals(11L, wire.readLong());
            assertEquals(19L, wire.readLong());
            assertEquals(expected, ByteBufUtils.readTag(wire));
            assertEquals(0, wire.readableBytes());
        } finally {
            packet.payload()
                .release();
        }
        MessageSpellModified decoded = roundtrip(message);
        assertEquals(12, decoded.dimension());
        assertEquals(23, decoded.x());
        assertEquals(65, decoded.y());
        assertEquals(-45, decoded.z());
        assertEquals(new UUID(11, 19), decoded.editId());
        assertEquals(expected, SpellDocumentCodec.write(decoded.spell()));
    }

    private static ByteBuf body(MessageSpellModified message) {
        ByteBuf buffer = Unpooled.buffer();
        message.toBytes(buffer);
        return buffer;
    }

    private static void tick(TickEvent.Phase phase) {
        FMLCommonHandler.instance()
            .bus()
            .post(new TickEvent.ServerTickEvent(phase));
    }

    private static UUID synchronizedId(TileProgrammer tile) {
        NBTTagCompound tag = ((S35PacketUpdateTileEntity) tile.getDescriptionPacket()).func_148857_g();
        UUID id = new UUID(tag.getLong("editIdMost"), tag.getLong("editIdLeast"));
        assertEquals(tile.getEditId(), id);
        return id;
    }

    private static NBTTagCompound saved(TileProgrammer tile) {
        NBTTagCompound tag = new NBTTagCompound();
        tile.writeToNBT(tag);
        return tag;
    }

    private static SpellDocument debug(String value) {
        SpellDocument spell = new SpellDocument("programmer-network", new UUID(3, 7));
        NBTTagCompound trick = new NBTTagCompound();
        trick.setString("key", "psi:trick_debug");
        trick.setString("addon:piece", "preserved");
        NBTTagCompound params = new NBTTagCompound();
        params.setInteger("psi.spellparam.target", 4);
        trick.setTag("params", params);
        spell.put(4, 4, new PieceDocument(trick));
        spell.put(5, 4, number(value));
        NBTTagCompound extended = SpellDocumentCodec.write(spell);
        NBTTagCompound extension = new NBTTagCompound();
        extension.setInteger("value", 17);
        extended.setTag("addon:extension", extension);
        return SpellDocumentCodec.read(extended);
    }

    private static PieceDocument number(String value) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("key", "psi:constant_number");
        tag.setString("constantValue", value);
        return new PieceDocument(tag);
    }
}
