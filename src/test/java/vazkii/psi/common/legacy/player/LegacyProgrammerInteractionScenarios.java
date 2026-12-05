package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.Packet;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.network.play.server.S29PacketSoundEffect;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.server.management.ItemInWorldManager;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.WorldManager;
import net.minecraft.world.WorldServer;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.discovery.ASMDataTable;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import vazkii.psi.Psi;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.common.block.BlockProgrammer;
import vazkii.psi.common.block.tile.TileProgrammer;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.ItemSpellDrive;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.item.base.ModSpellItems;
import vazkii.psi.common.player.PsiPlayerProperties;
import vazkii.psi.common.spell.PieceDocument;
import vazkii.psi.common.spell.SpellDocument;
import vazkii.psi.common.spell.SpellDocumentCodec;
import vazkii.psi.fixture.runtime.EnergyServerFixture;

/** Real manager interaction, registered items/tile, MP S35, and native block-position S29 sound delivery. */
public final class LegacyProgrammerInteractionScenarios {

    public static void run(String scenario, File directory) throws Exception {
        new Psi().preInit(new FMLPreInitializationEvent(new ASMDataTable(), directory));
        EntityPlayerMP player = EnergyServerFixture.player(directory);
        WorldServer world = (WorldServer) player.worldObj;
        player.setPosition(0.5, 64.5, 2.5); // Deliberately distinct from the sound's block center.
        PsiPlayerProperties.attach(player);
        EmbeddedChannel channel = LegacyEnergyNetworkScenarios.transport(player);
        WorldManager sounds = new WorldManager(player.mcServer, world);
        try {
            BlockProgrammer block = assertInstanceOf(
                BlockProgrammer.class,
                GameRegistry.findBlock("psi", "programmer"));
            assertTrue(world.setBlock(0, 64, 0, block, 5, 3));
            TileProgrammer tile = assertInstanceOf(TileProgrammer.class, world.getTileEntity(0, 64, 0));
            world.addWorldAccess(sounds);
            player.mcServer.getConfigurationManager().playerEntityList.add(player);
            if (scenario.endsWith("programming")) programming(player, world, tile, channel);
            else if (scenario.endsWith("drives")) drives(player, world, block, tile, channel);
            else throw new IllegalArgumentException(scenario);
            System.out.println(
                "PROGRAMMER_INTERACTION_EVIDENCE " + scenario
                    + " native ItemInWorldManager/WorldServer/MP/S35/WorldManager/S29;"
                    + " client: controlled logical side only; no GUI/game or chunk-watcher broadcast claim");
        } finally {
            world.isRemote = false;
            world.removeWorldAccess(sounds);
            player.mcServer.getConfigurationManager().playerEntityList.remove(player);
            channel.finish();
            net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
            EnergyServerFixture.cleanup();
        }
    }

    // Missing activation/item forwarding, fresh copied identity, correct selected CAD slot or feedback fail here.
    private static void programming(EntityPlayerMP player, WorldServer world, TileProgrammer tile,
        EmbeddedChannel channel) throws Exception {
        SpellDocument original = debug("programmer", new UUID(0, 4));
        tile.setSpellFromEditor(player, original);
        assertTrue(tile.canCompile(player));
        assertEquals("", tile.getPlayerLock());
        ItemStack twoBullets = new ItemStack(ModSpellItems.SPELL_BULLET, 2);
        hold(player, twoBullets, false);
        assertTrue(click(player), "Programmer activation must consume and program the actual held bullet");
        assertEquals(1, twoBullets.stackSize);
        assertNull(ItemSpellDrive.getSpell(twoBullets), "the remaining held bullet is unprogrammed");
        ItemStack programmed = null;
        for (ItemStack stack : player.inventory.mainInventory) {
            if (stack != null && stack != twoBullets && stack.getItem() == ModSpellItems.SPELL_BULLET) {
                assertNull(programmed, "one programmed single bullet must be added to the inventory");
                programmed = stack;
            }
        }
        assertNotNull(programmed);
        assertEquals(1, programmed.stackSize);
        assertProgrammed(original, ItemSpellDrive.getSpell(programmed));
        assertEquals(SpellDocumentCodec.write(ItemSpellDrive.getSpell(programmed)), document(tile));
        feedback(channel, tile, "psi:bullet_create", true, null);

        ItemStack clientBullet = new ItemStack(ModSpellItems.SPELL_BULLET);
        hold(player, clientBullet, false);
        NBTTagCompound clientBefore = saved(tile);
        world.isRemote = true;
        try {
            assertTrue(click(player), "client prediction consumes a valid programming interaction");
            assertNull(ItemSpellDrive.getSpell(clientBullet));
            assertEquals(1, clientBullet.stackSize);
            assertEquals(clientBefore, saved(tile));
            assertNull(channel.readOutbound(), "client interaction must not write or send server feedback");
        } finally {
            world.isRemote = false;
        }

        ItemStack sneakingBullet = new ItemStack(ModSpellItems.SPELL_BULLET);
        SpellDocument beforeSneaking = tile.getSpellForDrive();
        hold(player, sneakingBullet, true);
        assertTrue(click(player), "native sneak bypass of block activation must reach bullet.onItemUse");
        assertProgrammed(beforeSneaking, ItemSpellDrive.getSpell(sneakingBullet));
        assertEquals(SpellDocumentCodec.write(ItemSpellDrive.getSpell(sneakingBullet)), document(tile));
        feedback(channel, tile, "psi:bullet_create", true, null);

        ItemStack cad = ItemCAD.makeCAD(
            new ItemStack(ModCADComponents.get("cad_assembly_iron")),
            new ItemStack(ModCADComponents.get("cad_core_basic")),
            new ItemStack(ModCADComponents.get("cad_socket_basic")));
        ISocketable magazine = ISocketable.socketable(cad);
        ItemStack zero = new ItemStack(ModSpellItems.SPELL_BULLET);
        ItemSpellDrive.setSpell(zero, debug("zero", new UUID(0, 20)));
        magazine.setBulletInSocket(0, zero);
        magazine.setBulletInSocket(2, new ItemStack(ModSpellItems.SPELL_BULLET));
        magazine.setSelectedSlot(2);
        NBTTagCompound zeroBefore = itemTag(magazine.getBulletInSocket(0));
        SpellDocument beforeCad = tile.getSpellForDrive();
        hold(player, cad, true);
        assertTrue(click(player), "native sneak bypass must reach CAD.onItemUse and its selected acceptor");
        assertProgrammed(beforeCad, ItemSpellDrive.getSpell(magazine.getBulletInSocket(2)));
        assertEquals(zeroBefore, itemTag(magazine.getBulletInSocket(0)));
        assertNull(ItemSpellDrive.getSpell(cad), "the CAD root never owns the programmed document");
        assertEquals(
            10,
            PsiPlayerProperties.get(player)
                .getCADProgrammingCooldown());
        feedback(channel, tile, "psi:bullet_create", true, null);

        NBTTagCompound cadBeforeEditing = itemTag(cad);
        NBTTagCompound spellBeforeEditing = document(tile);
        hold(player, cad, false);
        assertTrue(click(player), "non-sneaking CAD prepares editing");
        assertEquals(cadBeforeEditing, itemTag(cad));
        assertEquals(spellBeforeEditing, document(tile));
        assertEquals(player.getCommandSenderName(), tile.getPlayerLock());
        feedback(channel, tile, null, true, null);

        EntityPlayerMP reader = visitor(player, world);
        EmbeddedChannel readerChannel = LegacyEnergyNetworkScenarios.transport(reader);
        try {
            NBTTagCompound locked = saved(tile);
            hold(reader, null, false);
            assertTrue(click(reader), "a non-owner can prepare a read-only view");
            assertEquals(locked, saved(tile));
            feedback(readerChannel, tile, null, true, null);
        } finally {
            readerChannel.finish();
        }

        tile.setSpellFromEditor(player, unknown());
        ItemStack rejected = new ItemStack(ModSpellItems.SPELL_BULLET);
        hold(player, rejected, false);
        NBTTagCompound rejectedBefore = itemTag(rejected);
        NBTTagCompound invalidBefore = saved(tile);
        assertFalse(tile.canCompile(player));
        assertTrue(click(player), "failed programming compilation is still a consumed interaction");
        assertEquals(rejectedBefore, itemTag(rejected));
        assertEquals(invalidBefore, saved(tile));
        feedback(channel, tile, "psi:compile_error", false, null);
    }

    // Missing drive fall-through, direction-specific copy/compile rules, ownership or server authority fail here.
    private static void drives(EntityPlayerMP owner, WorldServer world, BlockProgrammer block, TileProgrammer tile,
        EmbeddedChannel channel) throws Exception {
        SpellDocument original = debug("export", new UUID(0, 31));
        tile.setSpellFromEditor(owner, original);
        ItemStack drive = new ItemStack(ModSpellItems.SPELL_DRIVE);
        hold(owner, drive, false);
        assertFalse(
            block.onBlockActivated(world, 0, 64, 0, owner, 1, 0.5F, 0.5F, 0.5F),
            "block must let drive.onItemUse run without acquiring an editor lock");
        assertEquals("", tile.getPlayerLock());
        assertTrue(click(owner), "native manager must fall through to drive.onItemUse and export");
        assertEquals(SpellDocumentCodec.write(original), SpellDocumentCodec.write(ItemSpellDrive.getSpell(drive)));
        assertEquals(
            original.uuid(),
            tile.getSpellForDrive()
                .uuid(),
            "drive export preserves the document UUID");
        assertEquals("", tile.getPlayerLock(), "export does not acquire the edit lock");
        feedback(channel, tile, "psi:bullet_create", false, null);
        SpellDocument detachedDrive = ItemSpellDrive.getSpell(drive);
        detachedDrive.put(5, 4, null);
        assertEquals(SpellDocumentCodec.write(original), document(tile));
        assertEquals(SpellDocumentCodec.write(original), SpellDocumentCodec.write(ItemSpellDrive.getSpell(drive)));
        SpellDocument detachedTile = tile.getSpellForDrive();
        detachedTile.put(4, 4, null);
        assertEquals(SpellDocumentCodec.write(original), SpellDocumentCodec.write(ItemSpellDrive.getSpell(drive)));

        SpellDocument unknown = unknown();
        ItemSpellDrive.setSpell(drive, unknown);
        assertTrue(click(owner), "a nonempty drive imports structurally valid unknown pieces");
        assertEquals(SpellDocumentCodec.write(unknown), document(tile));
        assertFalse(tile.canCompile(owner), "drive import is structural validation, not spell compilation");
        assertEquals(owner.getCommandSenderName(), tile.getPlayerLock());
        feedback(channel, tile, "psi:bullet_create", false, null);
        ItemStack emptyOnUnknown = new ItemStack(ModSpellItems.SPELL_DRIVE);
        hold(owner, emptyOnUnknown, false);
        NBTTagCompound uncompileable = saved(tile);
        assertFalse(click(owner), "an empty drive must not export an uncompileable document");
        assertNull(ItemSpellDrive.getSpell(emptyOnUnknown));
        assertEquals(uncompileable, saved(tile));
        feedback(channel, tile, null, false, null);
        hold(owner, drive, false);
        ItemSpellDrive.setSpell(drive, original);
        assertEquals(SpellDocumentCodec.write(unknown), document(tile), "rewriting the drive cannot mutate the tile");
        tile.setSpellFromEditor(owner, debug("changed tile", new UUID(0, 32)));
        assertEquals(SpellDocumentCodec.write(original), SpellDocumentCodec.write(ItemSpellDrive.getSpell(drive)));

        EntityPlayerMP other = visitor(owner, world);
        EmbeddedChannel otherChannel = LegacyEnergyNetworkScenarios.transport(other);
        other.mcServer.getConfigurationManager().playerEntityList.add(other);
        try {
            ItemStack imported = new ItemStack(ModSpellItems.SPELL_DRIVE);
            ItemSpellDrive.setSpell(imported, unknown);
            hold(other, imported, false);
            NBTTagCompound locked = saved(tile);
            NBTTagCompound driveBefore = itemTag(imported);
            assertTrue(click(other), "denied drive import consumes and reports the owner lock");
            assertEquals(locked, saved(tile));
            assertEquals(driveBefore, itemTag(imported));
            feedback(otherChannel, tile, null, false, "psimisc.not_your_programmer");

            tile.setSpellFromEditor(owner, new SpellDocument("empty", new UUID(0, 33)));
            assertFalse(tile.isEnabled());
            assertEquals(owner.getCommandSenderName(), tile.getPlayerLock());
            assertTrue(click(other), "an empty tile can be acquired by another importing player");
            assertEquals(other.getCommandSenderName(), tile.getPlayerLock());
            assertEquals(SpellDocumentCodec.write(unknown), document(tile));
            feedback(otherChannel, tile, "psi:bullet_create", false, null);
            feedback(channel, tile, "psi:bullet_create", false, null);
            ItemSpellDrive.setSpell(imported, original);
            assertEquals(SpellDocumentCodec.write(unknown), document(tile));
            tile.setSpellFromEditor(other, debug("client baseline", new UUID(0, 34)));
            NBTTagCompound clientTile = saved(tile);
            ItemStack clientExport = new ItemStack(ModSpellItems.SPELL_DRIVE);
            hold(other, clientExport, false);
            world.isRemote = true;
            try {
                assertTrue(click(other), "client consumes a valid export without writing the disk");
                assertNull(ItemSpellDrive.getSpell(clientExport));
                assertEquals(clientTile, saved(tile));
                hold(other, imported, false);
                NBTTagCompound clientDrive = itemTag(imported);
                assertTrue(click(other), "client consumes an import without writing either document");
                assertEquals(clientDrive, itemTag(imported));
                assertEquals(clientTile, saved(tile));
                assertNull(otherChannel.readOutbound(), "client drive interaction emits no server feedback");
                assertNull(channel.readOutbound(), "client interaction emits no nearby server sound");
            } finally {
                world.isRemote = false;
            }
            assertTrue(world.setBlock(2, 64, 0, Blocks.stone));
            assertFalse(
                other.theItemInWorldManager
                    .activateBlockOrUseItem(other, world, imported, 2, 64, 0, 1, 0.5F, 0.5F, 0.5F),
                "drive use on a non-Programmer passes through");
        } finally {
            other.mcServer.getConfigurationManager().playerEntityList.remove(other);
            otherChannel.finish();
        }
    }

    private static void hold(EntityPlayerMP player, ItemStack stack, boolean sneaking) {
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, stack);
        player.setSneaking(sneaking);
    }

    private static boolean click(EntityPlayerMP player) {
        return player.theItemInWorldManager
            .activateBlockOrUseItem(player, player.worldObj, player.getHeldItem(), 0, 64, 0, 1, 0.5F, 0.5F, 0.5F);
    }

    private static EntityPlayerMP visitor(EntityPlayerMP owner, WorldServer world) {
        EntityPlayerMP player = new EntityPlayerMP(
            owner.mcServer,
            world,
            new GameProfile(new UUID(0, 90), "visitor"),
            new ItemInWorldManager(world));
        player.setPosition(0.5, 64.5, 2.5);
        PsiPlayerProperties.attach(player);
        return player;
    }

    private static void assertProgrammed(SpellDocument before, SpellDocument actual) {
        assertNotNull(actual);
        assertNotEquals(before.uuid(), actual.uuid(), "actual programming needs a fresh spell identity");
        NBTTagCompound expected = SpellDocumentCodec.write(before);
        expected.setLong(
            "uuidMost",
            actual.uuid()
                .getMostSignificantBits());
        expected.setLong(
            "uuidLeast",
            actual.uuid()
                .getLeastSignificantBits());
        assertEquals(
            expected,
            SpellDocumentCodec.write(actual),
            "root, entry and piece extensions survive programming");
    }

    private static NBTTagCompound document(TileProgrammer tile) {
        return SpellDocumentCodec.write(tile.getSpellForDrive());
    }

    private static NBTTagCompound saved(TileProgrammer tile) {
        NBTTagCompound tag = new NBTTagCompound();
        tile.writeToNBT(tag);
        return tag;
    }

    private static NBTTagCompound itemTag(ItemStack stack) {
        NBTTagCompound tag = new NBTTagCompound();
        stack.writeToNBT(tag);
        return tag;
    }

    /** This scenario's native packet evidence; no login/chunk-watcher broadcast assumptions. */
    private static void feedback(EmbeddedChannel channel, TileProgrammer tile, String sound, boolean snapshot,
        String chatKey) throws Exception {
        int sounds = 0;
        int snapshots = 0;
        int chats = 0;
        Object outgoing;
        while ((outgoing = channel.readOutbound()) != null) {
            Packet packet = assertInstanceOf(Packet.class, outgoing);
            if (packet instanceof S29PacketSoundEffect) {
                sounds++;
                assertNotNull(sound, "unexpected native sound packet");
                PacketBuffer wire = new PacketBuffer(Unpooled.buffer());
                try {
                    packet.writePacketData(wire);
                    assertEquals(sound, wire.readStringFromBuffer(256));
                    assertEquals(4, wire.readInt(), "sound x is block center, encoded in eighths");
                    assertEquals(516, wire.readInt(), "sound y is block center, encoded in eighths");
                    assertEquals(4, wire.readInt(), "sound z is block center, encoded in eighths");
                    assertEquals(0.5F, wire.readFloat());
                    assertEquals(63, wire.readUnsignedByte(), "pitch 1F is encoded as 63");
                    assertEquals(0, wire.readableBytes());
                } finally {
                    wire.release();
                }
            } else if (packet instanceof S35PacketUpdateTileEntity) {
                snapshots++;
                PacketBuffer wire = new PacketBuffer(Unpooled.buffer());
                try {
                    packet.writePacketData(wire);
                    assertEquals(0, wire.readInt());
                    assertEquals(64, wire.readShort());
                    assertEquals(0, wire.readInt());
                    assertEquals(0, wire.readUnsignedByte());
                    NBTTagCompound expected = saved(tile);
                    expected.setLong(
                        "editIdMost",
                        tile.getEditId()
                            .getMostSignificantBits());
                    expected.setLong(
                        "editIdLeast",
                        tile.getEditId()
                            .getLeastSignificantBits());
                    assertEquals(
                        expected,
                        wire.readNBTTagCompoundFromBuffer(),
                        "direct S35 includes current spell and lock");
                    assertEquals(0, wire.readableBytes());
                } finally {
                    wire.release();
                }
            } else if (packet instanceof S02PacketChat) {
                chats++;
                assertNotNull(chatKey, "unexpected native chat packet");
                ChatComponentTranslation message = assertInstanceOf(
                    ChatComponentTranslation.class,
                    ((S02PacketChat) packet).func_148915_c());
                assertEquals(chatKey, message.getKey());
                assertEquals(
                    EnumChatFormatting.RED,
                    message.getChatStyle()
                        .getColor());
            } else {
                fail(
                    "unexpected interaction packet " + packet.getClass()
                        .getName());
            }
        }
        assertEquals(sound == null ? 0 : 1, sounds, "one source-position sound for each server result");
        if (snapshot) assertTrue(snapshots > 0, "interaction must send the owner a direct native S35 snapshot");
        assertEquals(chatKey == null ? 0 : 1, chats);
    }

    private static SpellDocument debug(String name, UUID id) {
        SpellDocument spell = new SpellDocument(name, id);
        NBTTagCompound trick = new NBTTagCompound();
        trick.setString("key", "psi:trick_debug");
        NBTTagCompound params = new NBTTagCompound();
        params.setInteger("psi.spellparam.target", 4);
        trick.setTag("params", params);
        spell.put(4, 4, new PieceDocument(trick));
        NBTTagCompound number = new NBTTagCompound();
        number.setString("key", "psi:constant_number");
        number.setString("constantValue", "4");
        spell.put(5, 4, new PieceDocument(number));
        NBTTagCompound root = SpellDocumentCodec.write(spell);
        NBTTagCompound extension = new NBTTagCompound();
        extension.setInteger("marker", 17);
        root.setTag("addon:root", extension);
        NBTTagList entries = root.getTagList("spellList", 10);
        for (int i = 0; i < entries.tagCount(); i++) {
            NBTTagCompound entry = entries.getCompoundTagAt(i);
            entry.setString("addon:entry", "preserve " + i);
            entry.getCompoundTag("data")
                .setTag("addon:piece", extension.copy());
        }
        return SpellDocumentCodec.read(root);
    }

    private static SpellDocument unknown() {
        SpellDocument spell = new SpellDocument("unknown", new UUID(0, 99));
        NBTTagCompound data = new NBTTagCompound();
        data.setString("key", "addon:unknown");
        spell.put(0, 0, new PieceDocument(data));
        return spell;
    }
}
