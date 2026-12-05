package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.world.World;
import net.minecraft.world.chunk.storage.RegionFileCache;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.discovery.ASMDataTable;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLEmbeddedChannel;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import cpw.mods.fml.relauncher.Side;
import io.netty.channel.embedded.EmbeddedChannel;
import vazkii.psi.Psi;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.client.ClientAuxiliaryInbox;
import vazkii.psi.client.programmer.ProgrammerClientSession;
import vazkii.psi.common.CommonProxy;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.ItemSpellDrive;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.item.base.ModSpellItems;
import vazkii.psi.common.player.PlayerPsiState;
import vazkii.psi.common.player.PsiPlayerProperties;
import vazkii.psi.common.spell.PieceDocument;
import vazkii.psi.common.spell.SpellDocument;
import vazkii.psi.common.spell.SpellDocumentCodec;
import vazkii.psi.common.network.PsiNetwork;
import vazkii.psi.common.network.ServerPacketQueue;
import vazkii.psi.common.network.message.MessageDeductPsi;
import vazkii.psi.common.network.message.MessageFlashRingSync;
import vazkii.psi.common.network.message.MessageSpamlessChat;
import vazkii.psi.common.spell.CompiledSpell;
import vazkii.psi.common.spell.SpellCompiler;
import vazkii.psi.common.spell.SpellContext;
import vazkii.psi.common.spell.SpellRuntimeException;
import vazkii.psi.common.spell.base.BasicSpellPieces;
import vazkii.psi.fixture.runtime.EnergyServerFixture;
import vazkii.psi.fixture.runtime.FeedbackPackets;
import vazkii.psi.fixture.runtime.PlayerFixture;

/** Native packet and cast fixtures, with a probe at the client GUI opening boundary. */
public final class LegacyStage3BScenarios {

    public static void run(String scenario, File directory) throws Exception {
        Psi.INSTANCE.preInit(new FMLPreInitializationEvent(new ASMDataTable(), directory));
        EntityPlayerMP player = EnergyServerFixture.player(directory);
        EmbeddedChannel transport = LegacyEnergyNetworkScenarios.transport(player);
        try {
            switch (scenario) {
                case "stage3b-ring-edit":
                    ringEdit(player);
                    break;
                case "stage3b-ring-cast":
                    ringCast(player, transport);
                    break;
                case "stage3b-spamless-chat":
                    spamlessChat(player, transport);
                    break;
                case "stage3b-runtime-error":
                    runtimeError(player, transport);
                    break;
                default:
                    throw new IllegalArgumentException(scenario);
            }
            assertNull(transport.readOutbound(), "unexpected extra feedback");
        } finally {
            ServerPacketQueue.clear();
            transport.finish();
            EnergyServerFixture.cleanup();
            RegionFileCache.clearRegionFileReferences();
        }
    }

    private static void ringEdit(EntityPlayerMP player) {
        World world = player.worldObj;
        ItemStack ring = new ItemStack(ModSpellItems.FLASH_RING);
        player.inventory.setInventorySlotContents(0, ring);
        SpellDocument original = debug("original", "1");
        SpellDocument draft = debug("edited", "2");
        ItemSpellDrive.setSpell(ring, original);
        player.setSneaking(true);

        NetworkManager connection = new NetworkManager(true);
        EmbeddedChannel client = new EmbeddedChannel(connection);
        CommonProxy previous = Psi.proxy;
        List<ItemStack> opened = new ArrayList<>();
        Psi.proxy = new CommonProxy() {

            @Override
            public void openFlashRing(EntityPlayer editor, ItemStack stack) {
                assertSame(player, editor);
                opened.add(stack);
            }
        };
        MessageFlashRingSync update;
        try {
            assertSame(ring, ring.getItem().onItemRightClick(ring, world, player));
            assertStoredSpell(original, ring);
            assertTrue(opened.isEmpty(), "server must not request an editor");

            world.isRemote = true;
            assertSame(ring, ring.getItem().onItemRightClick(ring, world, player));
            assertStoredSpell(original, ring);
            assertEquals(1, opened.size());
            assertSame(ring, opened.get(0), "the client must open the editor for the held ring");

            ProgrammerClientSession session = ProgrammerClientSession.forFlashRing(connection, player, opened.get(0));
            assertTrue(session.isFlashRing());
            assertEquals(ProgrammerClientSession.State.EDITABLE, session.refresh(connection, world, player));
            assertSpell(original, session.document());
            assertTrue(session.replace(connection, world, player, draft));
            assertSpell(draft, session.document());
            assertStoredSpell(original, ring);
            update = assertInstanceOf(MessageFlashRingSync.class, session.updateMessage(connection, world, player));
            assertSpell(draft, update.spell());
            assertNull(session.editMessage(connection, world, player));
        } finally {
            Psi.proxy = previous;
            world.isRemote = false;
            client.finish();
        }

        FMLEmbeddedChannel server = NetworkRegistry.INSTANCE.getChannel("psi", Side.SERVER);
        server.attr(NetworkRegistry.NET_HANDLER).set(player.playerNetServerHandler);
        try {
            deliverRingUpdate(server, update);
            assertStoredSpell(original, ring);
            tick(TickEvent.Phase.START);
            assertStoredSpell(original, ring);
            tick(TickEvent.Phase.END);
            assertStoredSpell(draft, ring);

            ItemStack drive = new ItemStack(ModSpellItems.SPELL_DRIVE);
            SpellDocument driveSpell = debug("drive", "3");
            ItemSpellDrive.setSpell(drive, driveSpell);
            player.inventory.setInventorySlotContents(1, drive);
            deliverRingUpdate(server, new MessageFlashRingSync(original));
            player.inventory.currentItem = 1;
            tick(TickEvent.Phase.END);
            assertStoredSpell(driveSpell, drive);
            assertStoredSpell(draft, ring);
        } finally {
            server.attr(NetworkRegistry.NET_HANDLER).set(null);
        }
    }

    private static void deliverRingUpdate(FMLEmbeddedChannel server, MessageFlashRingSync message) {
        FMLProxyPacket packet = assertInstanceOf(FMLProxyPacket.class, PsiNetwork.channel().getPacketFrom(message));
        try {
            assertEquals("psi", packet.channel());
            assertEquals(14, packet.payload().getUnsignedByte(packet.payload().readerIndex()));
            server.writeInbound(packet);
            server.checkException();
        } finally {
            packet.payload().release();
        }
    }

    private static void tick(TickEvent.Phase phase) {
        FMLCommonHandler.instance().bus().post(new TickEvent.ServerTickEvent(phase));
    }

    private static void ringCast(EntityPlayerMP player, EmbeddedChannel transport) {
        World world = player.worldObj;
        player.setPosition(3.5D, 64D, 0.5D);
        assertTrue(world.setBlock(3, 63, 3, Blocks.netherrack));
        world.setBlockToAir(3, 64, 3);
        SpellDocument blaze = new SpellDocument("blaze", new UUID(0, 3));
        blaze.put(4, 4, piece("trick_blaze", "position", 4));
        blaze.put(5, 4, piece("operator_vector_construct", "x", 1, "y", 2, "z", 4));
        blaze.put(5, 3, number("3"));
        blaze.put(5, 5, number("65"));
        blaze.put(6, 4, number("3"));

        ItemStack cad = ItemCAD.makeCAD(
            new ItemStack(ModCADComponents.get("cad_assembly_iron")),
            new ItemStack(ModCADComponents.get("cad_core_basic")),
            new ItemStack(ModCADComponents.get("cad_socket_basic")));
        ItemStack bullet = new ItemStack(ModSpellItems.SPELL_BULLET);
        ItemSpellDrive.setSpell(bullet, blaze);
        ISocketable.socketable(cad).setBulletInSocket(0, bullet);
        player.inventory.setInventorySlotContents(0, cad);
        PlayerPsiState energy = PsiPlayerProperties.attach(player).state();
        int startingPsi = 1000;
        energy.availablePsi(startingPsi);
        cad.getItem().onItemRightClick(cad, world, player);
        int bulletCost = startingPsi - energy.availablePsi();
        assertTrue(bulletCost > 0);
        assertSame(Blocks.fire, world.getBlock(3, 64, 3));
        FeedbackPackets.read(transport, 1, new MessageDeductPsi());

        assertTrue(world.setBlockToAir(3, 64, 3));
        ItemStack ring = new ItemStack(ModSpellItems.FLASH_RING);
        assertFalse(ISpellAcceptor.isContainer(ring), "the ring casts directly and cannot go in a CAD socket");
        ItemSpellDrive.setSpell(ring, blaze);
        player.inventory.setInventorySlotContents(1, ring);
        player.inventory.currentItem = 1;
        player.setSneaking(false);
        energy.availablePsi(startingPsi);
        assertSame(ring, ring.getItem().onItemRightClick(ring, world, player));
        assertSame(Blocks.fire, world.getBlock(3, 64, 3), "the ring must execute its spell");
        assertEquals(2 * bulletCost, startingPsi - energy.availablePsi());
        FeedbackPackets.read(transport, 1, new MessageDeductPsi());
    }

    private static void spamlessChat(EntityPlayerMP player, EmbeddedChannel transport) {
        MessageSpamlessChat unlabelled = spamless(player, transport, "12", null);
        MessageSpamlessChat first = spamless(player, transport, "12", "7.5");
        MessageSpamlessChat changed = spamless(player, transport, "34", "7.5");
        assertEquals("12.0", unlabelled.message());
        assertEquals(698306, unlabelled.magic());
        assertEquals("[7.5] 12.0", first.message());
        assertEquals(698313, first.magic());
        assertEquals("[7.5] 34.0", changed.message());
        assertEquals(first.magic(), changed.magic());

        List<String> chat = new ArrayList<>();
        EntityPlayer recipient =
            PlayerFixture.player(player.worldObj, "chat", message -> chat.add(message.getUnformattedText()));
        NetHandlerPlayClient connection = new NetHandlerPlayClient(null, null, new NetworkManager(true));
        ClientAuxiliaryInbox inbox = new ClientAuxiliaryInbox();
        inbox.connected(connection);
        inbox.enqueue(connection, first);
        inbox.enqueue(connection, changed);
        assertTrue(chat.isEmpty(), "messages wait until the client drains the inbox");
        inbox.drain(connection, recipient);
        assertEquals(Arrays.asList("[7.5] 12.0", "[7.5] 34.0"), chat);
    }

    private static MessageSpamlessChat spamless(EntityPlayerMP player, EmbeddedChannel transport, String target,
        String label) {
        SpellDocument doc = new SpellDocument("spamless", new UUID(0, 4));
        doc.put(4, 4, piece("trick_debug_spamless", "target", 4, "number", label == null ? 0 : 1));
        doc.put(5, 4, number(target));
        if (label != null) doc.put(4, 3, number(label));
        new SpellContext().setPlayer(player).setCompiledSpell(compile(doc)).safeExecute();
        return FeedbackPackets.read(transport, 10, new MessageSpamlessChat());
    }

    private static void runtimeError(EntityPlayerMP player, EmbeddedChannel transport) {
        SpellDocument doc = new SpellDocument("runtime error", new UUID(0, 5));
        doc.put(3, 2, piece("trick_evaluate", "target", 4));
        doc.put(4, 2, piece("operator_divide", "number1", 1, "number2", 4));
        doc.put(4, 1, number("1"));
        doc.put(5, 2, number("0"));
        CompiledSpell compiled = compile(doc);
        SpellRuntimeException error = assertThrows(SpellRuntimeException.class, () -> compiled.execute(ignored -> {}));
        assertEquals(SpellRuntimeException.DIVIDE_BY_ZERO, error.getMessage());
        assertEquals(5, error.x());
        assertEquals(3, error.y());
        new SpellContext().setPlayer(player).setCompiledSpell(compiled).safeExecute();
        FeedbackPackets.spellError(transport, error.getMessage(), error.x(), error.y());
        assertNull(transport.readOutbound());

        doc.put(3, 1, piece("error_suppressor"));
        CompiledSpell suppressed = compile(doc);
        assertTrue(suppressed.metadata().errorsSuppressed);
        assertThrows(SpellRuntimeException.class, () -> suppressed.execute(ignored -> {}));
        new SpellContext().setPlayer(player).setCompiledSpell(suppressed).safeExecute();
        assertNull(transport.readOutbound(), "error_suppressor must prevent all feedback for this failure");
    }

    private static CompiledSpell compile(SpellDocument doc) {
        return new SpellCompiler(BasicSpellPieces.registry()).compile(doc);
    }

    private static SpellDocument debug(String name, String value) {
        SpellDocument doc = new SpellDocument(name, new UUID(0, 2));
        doc.put(4, 4, piece("trick_debug", "target", 4));
        doc.put(5, 4, number(value));
        return doc;
    }

    private static PieceDocument piece(String id, Object... parameters) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("key", "psi:" + id);
        NBTTagCompound params = new NBTTagCompound();
        for (int i = 0; i < parameters.length; i += 2) {
            params.setInteger("psi.spellparam." + parameters[i], (Integer) parameters[i + 1]);
        }
        tag.setTag("params", params);
        return new PieceDocument(tag);
    }

    private static PieceDocument number(String value) {
        NBTTagCompound tag = piece("constant_number").data();
        tag.setString("constantValue", value);
        return new PieceDocument(tag);
    }

    private static void assertStoredSpell(SpellDocument expected, ItemStack stack) {
        assertSpell(expected, ItemSpellDrive.getSpell(stack));
    }

    private static void assertSpell(SpellDocument expected, SpellDocument actual) {
        assertNotNull(actual);
        assertEquals(SpellDocumentCodec.write(expected), SpellDocumentCodec.write(actual));
    }
}
