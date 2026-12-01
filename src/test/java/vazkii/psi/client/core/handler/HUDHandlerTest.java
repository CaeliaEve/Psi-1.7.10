package vazkii.psi.client.core.handler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.ItemExosuitController;
import vazkii.psi.common.item.ItemFlashRing;
import vazkii.psi.common.item.armor.ItemPsimetalExosuitBoots;

class HUDHandlerTest {

    @Test
    void contextualHudHidesOnlyAtFullPsiWithNoActivityOrPsiItemHeld() {
        assertFalse(HUDHandler.shouldShow(true, 5000, 5000, false, false, false, 0, false));
        assertTrue(HUDHandler.shouldShow(false, 5000, 5000, false, false, false, 0, false));
        assertTrue(HUDHandler.shouldShow(true, 4999, 5000, false, false, false, 0, false));
        assertTrue(HUDHandler.shouldShow(true, 5000, 5000, true, false, false, 0, false));
        assertTrue(HUDHandler.shouldShow(true, 5000, 5000, false, true, false, 0, false));
        assertTrue(HUDHandler.shouldShow(true, 5000, 5000, false, false, true, 0, false));
        assertTrue(HUDHandler.shouldShow(true, 5000, 5000, false, false, false, 1, false));
        assertTrue(HUDHandler.shouldShow(true, 5000, 5000, false, false, false, 0, true));
    }

    @Test
    void heldItemCheckIncludesAllPsiItemsAndExcludesEmptyOrVanillaStacks() {
        assertTrue(HUDHandler.isPsiHeld(new ItemStack(new Item().setUnlocalizedName("psi.psidust"))));
        assertTrue(HUDHandler.isPsiHeld(new ItemStack(new ItemCAD())));
        assertTrue(HUDHandler.isPsiHeld(new ItemStack(new ItemPsimetalExosuitBoots(ItemArmor.ArmorMaterial.IRON, 0))));
        assertTrue(HUDHandler.isPsiHeld(new ItemStack(new ItemExosuitController())));
        assertTrue(HUDHandler.isPsiHeld(new ItemStack(new ItemFlashRing())));
        assertFalse(HUDHandler.isPsiHeld(new ItemStack(new ItemCAD(), 0)));
        assertFalse(HUDHandler.isPsiHeld(new ItemStack(new Item().setUnlocalizedName("stick"))));
        assertFalse(HUDHandler.isPsiHeld(null));
    }

    @Test
    void honorsScreenEdgeAndInterpolatesClampedPixelFill() {
        assertEquals(8, HUDHandler.barX(320, false));
        assertEquals(300, HUDHandler.barX(320, true));
        assertEquals(460, HUDHandler.barX(480, true));

        assertEquals(20, HUDHandler.fillPixels(200, 600, 1000, 100, 0F));
        assertEquals(30, HUDHandler.fillPixels(200, 600, 1000, 100, 0.25F));
        assertEquals(60, HUDHandler.fillPixels(200, 600, 1000, 100, 1F));
        assertEquals(40, HUDHandler.fillPixels(600, 200, 1000, 100, 0.5F));
        assertEquals(20, HUDHandler.fillPixels(200, 600, 1000, 100, -1F));
        assertEquals(60, HUDHandler.fillPixels(200, 600, 1000, 100, 2F));
        assertEquals(100, HUDHandler.fillPixels(2000, 2000, 1000, 100, 0.5F));
        assertEquals(0, HUDHandler.fillPixels(-500, -100, 1000, 100, 0.5F));
        assertEquals(0, HUDHandler.fillPixels(200, 600, 0, 100, 0.5F));
    }
}
