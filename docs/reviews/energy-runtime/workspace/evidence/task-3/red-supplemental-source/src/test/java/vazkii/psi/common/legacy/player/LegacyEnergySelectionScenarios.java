package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.DataInputStream;
import java.io.File;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import vazkii.psi.api.PsiAPI;

public final class LegacyEnergySelectionScenarios {

    public static void run(String scenario, File directory) throws Exception {
        new vazkii.psi.Psi().preInit(
            new cpw.mods.fml.common.event.FMLPreInitializationEvent(
                new cpw.mods.fml.common.discovery.ASMDataTable(),
                directory));
        EntityPlayer player = LegacyPlayerFixture.player(LegacyPlayerFixture.world(directory), "selection");
        // Ensures the new API executes fresh downgraded production under the official fixture loader.
        try (DataInputStream stream = new DataInputStream(PsiAPI.class.getResourceAsStream("PsiAPI.class"))) {
            assertEquals(0xCAFEBABE, stream.readInt());
            stream.readUnsignedShort();
            assertEquals(52, stream.readUnsignedShort());
        }
        assertTrue(
            PsiAPI.class.getProtectionDomain()
                .getCodeSource()
                .getLocation()
                .toString()
                .contains("downgradeMainClasses/main"));
        ItemStack cad = LegacyCADItemScenarios.cad();
        if (scenario.equals("energy-selection-unique")) {
            // Catches hand-only scans, missed armor slots, copying the stack, or query-time NBT writes.
            player.inventory.mainInventory[17] = cad;
            assertSame(cad, PsiAPI.getPlayerCAD(player));
            assertEquals(17, PsiAPI.getPlayerCADSlot(player));
            NBTTagCompound before = (NBTTagCompound) cad.getTagCompound()
                .copy();
            int count = cad.stackSize;
            assertSame(cad, PsiAPI.getPlayerCAD(player));
            assertEquals(before, cad.getTagCompound());
            assertEquals(count, cad.stackSize);
            player.inventory.mainInventory[17] = null;
            player.inventory.armorInventory[3] = cad;
            assertSame(cad, PsiAPI.getPlayerCAD(player));
            assertEquals(39, PsiAPI.getPlayerCADSlot(player));
            assertEquals(before, cad.getTagCompound());
            assertEquals(count, cad.stackSize);
        } else if (scenario.equals("energy-selection-duplicates")) {
            // Catches accepting two CAD slots, including aliasing the same object in both slots.
            player.inventory.mainInventory[17] = cad;
            ItemStack second = LegacyCADItemScenarios.cad();
            player.inventory.armorInventory[0] = second;
            assertNull(PsiAPI.getPlayerCAD(player));
            assertEquals(-1, PsiAPI.getPlayerCADSlot(player));
            player.inventory.armorInventory[0] = cad;
            assertNull(PsiAPI.getPlayerCAD(player));
            assertEquals(-1, PsiAPI.getPlayerCADSlot(player));
            player.inventory.armorInventory[0] = null;
            assertSame(cad, PsiAPI.getPlayerCAD(player));
            assertEquals(17, PsiAPI.getPlayerCADSlot(player));
        } else if (scenario.equals("energy-selection-empty")) {
            // Catches counting ordinary items or nonpositive CAD stacks, and null-player crashes.
            assertNull(PsiAPI.getPlayerCAD(null));
            assertEquals(-1, PsiAPI.getPlayerCADSlot(null));
            player.inventory.mainInventory[0] = LegacyCADItemScenarios.component("cad_battery_basic");
            ItemStack zero = LegacyCADItemScenarios.cad();
            zero.stackSize = 0;
            ItemStack negative = LegacyCADItemScenarios.cad();
            negative.stackSize = -1;
            player.inventory.mainInventory[1] = zero;
            player.inventory.armorInventory[2] = negative;
            assertNull(PsiAPI.getPlayerCAD(player));
            assertEquals(-1, PsiAPI.getPlayerCADSlot(player));
            player.inventory.mainInventory[17] = cad;
            assertSame(cad, PsiAPI.getPlayerCAD(player));
            assertEquals(17, PsiAPI.getPlayerCADSlot(player));
            assertEquals(0, zero.stackSize);
            assertEquals(-1, negative.stackSize);
        } else throw new IllegalArgumentException(scenario);
        System.out.println(
            "ENERGY_SELECTION_EVIDENCE scenario=" + scenario
                + " major=52 source="
                + PsiAPI.class.getProtectionDomain()
                    .getCodeSource()
                    .getLocation());
    }
}
