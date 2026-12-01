package vazkii.psi.client.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.item.ItemExosuitController;
import vazkii.psi.common.item.armor.ItemPsimetalExosuitBoots;
import vazkii.psi.common.item.armor.ItemPsimetalExosuitHelmet;
import vazkii.psi.common.item.tool.ItemPsimetalAxe;
import vazkii.psi.common.item.tool.ItemPsimetalPickaxe;
import vazkii.psi.common.item.tool.ItemPsimetalShovel;
import vazkii.psi.common.item.tool.ItemPsimetalSword;

class GuiSocketSelectTest {

    @Test
    void sectorsStartAtTwelveAndRunClockwiseWithADeadZoneAndOuterLimit() {
        assertEquals(0, SocketSelectLayout.sectorIndex(0, -30, 20, 40, 4));
        assertEquals(1, SocketSelectLayout.sectorIndex(30, 0, 20, 40, 4));
        assertEquals(2, SocketSelectLayout.sectorIndex(0, 30, 20, 40, 4));
        assertEquals(3, SocketSelectLayout.sectorIndex(-30, 0, 20, 40, 4));
        assertEquals(0, SocketSelectLayout.sectorIndex(-20, -21, 20, 40, 4));
        assertEquals(3, SocketSelectLayout.sectorIndex(-21, -20, 20, 40, 4));
        assertEquals(11, SocketSelectLayout.sectorIndex(-15, -26, 20, 40, 12));
        assertEquals(0, SocketSelectLayout.sectorIndex(0, 40, 20, 40, 1));
        assertEquals(-1, SocketSelectLayout.sectorIndex(0, -19, 20, 40, 4));
        assertEquals(-1, SocketSelectLayout.sectorIndex(0, -41, 20, 40, 4));
        assertEquals(-1, SocketSelectLayout.sectorIndex(0, -30, 20, 40, 0));
    }

    @Test
    void cadListsAvailableSocketsIncludingEmptySocketsAndCreativeCapacity() {
        assertEquals(Arrays.asList(0, 1, 2, 3), cadSlots(4));
        assertEquals(Collections.emptyList(), cadSlots(0));
        List<Integer> creativeSlots = cadSlots(-1);
        assertEquals(ISocketable.MAX_ASSEMBLER_SLOTS, creativeSlots.size());
        assertEquals(ISocketable.MAX_ASSEMBLER_SLOTS - 1, creativeSlots.get(creativeSlots.size() - 1).intValue());
    }

    @Test
    void controllerResolvesItsSelectedArmorPieceInVanillaInventoryOrder() {
        ItemStack controller = new ItemStack(new ItemExosuitController());
        ItemStack helmet = new ItemStack(new ItemPsimetalExosuitHelmet(ItemArmor.ArmorMaterial.IRON, 0));
        ItemStack boots = new ItemStack(new ItemPsimetalExosuitBoots(ItemArmor.ArmorMaterial.IRON, 0));
        ISocketable.socketable(helmet).setSelectedSlot(2);
        ISocketable.socketable(boots).setSelectedSlot(1);
        ItemStack[] armor = { boots, null, null, helmet };

        ISocketable helmetMagazine = SocketSelectLayout.magazine(controller, armor, 0);
        ISocketable bootsMagazine = SocketSelectLayout.magazine(controller, armor, 3);
        assertEquals(2, helmetMagazine.getSelectedSlot());
        assertEquals(1, bootsMagazine.getSelectedSlot());
        assertEquals(Arrays.asList(0, 1, 2), SocketSelectLayout.availableSlots(helmetMagazine));
        assertEquals(Arrays.asList(0, 1, 2), SocketSelectLayout.availableSlots(bootsMagazine));
        assertEquals(Collections.emptyList(), SocketSelectLayout.availableSlots(SocketSelectLayout.magazine(controller, armor, 1)));
        assertEquals(Collections.emptyList(), SocketSelectLayout.availableSlots(SocketSelectLayout.magazine(controller, armor, 4)));
    }

    @Test
    void allFourPsimetalToolsCanSelectFromThreeSockets() {
        Item.ToolMaterial material = Item.ToolMaterial.IRON;
        for (Item tool : new Item[] { new ItemPsimetalPickaxe(material), new ItemPsimetalAxe(material),
            new ItemPsimetalShovel(material), new ItemPsimetalSword(material) }) {
            ItemStack stack = new ItemStack(tool);
            ISocketable magazine = SocketSelectLayout.magazine(stack, new ItemStack[4], 0);
            assertEquals(Arrays.asList(0, 1, 2), SocketSelectLayout.availableSlots(magazine));
            magazine.setSelectedSlot(2);
            assertEquals(2, SocketSelectLayout.magazine(stack, new ItemStack[4], 0).getSelectedSlot());
        }
    }

    private static List<Integer> cadSlots(int capacity) {
        ItemStack cad = new ItemStack(new TestCAD(capacity));
        return SocketSelectLayout.availableSlots(SocketSelectLayout.magazine(cad, new ItemStack[4], 0));
    }

    private static final class TestCAD extends Item implements ICAD {

        private final int capacity;

        private TestCAD(int capacity) {
            this.capacity = capacity;
        }

        @Override
        public int getStatValue(ItemStack stack, EnumCADStat stat) {
            if (stat != EnumCADStat.SOCKETS) throw new UnsupportedOperationException();
            return capacity;
        }

        @Override public void setCADComponent(ItemStack cad, ItemStack component) { throw new UnsupportedOperationException(); }
        @Override public ItemStack getComponentInSlot(ItemStack cad, EnumCADComponent slot) { throw new UnsupportedOperationException(); }
        @Override public int getStoredPsi(ItemStack cad) { throw new UnsupportedOperationException(); }
        @Override public void regenPsi(ItemStack cad, int psi) { throw new UnsupportedOperationException(); }
        @Override public int consumePsi(ItemStack cad, int psi) { throw new UnsupportedOperationException(); }
        @Override public int getTime(ItemStack stack) { throw new UnsupportedOperationException(); }
        @Override public void incrementTime(ItemStack stack) { throw new UnsupportedOperationException(); }
        @Override public int getMemorySize(ItemStack stack) { throw new UnsupportedOperationException(); }
        @Override public void setStoredVector(ItemStack stack, int memorySlot, Vector3 value) { throw new UnsupportedOperationException(); }
        @Override public Vector3 getStoredVector(ItemStack stack, int memorySlot) { throw new UnsupportedOperationException(); }
    }
}
