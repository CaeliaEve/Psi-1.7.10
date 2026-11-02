package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import vazkii.psi.Psi;
import vazkii.psi.api.cad.CADStatEvent;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.ItemSpellDrive;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.item.base.ModCADItem;
import vazkii.psi.common.item.base.ModSpellItems;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.spell.CompiledSpell;
import vazkii.psi.common.spell.SpellCompiler;
import vazkii.psi.common.spell.base.BasicSpellPieces;

/** Native ItemStack/NBT scenarios for CAD magazine persistence and live capacity. */
public final class LegacyCADMagazineScenarios {

    private static final Item CAD_ONLY_CONTAINER = new CADOnlyContainerItem();

    public static void run(String scenario, File directory) throws Exception {
        new Psi().preInit(new FMLPreInitializationEvent(new cpw.mods.fml.common.discovery.ASMDataTable(), directory));
        assertSame(ModCADItem.CAD, cpw.mods.fml.common.registry.GameRegistry.findItem("psi", "cad"));
        assertSame(
            ModSpellItems.SPELL_BULLET,
            cpw.mods.fml.common.registry.GameRegistry.findItem("psi", "spell_bullet"));
        try {
            if (scenario.equals("cad-magazine-round-trip")) roundTrip();
            else if (scenario.equals("cad-magazine-capacity")) capacity();
            else if (scenario.equals("cad-magazine-selection")) selection();
            else throw new IllegalArgumentException(scenario);
        } finally {
            net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
        }
    }

    private static void roundTrip() throws Exception {
        ItemStack cad = cadWithSocket("cad_socket_basic");
        ICAD cadApi = (ICAD) cad.getItem();
        cadApi.incrementTime(cad);
        cad.getTagCompound()
            .setString("addon", "kept");

        ItemStack input = bullet(basicSpell(), 17);
        assertTrue(ISocketable.isSocketable(cad));
        ISocketable magazine = ISocketable.socketable(cad);
        magazine.setBulletInSocket(2, input);
        magazine.setSelectedSlot(2);

        input.getTagCompound()
            .setInteger("addon", 99);
        ItemStack extracted = magazine.getBulletInSocket(2);
        assertEquals(
            17,
            extracted.getTagCompound()
                .getInteger("addon"));
        extracted.getTagCompound()
            .setInteger("addon", 101);
        assertEquals(
            17,
            magazine.getBulletInSocket(2)
                .getTagCompound()
                .getInteger("addon"));

        ItemStack loaded = nativeRoundTrip(cad);
        ISocketable loadedMagazine = ISocketable.socketable(loaded);
        assertEquals(2, loadedMagazine.getSelectedSlot());
        assertEquals(1, ((ICAD) loaded.getItem()).getTime(loaded));
        assertEquals(
            "kept",
            loaded.getTagCompound()
                .getString("addon"));
        assertSame(
            ModCADComponents.get("cad_socket_basic"),
            ((ICAD) loaded.getItem()).getComponentInSlot(loaded, EnumCADComponent.SOCKET)
                .getItem());

        List<String> output = new ArrayList<>();
        SpellDocument stored = ISpellAcceptor.acceptor(loadedMagazine.getSelectedBullet())
            .getSpell();
        CompiledSpell compiled = new SpellCompiler(BasicSpellPieces.registry()).compile(stored);
        compiled.execute(output::add);
        assertEquals(Collections.singletonList("4.0"), output);

        ItemStack copiedCad = loaded.copy();
        ISocketable.socketable(copiedCad)
            .setSelectedSlot(0);
        ISocketable.socketable(copiedCad)
            .getBulletInSocket(2)
            .getTagCompound()
            .setInteger("addon", 211);
        assertEquals(2, loadedMagazine.getSelectedSlot());
        assertEquals(
            17,
            loadedMagazine.getBulletInSocket(2)
                .getTagCompound()
                .getInteger("addon"));
    }

    private static void capacity() {
        ItemStack empty = ItemCAD.makeCAD();
        ISocketable emptyMagazine = ISocketable.socketable(empty);
        assertEquals(-1, emptyMagazine.getLastSlot());
        assertFalse(emptyMagazine.isSocketSlotAvailable(0));
        assertNull(emptyMagazine.getBulletInSocket(0));
        assertFalse(empty.hasTagCompound());

        ItemStack cad = cadWithSocket("cad_socket_basic");
        ISocketable magazine = ISocketable.socketable(cad);
        assertEquals(3, magazine.getLastSlot());
        assertTrue(magazine.isSocketSlotAvailable(3));
        assertFalse(magazine.isSocketSlotAvailable(4));
        ((ICAD) cad.getItem()).setCADComponent(cad, component("cad_socket_huge"));
        assertEquals(11, magazine.getLastSlot());
        magazine.setBulletInSocket(11, bullet(null, 41));
        ((ICAD) cad.getItem()).setCADComponent(cad, component("cad_socket_basic"));
        assertNull(magazine.getBulletInSocket(11));
        magazine.setBulletInSocket(0, bullet(null, 43));
        ((ICAD) cad.getItem()).setCADComponent(cad, component("cad_socket_huge"));
        assertEquals(
            41,
            magazine.getBulletInSocket(11)
                .getTagCompound()
                .getInteger("addon"));
        assertEquals(
            43,
            magazine.getBulletInSocket(0)
                .getTagCompound()
                .getInteger("addon"));

        SocketOverride override = new SocketOverride();
        MinecraftForge.EVENT_BUS.register(override);
        try {
            override.value = 0;
            NBTTagCompound before = (NBTTagCompound) cad.getTagCompound()
                .copy();
            magazine.setBulletInSocket(0, bullet(null, 47));
            assertEquals(before, cad.getTagCompound());
            assertEquals(-1, magazine.getLastSlot());

            override.value = -1;
            assertEquals(11, magazine.getLastSlot());
            assertTrue(magazine.isSocketSlotAvailable(11));
            assertFalse(magazine.isSocketSlotAvailable(12));

            override.value = 13;
            assertEquals(11, magazine.getLastSlot());
            assertTrue(magazine.isSocketSlotAvailable(11));

            override.value = -2;
            assertEquals(-3, magazine.getLastSlot());
            assertFalse(magazine.isSocketSlotAvailable(0));
            assertFalse(magazine.isSocketSlotAvailable(-1));
        } finally {
            MinecraftForge.EVENT_BUS.unregister(override);
        }
    }

    private static void selection() {
        ItemStack cad = cadWithSocket("cad_socket_basic");
        ISocketable magazine = ISocketable.socketable(cad);
        assertEquals(0, magazine.getSelectedSlot());
        magazine.setSelectedSlot(-7);
        assertEquals(-7, magazine.getSelectedSlot());
        assertNull(magazine.getSelectedBullet());
        magazine.setSelectedSlot(19);
        assertEquals(19, magazine.getSelectedSlot());
        assertNull(magazine.getSelectedBullet());

        ItemStack manual = bullet(null, 53);
        cad.getTagCompound()
            .setInteger("selectedSlot", 3);
        cad.getTagCompound()
            .setTag("bullet3", manual.writeToNBT(new NBTTagCompound()));
        assertEquals(
            53,
            magazine.getSelectedBullet()
                .getTagCompound()
                .getInteger("addon"));

        ItemStack emptyBullet = new ItemStack(ModSpellItems.SPELL_BULLET);
        assertTrue(magazine.isItemValid(0, emptyBullet));
        assertFalse(magazine.isItemValid(0, new ItemStack(ModSpellItems.SPELL_DRIVE)));
        assertFalse(magazine.isItemValid(0, component("cad_battery_basic")));
        assertFalse(magazine.isItemValid(4, emptyBullet));
        assertTrue(magazine.isItemValid(0, new ItemStack(CAD_ONLY_CONTAINER)));

        ItemStack drive = new ItemStack(ModSpellItems.SPELL_DRIVE);
        drive.setTagCompound(new NBTTagCompound());
        drive.getTagCompound()
            .setInteger("addon", 61);
        magazine.setBulletInSocket(0, drive);
        magazine.setBulletInSocket(1, bullet(null, 67));
        assertSame(
            ModSpellItems.SPELL_DRIVE,
            magazine.getBulletInSocket(0)
                .getItem());
        magazine.setBulletInSocket(0, null);
        assertNull(magazine.getBulletInSocket(0));
        assertEquals(
            67,
            magazine.getBulletInSocket(1)
                .getTagCompound()
                .getInteger("addon"));

        assertFalse(ISocketable.isSocketable(null));
        assertFalse(ISocketable.isSocketable(new ItemStack(ModSpellItems.SPELL_BULLET)));
        assertThrows(IllegalArgumentException.class, () -> ISocketable.socketable(null));
        ItemStack zeroCad = new ItemStack(ModCADItem.CAD);
        zeroCad.stackSize = 0;
        assertFalse(ISocketable.isSocketable(zeroCad));
        assertThrows(IllegalArgumentException.class, () -> ISocketable.socketable(zeroCad));
    }

    private static ItemStack cadWithSocket(String socket) {
        return ItemCAD.makeCAD(component("cad_assembly_iron"), component("cad_battery_basic"), component(socket));
    }

    private static ItemStack component(String id) {
        return new ItemStack(ModCADComponents.get(id));
    }

    private static ItemStack bullet(SpellDocument spell, int addon) {
        ItemStack bullet = new ItemStack(ModSpellItems.SPELL_BULLET);
        bullet.setTagCompound(new NBTTagCompound());
        bullet.getTagCompound()
            .setInteger("addon", addon);
        if (spell != null) ItemSpellDrive.setSpell(bullet, spell);
        return bullet;
    }

    private static SpellDocument basicSpell() {
        SpellDocument spell = new SpellDocument("Magazine Spell", new UUID(0, 2));
        spell.put(4, 4, piece("psi:trick_debug", "_target", 4, "_number", 0));
        spell.put(5, 4, piece("psi:operator_sum", "_number1", 1, "_number2", 4, "_number3", 0));
        spell.put(5, 3, number("1.5"));
        spell.put(6, 4, number("2.5"));
        return spell;
    }

    private static PieceDocument number(String value) {
        NBTTagCompound data = piece("psi:constant_number").data();
        data.setString("constantValue", value);
        return new PieceDocument(data);
    }

    private static PieceDocument piece(String id, Object... parameters) {
        NBTTagCompound data = new NBTTagCompound();
        data.setString("key", id);
        NBTTagCompound params = new NBTTagCompound();
        for (int i = 0; i < parameters.length; i += 2) {
            params.setInteger((String) parameters[i], (Integer) parameters[i + 1]);
        }
        data.setTag("params", params);
        return new PieceDocument(data);
    }

    private static ItemStack nativeRoundTrip(ItemStack stack) throws Exception {
        NBTTagCompound serialized = stack.writeToNBT(new NBTTagCompound());
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        CompressedStreamTools.writeCompressed(serialized, bytes);
        return ItemStack
            .loadItemStackFromNBT(CompressedStreamTools.readCompressed(new ByteArrayInputStream(bytes.toByteArray())));
    }

    public static final class SocketOverride {

        int value;

        @SubscribeEvent
        public void onStat(CADStatEvent event) {
            if (event.getStat() == EnumCADStat.SOCKETS) event.setStatValue(value);
        }
    }

    private static final class CADOnlyContainerItem extends Item implements ISpellAcceptor.Provider {

        @Override
        public ISpellAcceptor getSpellAcceptor(ItemStack stack) {
            return new ISpellAcceptor() {

                @Override
                public void setSpell(EntityPlayer player, SpellDocument spell) {}

                @Override
                public SpellDocument getSpell() {
                    return null;
                }

                @Override
                public boolean castableFromSocket() {
                    return true;
                }

                @Override
                public boolean isCADOnlyContainer() {
                    return true;
                }
            };
        }
    }
}
