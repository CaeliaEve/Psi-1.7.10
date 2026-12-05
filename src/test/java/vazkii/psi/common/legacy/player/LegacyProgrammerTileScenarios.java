package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.server.management.ItemInWorldManager;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.discovery.ASMDataTable;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import io.netty.buffer.Unpooled;
import vazkii.psi.Psi;
import vazkii.psi.common.block.BlockProgrammer;
import vazkii.psi.common.block.tile.TileProgrammer;
import vazkii.psi.common.spell.PieceDocument;
import vazkii.psi.common.spell.SpellDocument;
import vazkii.psi.common.spell.SpellDocumentCodec;
import vazkii.psi.fixture.runtime.EnergyServerFixture;

/** Native preInit registration, real WorldServer/MP, persistence and S35 wire snapshots. */
public final class LegacyProgrammerTileScenarios {

    public static void run(String scenario, File directory) throws Exception {
        new Psi().preInit(new FMLPreInitializationEvent(new ASMDataTable(), directory));
        // Missing registration must fail as an assertion before lookups, casts or world setup can obscure RED.
        Block registered = GameRegistry.findBlock("psi", "programmer");
        assertNotNull(registered, "preInit must register psi:programmer");
        assertInstanceOf(BlockProgrammer.class, registered);
        Item item = GameRegistry.findItem("psi", "programmer");
        assertNotNull(item, "preInit must register the psi:programmer ItemBlock");
        assertSame(Item.getItemFromBlock(registered), item);
        assertEquals(EnumRarity.uncommon, item.getRarity(new ItemStack(item)));
        new Psi().preInit(new FMLPreInitializationEvent(new ASMDataTable(), directory));
        assertSame(registered, GameRegistry.findBlock("psi", "programmer"));
        assertSame(item, GameRegistry.findItem("psi", "programmer"));
        EntityPlayerMP player = EnergyServerFixture.player(directory);
        WorldServer world = (WorldServer) player.worldObj;
        player.setPosition(0.5, 64.5, 0.5);
        try {
            assertTrue(world.setBlock(0, 64, 0, registered, 5, 3));
            assertInstanceOf(TileProgrammer.class, world.getTileEntity(0, 64, 0));
            TileProgrammer tile = (TileProgrammer) world.getTileEntity(0, 64, 0);
            if (scenario.endsWith("storage")) storage(player, world, (BlockProgrammer) registered, tile);
            else if (scenario.endsWith("ownership")) ownership(player, world, tile, directory);
            else if (scenario.endsWith("packets")) packets(player, world, tile);
            else throw new IllegalArgumentException(scenario);
            System.out.println(
                "PROGRAMMER_TILE_EVIDENCE " + scenario
                    + " native WorldServer/EntityPlayerMP/NBT/S35; client: controlled logical side only;"
                    + " no launched client or chunk-watcher broadcast claim");
        } finally {
            world.isRemote = false;
            net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
            EnergyServerFixture.cleanup();
        }
    }

    // Missing metadata preservation, comparator compilation or independent persisted snapshots fail here.
    private static void storage(EntityPlayerMP player, WorldServer world, BlockProgrammer block, TileProgrammer tile) {
        assertFalse(tile.isEnabled());
        assertEquals(0, block.getComparatorInputOverride(world, 0, 64, 0, 0));
        assertTrue(block.hasComparatorInputOverride());
        SpellDocument input = debug();
        NBTTagCompound expected = SpellDocumentCodec.write(input);
        world.getChunkFromChunkCoords(0, 0).isModified = false;
        assertTrue(tile.setSpellFromDrive(player, input));
        assertEquals("mpenergy", tile.getPlayerLock());
        assertTrue(tile.isEnabled());
        assertTrue(tile.canCompile(player));
        assertEquals(2, block.getComparatorInputOverride(world, 0, 64, 0, 0));
        assertEquals(13, world.getBlockMetadata(0, 64, 0), "enable bit 8 must preserve facing 5");
        assertSame(tile, world.getTileEntity(0, 64, 0));
        assertTrue(world.getChunkFromChunkCoords(0, 0).isModified, "accepted edits must dirty the native chunk");
        input.put(5, 4, piece("addon:changed"));
        tile.getSpellForDrive()
            .put(4, 4, null);
        assertEquals(expected, SpellDocumentCodec.write(tile.getSpellForDrive()));
        NBTTagCompound saved = saved(tile);
        assertEquals("psi:programmer", saved.getString("id"));
        assertEquals(0, saved.getInteger("x"));
        assertEquals(64, saved.getInteger("y"));
        assertEquals(0, saved.getInteger("z"));
        assertEquals(expected, saved.getCompoundTag("spell"));
        assertEquals(
            17,
            saved.getCompoundTag("spell")
                .getCompoundTag("addon:extension")
                .getInteger("value"));
        assertFalse(saved.hasKey("editIdMost"));
        assertFalse(saved.hasKey("editIdLeast"));
        TileEntity reloaded = TileEntity.createAndLoadEntity(saved);
        assertInstanceOf(TileProgrammer.class, reloaded);
        TileProgrammer restored = (TileProgrammer) reloaded;
        assertEquals(expected, SpellDocumentCodec.write(restored.getSpellForDrive()));
        assertEquals("mpenergy", restored.getPlayerLock());
        assertTrue(restored.isEnabled());
        saved.getCompoundTag("spell")
            .setString("spellName", "changed disk snapshot");
        assertEquals(
            "programmer",
            restored.getSpellForDrive()
                .name());
        assertTrue(tile.setSpellFromDrive(player, unknown()));
        assertTrue(tile.isEnabled());
        assertFalse(tile.canCompile(null));
        assertEquals(1, block.getComparatorInputOverride(world, 0, 64, 0, 0));
        assertTrue(tile.setSpellFromDrive(player, empty()));
        assertFalse(tile.isEnabled());
        assertEquals(0, block.getComparatorInputOverride(world, 0, 64, 0, 0));
        assertEquals(5, world.getBlockMetadata(0, 64, 0));
        float[] yaws = { 0F, 90F, 180F, 270F };
        int[] facings = { 2, 5, 3, 4 };
        for (int i = 0; i < yaws.length; i++) {
            player.rotationYaw = yaws[i];
            block.onBlockPlacedBy(world, 0, 64, 0, player, new ItemStack(block));
            assertEquals(facings[i], world.getBlockMetadata(0, 64, 0));
        }
        assertEquals(new NBTTagCompound(), saved(new TileProgrammer()).getCompoundTag("spell"));
    }

    // Wrong ownership rules, accepting malformed inputs or skipping any current-world write guard fail here.
    private static void ownership(EntityPlayerMP owner, WorldServer world, TileProgrammer tile, File directory) {
        EntityPlayerMP other = new EntityPlayerMP(
            owner.mcServer,
            world,
            new GameProfile(new UUID(0, 19), "other"),
            new ItemInWorldManager(world));
        other.setPosition(0.5, 64.5, 0.5);
        tile.setSpellFromEditor(owner, debug());
        assertTrue(tile.isEnabled());
        assertEquals("", tile.getPlayerLock(), "unlocked editor writes do not acquire ownership");
        assertTrue(tile.beginEditing(other));
        assertEquals("other", tile.getPlayerLock());
        NBTTagCompound locked = saved(tile);
        tile.setSpellFromEditor(owner, unknown());
        assertFalse(tile.setSpellFromDrive(owner, unknown()));
        assertTrue(tile.beginEditing(owner), "a nearby non-owner can still prepare a read-only view");
        assertEquals(locked, saved(tile));
        assertTrue(tile.setSpellFromDrive(other, empty()));
        assertTrue(tile.setSpellFromDrive(owner, debug()), "empty tiles transfer their old lock to the importer");
        assertEquals("mpenergy", tile.getPlayerLock());
        NBTTagCompound before = saved(tile);
        SpellDocument malformed = debug();
        NBTTagCompound badData = malformed.get(4, 4)
            .data();
        badData.getCompoundTag("params")
            .setInteger("psi.spellparam.target", 6);
        malformed.put(4, 4, new PieceDocument(badData));
        assertThrows(IllegalArgumentException.class, () -> tile.setSpellFromEditor(owner, malformed));
        assertThrows(IllegalArgumentException.class, () -> tile.setSpellFromDrive(owner, malformed));
        assertEquals(before, saved(tile));
        assertEquals(13, world.getBlockMetadata(0, 64, 0));
        owner.setPosition(8.5, 64.5, 0.5);
        assertTrue(tile.canPlayerInteract(owner), "distance exactly 8 from the center is allowed");
        tile.setSpellFromEditor(owner, unknown());
        assertEquals(
            "addon:unknown",
            tile.getSpellForDrive()
                .get(0, 0)
                .data()
                .getString("key"));
        NBTTagCompound guarded = saved(tile);
        owner.setPosition(8.51, 64.5, 0.5);
        assertFalse(tile.canPlayerInteract(owner), "distance 8.01 from the center is rejected");
        rejected(tile, owner, guarded);
        owner.setPosition(0.5, 64.5, 0.5);
        owner.isDead = true;
        assertFalse(tile.canPlayerInteract(owner));
        rejected(tile, owner, guarded);
        owner.isDead = false;
        EntityPlayerMP away = EnergyServerFixture.player(new File(directory, "other-world"));
        owner.worldObj = away.worldObj;
        assertFalse(tile.canPlayerInteract(owner));
        rejected(tile, owner, guarded);
        owner.worldObj = world;
        world.isRemote = true;
        rejected(tile, owner, guarded);
        world.isRemote = false;
        world.removeTileEntity(0, 64, 0);
        world.setTileEntity(0, 64, 0, new TileProgrammer());
        assertFalse(tile.canPlayerInteract(owner));
        rejected(tile, owner, guarded);
        TileProgrammer unloaded = new TileProgrammer();
        unloaded.setWorldObj(world);
        unloaded.xCoord = 160000;
        unloaded.yCoord = 64;
        unloaded.zCoord = 160000;
        owner.setPosition(160000.5, 64.5, 160000.5);
        assertFalse(
            world.getChunkProvider()
                .chunkExists(10000, 10000));
        assertFalse(unloaded.canPlayerInteract(owner));
        assertFalse(
            world.getChunkProvider()
                .chunkExists(10000, 10000),
            "validation must not generate the target chunk");
    }

    // Aliased packet NBT, saved edit IDs, partial packet application and reused instance IDs fail here.
    private static void packets(EntityPlayerMP player, WorldServer world, TileProgrammer tile) throws Exception {
        assertTrue(tile.setSpellFromDrive(player, debug()));
        NBTTagCompound expected = saved(tile);
        UUID editId = tile.getEditId();
        assertNotNull(editId, "a server tile needs an instance identity before its first description packet");
        S35PacketUpdateTileEntity packet = (S35PacketUpdateTileEntity) tile.getDescriptionPacket();
        assertNotNull(packet);
        assertEquals(
            editId.getMostSignificantBits(),
            packet.func_148857_g()
                .getLong("editIdMost"));
        assertEquals(
            editId.getLeastSignificantBits(),
            packet.func_148857_g()
                .getLong("editIdLeast"));
        PacketBuffer wire = new PacketBuffer(Unpooled.buffer());
        S35PacketUpdateTileEntity received = new S35PacketUpdateTileEntity();
        try {
            packet.writePacketData(wire);
            received.readPacketData(wire);
            assertEquals(0, wire.readableBytes());
        } finally {
            wire.release();
        }
        packet.func_148857_g()
            .getCompoundTag("spell")
            .setString("spellName", "mutated old packet");
        assertEquals(expected, saved(tile));
        assertEquals(
            "programmer",
            received.func_148857_g()
                .getCompoundTag("spell")
                .getString("spellName"));
        TileProgrammer reloaded = (TileProgrammer) TileEntity.createAndLoadEntity(expected);
        assertNotEquals(editId, reloaded.getEditId());
        UUID localId = reloaded.getEditId();
        NBTTagCompound forgedDisk = (NBTTagCompound) expected.copy();
        forgedDisk.setLong("editIdMost", editId.getMostSignificantBits());
        forgedDisk.setLong("editIdLeast", editId.getLeastSignificantBits());
        reloaded.readFromNBT(forgedDisk);
        assertEquals(localId, reloaded.getEditId(), "disk NBT cannot restore another instance's runtime identity");
        assertFalse(saved(reloaded).hasKey("editIdMost"));
        assertFalse(saved(reloaded).hasKey("editIdLeast"));
        // Controlled logical client only: no Minecraft client, socket, GUI or chunk watcher is started.
        reloaded.setWorldObj(world);
        world.isRemote = true;
        reloaded.onDataPacket(null, received);
        assertEquals(editId, reloaded.getEditId());
        assertEquals(expected, saved(reloaded));
        received.func_148857_g()
            .getCompoundTag("spell")
            .setString("spellName", "changed received packet");
        assertEquals(
            "programmer",
            reloaded.getSpellForDrive()
                .name());
        NBTTagCompound invalid = (NBTTagCompound) expected.copy();
        invalid.setString("playerLock", "attacker");
        invalid.setLong("editIdMost", 7);
        invalid.setLong("editIdLeast", 8);
        invalid.getCompoundTag("spell")
            .setString("uuidMost", "wrong type");
        assertThrows(
            IllegalArgumentException.class,
            () -> reloaded.onDataPacket(null, new S35PacketUpdateTileEntity(0, 64, 0, 0, invalid)));
        assertEquals(expected, saved(reloaded), "packet validation must finish before changing any state");
        assertEquals(editId, reloaded.getEditId());
        world.isRemote = false;
        world.removeTileEntity(0, 64, 0);
        assertTrue(world.setBlockToAir(0, 64, 0));
        assertTrue(world.setBlock(0, 64, 0, GameRegistry.findBlock("psi", "programmer"), 5, 3));
        assertNotEquals(editId, ((TileProgrammer) world.getTileEntity(0, 64, 0)).getEditId());
    }

    private static void rejected(TileProgrammer tile, EntityPlayerMP player, NBTTagCompound expected) {
        tile.setSpellFromEditor(player, empty());
        assertFalse(tile.setSpellFromDrive(player, empty()));
        assertFalse(tile.beginEditing(player));
        assertEquals(expected, saved(tile));
    }

    private static NBTTagCompound saved(TileProgrammer tile) {
        NBTTagCompound result = new NBTTagCompound();
        tile.writeToNBT(result);
        return result;
    }

    private static SpellDocument empty() {
        return new SpellDocument("empty", new UUID(0, 1));
    }

    private static SpellDocument unknown() {
        SpellDocument document = empty();
        document.put(0, 0, piece("addon:unknown"));
        return document;
    }

    private static SpellDocument debug() {
        SpellDocument document = new SpellDocument("programmer", new UUID(0, 4));
        NBTTagCompound trick = new NBTTagCompound();
        trick.setString("key", "psi:trick_debug");
        NBTTagCompound params = new NBTTagCompound();
        params.setInteger("psi.spellparam.target", 4);
        trick.setTag("params", params);
        document.put(4, 4, new PieceDocument(trick));
        NBTTagCompound number = new NBTTagCompound();
        number.setString("key", "psi:constant_number");
        number.setString("constantValue", "4");
        document.put(5, 4, new PieceDocument(number));
        NBTTagCompound extended = SpellDocumentCodec.write(document);
        NBTTagCompound extension = new NBTTagCompound();
        extension.setInteger("value", 17);
        extended.setTag("addon:extension", extension);
        return SpellDocumentCodec.read(extended);
    }

    private static PieceDocument piece(String id) {
        NBTTagCompound data = new NBTTagCompound();
        data.setString("key", id);
        return new PieceDocument(data);
    }
}
