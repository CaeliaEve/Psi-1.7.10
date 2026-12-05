package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.UUID;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.PlaySoundAtEntityEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;

import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import vazkii.psi.Psi;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.common.item.ItemSpellDrive;
import vazkii.psi.common.item.base.ModSpellItems;
import vazkii.psi.common.spell.PieceDocument;
import vazkii.psi.common.spell.SpellDocument;
import vazkii.psi.common.spell.SpellDocumentCodec;
import vazkii.psi.fixture.runtime.PlayerFixture;

/** Real registered items, native NBT, inventory insertion and entity drops. */
public final class LegacySpellItemScenarios {

    private static final UUID DRIVE_ID = UUID.fromString("01234567-89ab-cdef-0123-456789abcdef");
    private static final UUID BULLET_ID = UUID.fromString("fedcba98-7654-3210-fedc-ba9876543210");

    public static void run(String scenario, File directory) throws Exception {
        new Psi().preInit(new FMLPreInitializationEvent(new cpw.mods.fml.common.discovery.ASMDataTable(), directory));
        try {
            ModSpellItems.register();
            assertSame(
                ModSpellItems.SPELL_BULLET,
                cpw.mods.fml.common.registry.GameRegistry.findItem("psi", "spell_bullet"));
            assertSame(
                ModSpellItems.SPELL_DRIVE,
                cpw.mods.fml.common.registry.GameRegistry.findItem("psi", "spell_drive"));
            assertSame(
                ModSpellItems.SPELL_BULLET_PROJECTILE,
                cpw.mods.fml.common.registry.GameRegistry.findItem("psi", "spell_bullet_projectile"));
            assertSame(
                ModSpellItems.SPELL_BULLET_LOOP,
                cpw.mods.fml.common.registry.GameRegistry.findItem("psi", "spell_bullet_loop"));
            assertSame(
                ModSpellItems.SPELL_BULLET_CIRCLE,
                cpw.mods.fml.common.registry.GameRegistry.findItem("psi", "spell_bullet_circle"));
            assertSame(
                ModSpellItems.SPELL_BULLET_GRENADE,
                cpw.mods.fml.common.registry.GameRegistry.findItem("psi", "spell_bullet_grenade"));
            assertSame(
                ModSpellItems.SPELL_BULLET_CHARGE,
                cpw.mods.fml.common.registry.GameRegistry.findItem("psi", "spell_bullet_charge"));
            assertSame(
                ModSpellItems.SPELL_BULLET_MINE,
                cpw.mods.fml.common.registry.GameRegistry.findItem("psi", "spell_bullet_mine"));
            assertEquals(
                1.02D,
                ISpellAcceptor.acceptor(new ItemStack(ModSpellItems.SPELL_BULLET_PROJECTILE))
                    .getCostModifier(),
                0.0D);
            assertEquals(1.05D, ISpellAcceptor.acceptor(new ItemStack(ModSpellItems.SPELL_BULLET_GRENADE))
                .getCostModifier(), 0.0D);
            assertEquals(1.151D, ISpellAcceptor.acceptor(new ItemStack(ModSpellItems.SPELL_BULLET_CHARGE))
                .getCostModifier(), 0.0D);
            assertTrue(ISpellAcceptor.isContainer(new ItemStack(ModSpellItems.SPELL_BULLET_CIRCLE)));
            if (scenario.equals("spell-items-storage")) storage();
            else if (scenario.equals("spell-items-programming")) programming(directory);
            else if (scenario.equals("spell-items-clear")) clear(directory);
            else throw new IllegalArgumentException(scenario);
        } finally {
            net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
        }
    }

    private static void storage() throws Exception {
        ItemStack emptyDrive = new ItemStack(ModSpellItems.SPELL_DRIVE);
        ItemStack emptyBullet = new ItemStack(ModSpellItems.SPELL_BULLET);
        String driveName = emptyDrive.getDisplayName();
        String bulletName = emptyBullet.getDisplayName();
        assertNull(ItemSpellDrive.getSpell(emptyDrive));
        assertNull(
            ISpellAcceptor.acceptor(emptyBullet)
                .getSpell());
        assertFalse(emptyDrive.hasTagCompound());
        assertFalse(emptyBullet.hasTagCompound());
        assertFalse(ISpellAcceptor.isAcceptor(emptyDrive));
        assertTrue(ISpellAcceptor.isContainer(emptyBullet));
        assertEquals(
            1.0,
            ISpellAcceptor.acceptor(emptyBullet)
                .getCostModifier());
        assertFalse(
            ISpellAcceptor.acceptor(emptyBullet)
                .isCADOnlyContainer());
        assertEquals(EnumRarity.common, emptyDrive.getRarity());
        assertEquals(EnumRarity.common, emptyBullet.getRarity());
        assertEquals(1, emptyDrive.getMaxStackSize());
        assertEquals(16, emptyBullet.getMaxStackSize());

        SpellDocument driveSpell = document("Drive Spell", DRIVE_ID, "fixture:drive", 31);
        SpellDocument bulletSpell = document("Bullet Spell", BULLET_ID, "fixture:bullet", 47);
        ItemSpellDrive.setSpell(emptyDrive, driveSpell);
        ISpellAcceptor.acceptor(emptyBullet)
            .setSpell(null, bulletSpell);
        driveSpell.put(1, 2, new PieceDocument(piece("fixture:mutated", 2)));
        assertStored(emptyDrive, "Drive Spell", DRIVE_ID, "fixture:drive", 31);
        assertStored(emptyBullet, "Bullet Spell", BULLET_ID, "fixture:bullet", 47);
        assertEquals(EnumRarity.rare, emptyDrive.getRarity());
        assertEquals(EnumRarity.rare, emptyBullet.getRarity());
        assertNotEquals(driveName, emptyDrive.getDisplayName());
        assertNotEquals(bulletName, emptyBullet.getDisplayName());
        assertTrue(
            emptyDrive.getDisplayName()
                .contains(EnumChatFormatting.GREEN + "Drive Spell"));
        assertEquals("Bullet Spell", emptyBullet.getDisplayName());

        ItemStack restoredDrive = nativeRoundTrip(emptyDrive);
        ItemStack restoredBullet = nativeRoundTrip(emptyBullet);
        assertStored(restoredDrive, "Drive Spell", DRIVE_ID, "fixture:drive", 31);
        assertStored(restoredBullet, "Bullet Spell", BULLET_ID, "fixture:bullet", 47);

        SpellDocument extracted = ItemSpellDrive.getSpell(restoredDrive);
        extracted.put(1, 2, new PieceDocument(piece("fixture:read-mutated", 3)));
        assertStored(restoredDrive, "Drive Spell", DRIVE_ID, "fixture:drive", 31);
        ItemStack copy = restoredBullet.copy();
        copy.getTagCompound()
            .getCompoundTag("spell")
            .getCompoundTag("externalRoot")
            .setInteger("marker", 99);
        assertStored(restoredBullet, "Bullet Spell", BULLET_ID, "fixture:bullet", 47);

        NBTTagCompound before = (NBTTagCompound) restoredDrive.getTagCompound()
            .copy();
        assertThrows(IllegalArgumentException.class, () -> ItemSpellDrive.setSpell(restoredDrive, invalidDocument()));
        assertEquals(before, restoredDrive.getTagCompound());

        ItemStack wrongType = new ItemStack(ModSpellItems.SPELL_DRIVE);
        wrongType.setTagCompound(new NBTTagCompound());
        wrongType.getTagCompound()
            .setString("spell", "wrong type");
        IllegalArgumentException failure = assertThrows(
            IllegalArgumentException.class,
            () -> ItemSpellDrive.getSpell(wrongType));
        assertTrue(
            failure.getMessage()
                .contains("spell"),
            failure.getMessage());
    }

    private static void programming(File directory) {
        World world = PlayerFixture.world(directory);
        EntityPlayer player = PlayerFixture.player(world, "programmer");
        SpellDocument oldSpell = document("Old Spell", DRIVE_ID, "fixture:old", 53);
        SpellDocument newSpell = document("New Spell", BULLET_ID, "fixture:new", 59);

        ItemStack emptyInventory = programmedStack(3, oldSpell, 71);
        ISpellAcceptor.acceptor(emptyInventory)
            .setSpell(player, newSpell);
        assertEquals(2, emptyInventory.stackSize);
        assertStored(emptyInventory, "Old Spell", DRIVE_ID, "fixture:old", 53);
        assertEquals(
            71,
            emptyInventory.getTagCompound()
                .getInteger("addon"));
        ItemStack inserted = onlyBullet(player);
        assertNotNull(inserted);
        assertEquals(1, inserted.stackSize);
        assertStored(inserted, "New Spell", BULLET_ID, "fixture:new", 59);
        assertEquals(
            71,
            inserted.getTagCompound()
                .getInteger("addon"));
        assertEquals(3, emptyInventory.stackSize + inserted.stackSize);

        clearInventory(player);
        fillInventory(player);
        ItemTossProbe toss = new ItemTossProbe();
        MinecraftForge.EVENT_BUS.register(toss);
        ItemStack fullInventory = programmedStack(3, oldSpell, 73);
        try {
            ISpellAcceptor.acceptor(fullInventory)
                .setSpell(player, newSpell);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(toss);
        }
        assertEquals(2, fullInventory.stackSize);
        assertStored(fullInventory, "Old Spell", DRIVE_ID, "fixture:old", 53);
        assertEquals(
            73,
            fullInventory.getTagCompound()
                .getInteger("addon"));
        assertNotNull(toss.dropped);
        ItemStack dropped = toss.dropped.getEntityItem();
        assertEquals(1, dropped.stackSize);
        assertStored(dropped, "New Spell", BULLET_ID, "fixture:new", 59);
        assertEquals(
            73,
            dropped.getTagCompound()
                .getInteger("addon"));
        assertEquals(3, fullInventory.stackSize + dropped.stackSize);

        clearInventory(player);
        ItemStack single = programmedStack(1, oldSpell, 79);
        ISpellAcceptor.acceptor(single)
            .setSpell(player, newSpell);
        assertEquals(1, single.stackSize);
        assertStored(single, "New Spell", BULLET_ID, "fixture:new", 59);
        assertEquals(
            79,
            single.getTagCompound()
                .getInteger("addon"));
        assertNull(onlyBullet(player));

        ItemStack failure = programmedStack(3, oldSpell, 83);
        NBTTagCompound before = (NBTTagCompound) failure.getTagCompound()
            .copy();
        assertThrows(
            IllegalArgumentException.class,
            () -> ISpellAcceptor.acceptor(failure)
                .setSpell(player, invalidDocument()));
        assertEquals(3, failure.stackSize);
        assertEquals(before, failure.getTagCompound());
        assertNull(onlyBullet(player));
    }

    private static void clear(File directory) {
        World world = PlayerFixture.world(directory);
        EntityPlayer player = PlayerFixture.player(world, "clearer");
        PlaySoundProbe sound = new PlaySoundProbe();
        MinecraftForge.EVENT_BUS.register(sound);
        try {
            for (ItemStack stack : new ItemStack[] {
                programmedStack(1, document("Stored Spell", DRIVE_ID, "fixture:clear", 89), 97), driveStack(97) }) {
                world.isRemote = false;
                player.setSneaking(false);
                assertSame(
                    stack,
                    stack.getItem()
                        .onItemRightClick(stack, world, player));
                assertNotNull(ItemSpellDrive.getSpell(stack));
                assertEquals(
                    97,
                    stack.getTagCompound()
                        .getInteger("addon"));
                player.setSneaking(true);
                int beforeServerSound = sound.count;
                assertSame(
                    stack,
                    stack.getItem()
                        .onItemRightClick(stack, world, player));
                assertEquals(beforeServerSound + 1, sound.count);
                assertEquals("psi:compile_error", sound.name);
                assertEquals(0.5F, sound.volume);
                assertEquals(1.0F, sound.pitch);
                assertNull(ItemSpellDrive.getSpell(stack));
                assertEquals(
                    97,
                    stack.getTagCompound()
                        .getInteger("addon"));
                assertSame(
                    stack,
                    stack.getItem()
                        .onItemRightClick(stack, world, player));
                assertEquals(beforeServerSound + 1, sound.count);
                assertNull(ItemSpellDrive.getSpell(stack));
                assertEquals(
                    97,
                    stack.getTagCompound()
                        .getInteger("addon"));

                ItemStack clientStack = stack.getItem() == ModSpellItems.SPELL_BULLET
                    ? programmedStack(1, document("Stored Spell", DRIVE_ID, "fixture:clear", 89), 97)
                    : driveStack(97);
                world.isRemote = true;
                player.isSwingInProgress = false;
                player.swingProgressInt = 0;
                int beforeClientSound = sound.count;
                assertSame(
                    clientStack,
                    clientStack.getItem()
                        .onItemRightClick(clientStack, world, player));
                assertTrue(player.isSwingInProgress, "client-side clearing should swing the held item");
                assertEquals(beforeClientSound, sound.count, "client-side clearing should not play the sound");
                assertNull(ItemSpellDrive.getSpell(clientStack));
                assertEquals(
                    97,
                    clientStack.getTagCompound()
                        .getInteger("addon"));
            }
        } finally {
            world.isRemote = false;
            MinecraftForge.EVENT_BUS.unregister(sound);
        }
    }

    private static ItemStack driveStack(int addon) {
        ItemStack stack = new ItemStack(ModSpellItems.SPELL_DRIVE);
        stack.setTagCompound(new NBTTagCompound());
        stack.getTagCompound()
            .setInteger("addon", addon);
        ItemSpellDrive.setSpell(stack, document("Stored Spell", DRIVE_ID, "fixture:clear", 89));
        return stack;
    }

    private static ItemStack programmedStack(int size, SpellDocument spell, int addon) {
        ItemStack stack = new ItemStack(ModSpellItems.SPELL_BULLET, size);
        stack.setTagCompound(new NBTTagCompound());
        stack.getTagCompound()
            .setInteger("addon", addon);
        ItemSpellDrive.setSpell(stack, spell);
        return stack;
    }

    private static SpellDocument document(String name, UUID id, String key, int marker) {
        NBTTagCompound root = new NBTTagCompound();
        root.setBoolean("validSpell", true);
        root.setString("spellName", name);
        root.setLong("uuidMost", id.getMostSignificantBits());
        root.setLong("uuidLeast", id.getLeastSignificantBits());
        root.setTag("modsRequired", new NBTTagList());
        NBTTagCompound extension = new NBTTagCompound();
        extension.setInteger("marker", marker);
        root.setTag("externalRoot", extension);
        NBTTagCompound entry = new NBTTagCompound();
        entry.setInteger("x", 1);
        entry.setInteger("y", 2);
        entry.setTag("data", piece(key, 4));
        NBTTagList list = new NBTTagList();
        list.appendTag(entry);
        root.setTag("spellList", list);
        return SpellDocumentCodec.read(root);
    }

    private static SpellDocument invalidDocument() {
        SpellDocument spell = new SpellDocument("Invalid", DRIVE_ID);
        spell.put(0, 0, new PieceDocument(piece("fixture:invalid", 5)));
        return spell;
    }

    private static NBTTagCompound piece(String key, int direction) {
        NBTTagCompound data = new NBTTagCompound();
        data.setString("key", key);
        NBTTagCompound params = new NBTTagCompound();
        params.setInteger("_target", direction);
        data.setTag("params", params);
        return data;
    }

    private static ItemStack nativeRoundTrip(ItemStack stack) throws Exception {
        NBTTagCompound serialized = new NBTTagCompound();
        stack.writeToNBT(serialized);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        CompressedStreamTools.writeCompressed(serialized, bytes);
        return ItemStack
            .loadItemStackFromNBT(CompressedStreamTools.readCompressed(new ByteArrayInputStream(bytes.toByteArray())));
    }

    private static void assertStored(ItemStack stack, String name, UUID id, String key, int marker) {
        SpellDocument spell = ItemSpellDrive.getSpell(stack);
        assertNotNull(spell);
        assertEquals(name, spell.name());
        assertEquals(id, spell.uuid());
        assertEquals(
            key,
            spell.get(1, 2)
                .data()
                .getString("key"));
        assertEquals(
            marker,
            SpellDocumentCodec.write(spell)
                .getCompoundTag("externalRoot")
                .getInteger("marker"));
    }

    private static ItemStack onlyBullet(EntityPlayer player) {
        ItemStack found = null;
        for (ItemStack stack : player.inventory.mainInventory) {
            if (stack == null || stack.getItem() != ModSpellItems.SPELL_BULLET) continue;
            assertNull(found, "expected exactly one programmed bullet stack");
            found = stack;
        }
        return found;
    }

    private static void clearInventory(EntityPlayer player) {
        for (int i = 0; i < player.inventory.mainInventory.length; i++) {
            player.inventory.mainInventory[i] = null;
        }
    }

    private static void fillInventory(EntityPlayer player) {
        for (int i = 0; i < player.inventory.mainInventory.length; i++) {
            player.inventory.mainInventory[i] = new ItemStack(Blocks.stone, 64);
        }
    }

    public static final class ItemTossProbe {

        EntityItem dropped;

        @SubscribeEvent
        public void onToss(ItemTossEvent event) {
            assertNull(dropped, "expected one dropped programmed bullet");
            dropped = event.entityItem;
        }
    }

    public static final class PlaySoundProbe {

        int count;
        String name;
        float volume;
        float pitch;

        @SubscribeEvent
        public void onSound(PlaySoundAtEntityEvent event) {
            count++;
            name = event.name;
            volume = event.volume;
            pitch = event.pitch;
        }
    }
}
