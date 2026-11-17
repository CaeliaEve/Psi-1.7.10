package vazkii.psi.client.gui;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.ResourceLocation;

import vazkii.psi.common.block.tile.ContainerCADAssembler;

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
        fontRendererObj.drawString("CAD Assembler", 8, 8, 0x404040);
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
