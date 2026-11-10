package vazkii.psi.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.gtnewhorizons.angelica.glsm.GLStateManager;

import vazkii.psi.common.spell.SpellParameter;

/** An eight-pixel direction control; document edits belong to the screen. */
public final class ProgrammerSideButton extends GuiButton {

    private static final ResourceLocation TEXTURE = new ResourceLocation("psi:textures/gui/programmer.png");
    public final int parameterIndex;
    public final SpellParameter.Side side;
    private final int color;

    public ProgrammerSideButton(int id, int x, int y, int parameterIndex, SpellParameter.Side side, int color) {
        super(id, x, y, 8, 8, "");
        this.parameterIndex = parameterIndex;
        this.side = side;
        this.color = color;
    }

    @Override
    public void drawButton(Minecraft minecraft, int mouseX, int mouseY) {
        if (!visible) return;
        GLStateManager.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT);
        try {
            GLStateManager.glEnable(GL11.GL_TEXTURE_2D);
            GLStateManager.glColor4f((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1F);
            minecraft.getTextureManager()
                .bindTexture(TEXTURE);
            int u = side == SpellParameter.Side.OFF ? 238
                : side == SpellParameter.Side.BOTTOM || side == SpellParameter.Side.LEFT ? 230 : 222;
            int v = side == SpellParameter.Side.TOP || side == SpellParameter.Side.BOTTOM ? 8 : 0;
            drawTexturedModalRect(xPosition, yPosition, u, v, 8, 8);
        } finally {
            GLStateManager.glPopAttrib();
        }
    }
}
