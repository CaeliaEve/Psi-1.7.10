package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.world.WorldServer;

import cpw.mods.fml.common.registry.GameRegistry;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import vazkii.psi.client.programmer.ProgrammerClientSession;
import vazkii.psi.client.programmer.ProgrammerClientSession.State;
import vazkii.psi.common.block.base.ModProgrammerBlock;
import vazkii.psi.common.block.tile.TileProgrammer;
import vazkii.psi.common.block.tile.TileProgrammer.ClientSnapshot;
import vazkii.psi.common.spell.SpellDocument;
import vazkii.psi.common.spell.SpellDocumentCodec;
import vazkii.psi.common.network.message.MessageSpellModified;
import vazkii.psi.fixture.runtime.EnergyServerFixture;

/**
 * Native WorldServer/EntityPlayerMP plus real NetworkManager/EmbeddedChannel.
 * isRemote is a controlled logical side only: no WorldClient, client game, GUI, or authorization acceptance.
 */
public final class LegacyProgrammerClientSessionScenarios {

    public static void run(String scenario, File directory) throws Exception {
        try (Fixture fixture = new Fixture(directory)) {
            if (scenario.equals("snapshot")) snapshot(fixture);
            else if (scenario.equals("session")) session(fixture);
            else throw new IllegalArgumentException(scenario);
        } finally {
            net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
            EnergyServerFixture.cleanup();
        }
    }

    // Catches publishing source/revision before parse finishes, retaining provenance after ordinary load,
    // or granting authority to constructor/readFromNBT/null-manager input.
    private static void snapshot(Fixture f) throws Exception {
        assertNull(f.tile.getClientSnapshot());
        f.tile.readFromNBT(f.disk);
        assertNull(f.tile.getClientSnapshot());
        ProgrammerClientSession waiting = new ProgrammerClientSession(f.manager, f.world, f.player, f.tile);
        f.tile.onDataPacket(null, wire(f.packet));
        assertNull(f.tile.getClientSnapshot(), "null-manager transport is not provenance");
        assertEquals(State.WAITING, waiting.refresh(f.manager, f.world, f.player));
        f.tile.onDataPacket(f.manager, wire(f.packet));
        ClientSnapshot accepted = f.tile.getClientSnapshot();
        assertNotNull(accepted);
        assertSame(f.manager, accepted.manager());
        assertSame(f.world, accepted.world());
        assertEquals(f.editId, accepted.editId());
        assertEquals(f.player.getCommandSenderName(), accepted.owner());
        assertEquals(
            "server-one",
            accepted.document()
                .name());
        SpellDocument exposedSnapshot = accepted.document();
        exposedSnapshot.put(0, 0, new vazkii.psi.common.spell.PieceDocument(number()));
        assertNull(
            accepted.document()
                .get(0, 0));
        assertNull(
            f.tile.getSpellForDrive()
                .get(0, 0));
        assertTrue(accepted.revision() > 0);
        assertEquals(State.EDITABLE, waiting.refresh(f.manager, f.world, f.player));

        NBTTagCompound bad = (NBTTagCompound) f.packet.func_148857_g()
            .copy();
        bad.setLong("editIdMost", 99L);
        bad.setInteger("playerLock", 12);
        assertThrows(
            IllegalArgumentException.class,
            () -> f.tile.onDataPacket(f.manager, new S35PacketUpdateTileEntity(0, 64, 0, 0, bad)));
        ClientSnapshot retained = f.tile.getClientSnapshot();
        assertSame(f.manager, retained.manager());
        assertSame(f.world, retained.world());
        assertEquals(accepted.revision(), retained.revision());
        assertEquals(f.editId, retained.editId());
        assertEquals(f.player.getCommandSenderName(), retained.owner());
        assertEquals(
            "server-one",
            retained.document()
                .name());
        assertEquals(f.editId, f.tile.getEditId());
        assertEquals(
            "server-one",
            f.tile.getSpellForDrive()
                .name());
        assertEquals(f.player.getCommandSenderName(), f.tile.getPlayerLock());
        assertEquals(State.EDITABLE, waiting.refresh(f.manager, f.world, f.player));

        f.tile.readFromNBT(f.disk);
        assertNull(f.tile.getClientSnapshot());
        assertEquals(State.INVALID, waiting.refresh(f.manager, f.world, f.player));
        f.tile.onDataPacket(f.manager, wire(f.packet));
        assertTrue(
            f.tile.getClientSnapshot()
                .revision() > accepted.revision());
        f.tile.onDataPacket(null, wire(f.packet));
        assertNull(f.tile.getClientSnapshot(), "a new unproven state cannot inherit old authority");
        f.tile.onDataPacket(f.manager, wire(f.packet));
        f.tile.onChunkUnload();
        assertNull(f.tile.getClientSnapshot());
        f.tile.onDataPacket(f.manager, wire(f.packet));
        f.tile.invalidate();
        assertNull(f.tile.getClientSnapshot());
    }

    // Catches tile-backed drafts, owner checks applied only at opening, reuse of old connection sources,
    // migration across replacement tiles/editIds, and treating a later S35 as a draft/save acknowledgement.
    private static void session(Fixture f) throws Exception {
        ProgrammerClientSession first = new ProgrammerClientSession(f.manager, f.world, f.player, f.tile);
        assertEquals(State.WAITING, first.refresh(f.manager, f.world, f.player));
        assertNull(first.document());
        assertFalse(first.replace(f.manager, f.world, f.player, named("unproven")));
        assertNull(first.editMessage(f.manager, f.world, f.player));
        f.tile.onDataPacket(f.manager, wire(f.packet));
        assertEquals(State.EDITABLE, first.refresh(f.manager, f.world, f.player));
        assertEquals(
            "server-one",
            first.document()
                .name());
        assertTrue(first.replace(f.manager, f.world, f.player, named("local-draft")));
        assertEquals(
            "server-one",
            f.tile.getSpellForDrive()
                .name());
        MessageSpellModified outgoing = first.editMessage(f.manager, f.world, f.player);
        assertNotNull(outgoing);
        assertEquals(f.editId, outgoing.editId());
        assertEquals(
            "local-draft",
            outgoing.spell()
                .name());
        SpellDocument exposedDraft = first.document();
        exposedDraft.put(0, 0, new vazkii.psi.common.spell.PieceDocument(number()));
        assertNull(
            first.document()
                .get(0, 0));
        assertNull(
            f.tile.getSpellForDrive()
                .get(0, 0));

        f.tile.onDataPacket(f.manager, wire(update(f.packet, "other-owner", "server-newer", f.editId)));
        assertNull(first.editMessage(f.manager, f.world, f.player), "send must recheck the new owner");
        assertEquals(State.BROWSING, first.refresh(f.manager, f.world, f.player));
        assertEquals(
            "local-draft",
            first.document()
                .name());
        assertFalse(first.replace(f.manager, f.world, f.player, named("forbidden")));
        assertFalse(first.undo(f.manager, f.world, f.player));
        assertNull(first.editMessage(f.manager, f.world, f.player));
        assertEquals(
            "server-newer",
            f.tile.getSpellForDrive()
                .name());
        f.tile
            .onDataPacket(f.manager, wire(update(f.packet, f.player.getCommandSenderName(), "server-again", f.editId)));
        assertEquals(State.EDITABLE, first.refresh(f.manager, f.world, f.player));
        assertTrue(first.undo(f.manager, f.world, f.player));
        assertEquals(
            "server-one",
            first.document()
                .name());
        assertTrue(first.redo(f.manager, f.world, f.player));
        assertEquals(
            "local-draft",
            first.document()
                .name());

        TileProgrammer replacement = new TileProgrammer();
        f.world.setTileEntity(0, 64, 0, replacement);
        assertSame(replacement, f.world.getTileEntity(0, 64, 0));
        assertEquals(State.INVALID, first.refresh(f.manager, f.world, f.player));
        assertNull(first.editMessage(f.manager, f.world, f.player));
        assertEquals(
            "local-draft",
            first.document()
                .name());
        replacement.onDataPacket(f.manager, wire(f.packet));
        NetworkManager current = new NetworkManager(true);
        EmbeddedChannel channel = new EmbeddedChannel(current);
        try {
            ProgrammerClientSession second = new ProgrammerClientSession(current, f.world, f.player, replacement);
            assertEquals(State.WAITING, second.refresh(current, f.world, f.player));
            assertNull(second.editMessage(current, f.world, f.player));
            replacement.onDataPacket(current, wire(f.packet));
            assertEquals(State.EDITABLE, second.refresh(current, f.world, f.player));
            assertTrue(second.replace(current, f.world, f.player, named("new-connection-draft")));
            assertEquals(State.INVALID, first.refresh(current, f.world, f.player));
            replacement.onDataPacket(f.manager, wire(f.packet));
            assertEquals(State.INVALID, second.refresh(current, f.world, f.player));
            assertNull(second.editMessage(current, f.world, f.player));
            assertEquals(
                "new-connection-draft",
                second.document()
                    .name());

            replacement.onDataPacket(current, wire(f.packet));
            ProgrammerClientSession third = new ProgrammerClientSession(current, f.world, f.player, replacement);
            assertEquals(State.EDITABLE, third.refresh(current, f.world, f.player));
            assertTrue(third.replace(current, f.world, f.player, named("identity-draft")));
            replacement.onDataPacket(
                current,
                wire(update(f.packet, f.player.getCommandSenderName(), "different-instance", new UUID(91, 92))));
            assertEquals(State.INVALID, third.refresh(current, f.world, f.player));
            assertNull(third.editMessage(current, f.world, f.player));
            assertEquals(
                "identity-draft",
                third.document()
                    .name());
        } finally {
            channel.finish();
        }
    }

    private static final class Fixture implements AutoCloseable {

        final EntityPlayerMP player;
        final WorldServer world;
        final TileProgrammer tile;
        final NetworkManager manager = new NetworkManager(true);
        final EmbeddedChannel channel = new EmbeddedChannel(manager);
        final S35PacketUpdateTileEntity packet;
        final NBTTagCompound disk;
        final UUID editId;

        Fixture(File directory) {
            ModProgrammerBlock.register();
            player = EnergyServerFixture.player(directory);
            world = (WorldServer) player.worldObj;
            player.setPosition(0.5D, 64.5D, 0.5D);
            assertTrue(world.setBlock(0, 64, 0, GameRegistry.findBlock("psi", "programmer"), 0, 3));
            TileProgrammer authority = (TileProgrammer) world.getTileEntity(0, 64, 0);
            assertTrue(authority.beginEditing(player));
            authority.setSpellFromEditor(player, named("server-one"));
            packet = (S35PacketUpdateTileEntity) authority.getDescriptionPacket();
            editId = authority.getEditId();
            disk = new NBTTagCompound();
            authority.writeToNBT(disk);
            tile = new TileProgrammer();
            world.setTileEntity(0, 64, 0, tile);
            assertSame(tile, world.getTileEntity(0, 64, 0));
            // Controlled logical side only, matching the existing native tile fixture boundary.
            world.isRemote = true;
            assertTrue(tile.canPlayerInteract(player));
            assertTrue(manager.isChannelOpen());
        }

        public void close() {
            world.isRemote = false;
            channel.finish();
        }
    }

    private static S35PacketUpdateTileEntity wire(S35PacketUpdateTileEntity source) throws Exception {
        PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
        try {
            source.writePacketData(buffer);
            S35PacketUpdateTileEntity result = new S35PacketUpdateTileEntity();
            result.readPacketData(buffer);
            assertEquals(0, buffer.readableBytes());
            return result;
        } finally {
            buffer.release();
        }
    }

    private static S35PacketUpdateTileEntity update(S35PacketUpdateTileEntity source, String owner, String name,
        UUID id) {
        NBTTagCompound tag = (NBTTagCompound) source.func_148857_g()
            .copy();
        tag.setString("playerLock", owner);
        tag.setTag("spell", SpellDocumentCodec.write(named(name)));
        tag.setLong("editIdMost", id.getMostSignificantBits());
        tag.setLong("editIdLeast", id.getLeastSignificantBits());
        return new S35PacketUpdateTileEntity(0, 64, 0, 0, tag);
    }

    private static SpellDocument named(String name) {
        return new SpellDocument(name, new UUID(3, 7));
    }

    private static NBTTagCompound number() {
        NBTTagCompound data = new NBTTagCompound();
        data.setString("key", "psi:constant_number");
        data.setString("constantValue", "4");
        return data;
    }
}
