package vazkii.psi.client.gui;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import com.gtnewhorizons.angelica.glsm.GLStateManager;

import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.common.block.tile.ContainerCADAssembler;
import vazkii.psi.common.block.tile.TileCADAssembler;

/** Compact 1.7.10 assembler screen using the source CAD layout. */
public final class GuiCADAssembler extends GuiContainer {

    private static final ResourceLocation TEXTURE = new ResourceLocation("psi:textures/gui/cad_assembler.png");

    public GuiCADAssembler(ContainerCADAssembler container, InventoryPlayer player) {
        super(container);
        xSize = 256;
        ySize = 225;
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        ContainerCADAssembler assembler = (ContainerCADAssembler) inventorySlots;
        fontRendererObj.drawString(I18n.format(assembler.assembler.getInventoryName()), 8, 8, 0x404040);
        ItemStack stack = assembler.assembler.getStackInSlot(TileCADAssembler.OUTPUT_SLOT);
        if (stack == null || stack.stackSize <= 0) {
            stack = assembler.assembler.getStackInSlot(TileCADAssembler.SOCKETABLE_SLOT);
        }
        if (stack == null || stack.stackSize <= 0 || !(stack.getItem() instanceof ICAD)) return;

        ICAD cad = (ICAD) stack.getItem();
        final int left = 181;
        final int right = 245;
        fontRendererObj.drawString(fontRendererObj.trimStringToWidth(I18n.format("psimisc.stats"), right - left),
            left, 30, 0x78DEDA);
        int y = 43;
        for (EnumCADStat stat : EnumCADStat.values()) {
            int value = cad.getStatValue(stack, stat);
            String number = value == -1 ? "\u221e" : Integer.toString(value);
            int numberX = right - fontRendererObj.getStringWidth(number);
            drawStatLabel(I18n.format(stat.getName()), left, y, numberX - left - 3);
            fontRendererObj.drawString(number, numberX, y, 0xFFFFFF);
            y += 10;
        }
    }

    private void drawStatLabel(String label, int x, int y, int maxWidth) {
        int textWidth = fontRendererObj.getStringWidth(label);
        if (maxWidth <= 0) return;
        if (textWidth <= maxWidth) {
            fontRendererObj.drawString(label, x, y, 0xC5CCDA);
            return;
        }
        GLStateManager.glPushMatrix();
        try {
            GLStateManager.glTranslatef(x, y, 0);
            GLStateManager.glScalef((float) maxWidth / textWidth, 1F, 1F);
            fontRendererObj.drawString(label, 0, 0, 0xC5CCDA);
        } finally {
            GLStateManager.glPopMatrix();
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        mc.getTextureManager().bindTexture(TEXTURE);
        int x = (width - xSize) / 2;
        int y = (height - ySize) / 2;
        drawTexturedModalRect(x, y, 0, 0, xSize, ySize);
        ContainerCADAssembler assembler = (ContainerCADAssembler) inventorySlots;
        for (int i = 0; i < 12; i++) {
            if (!assembler.assembler.isBulletSlotEnabled(i)) {
                drawTexturedModalRect(x + 17 + i % 3 * 18, y + 57 + i / 3 * 18, 16, ySize, 16, 16);
            }
        }
    }
}
