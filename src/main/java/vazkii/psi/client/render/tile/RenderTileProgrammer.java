/*
 * Distributed as part of Psi under the Psi License.
 * Source artwork and rendering geometry: https://github.com/VazkiiMods/Psi
 */
package vazkii.psi.client.render.tile;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.resources.I18n;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import com.gtnewhorizons.angelica.glsm.GLStateManager;

import cpw.mods.fml.common.Loader;
import vazkii.psi.client.ClientProxy;
import vazkii.psi.client.programmer.ProgrammerPieceCatalog;
import vazkii.psi.client.render.spell.SpellPieceRenderer;
import vazkii.psi.common.block.tile.TileProgrammer;
import vazkii.psi.common.legacy.spell.SpellDocument;

/** Source projection drawn immediately on the native client render thread. */
public final class RenderTileProgrammer extends TileEntitySpecialRenderer {

    private static final ResourceLocation PROGRAMMER = new ResourceLocation("psi:textures/gui/programmer.png");
    private final ClientProxy proxy;
    private final ProgrammerPieceCatalog catalog;

    public RenderTileProgrammer(ClientProxy proxy) {
        this.proxy = proxy;
        catalog = ProgrammerPieceCatalog.create();
    }

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTicks) {
        if (!(tile instanceof TileProgrammer)) return;
        TileProgrammer programmer = (TileProgrammer) tile;
        if (!programmer.isEnabled()) return;
        SpellDocument document = programmer.getSpellForDrive();
        if (document == null) return;
        boolean magical = Loader.isModLoaded("magipsi");
        float total = proxy.programmerRenderTime();
        float nativeBrightnessX = OpenGlHelper.lastBrightnessX;
        float nativeBrightnessY = OpenGlHelper.lastBrightnessY;
        int activeTexture = GLStateManager.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        int clientTexture = GLStateManager.getClientActiveTextureUnit();
        float[] brightness = new float[4];
        try {
            GLStateManager.glActiveTexture(GL13.GL_TEXTURE1);
            GLStateManager.glGetFloat(GL11.GL_CURRENT_TEXTURE_COORDS, brightness);
        } finally {
            GLStateManager.glActiveTexture(activeTexture);
        }
        int matrixMode = GLStateManager.glGetInteger(GL11.GL_MATRIX_MODE);
        try {
            GLStateManager.glPushAttrib(
                GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT
                    | GL11.GL_COLOR_BUFFER_BIT
                    | GL11.GL_DEPTH_BUFFER_BIT
                    | GL11.GL_TEXTURE_BIT
                    | GL11.GL_LIGHTING_BIT);
            try {
                GLStateManager.glMatrixMode(GL11.GL_MODELVIEW);
                GLStateManager.glPushMatrix();
                try {
                    GLStateManager.glActiveTexture(GL13.GL_TEXTURE0);
                    GLStateManager.glEnable(GL11.GL_TEXTURE_2D);
                    GLStateManager.glEnable(GL11.GL_ALPHA_TEST);
                    GLStateManager.glAlphaFunc(GL11.GL_GREATER, 0.1F);
                    GLStateManager.glEnable(GL11.GL_BLEND);
                    GLStateManager.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                    GLStateManager.glEnable(GL11.GL_DEPTH_TEST);
                    GLStateManager.glDepthFunc(GL11.GL_LEQUAL);
                    GLStateManager.glDepthMask(true);
                    GLStateManager.glDisable(GL11.GL_LIGHTING);
                    GLStateManager.glDisable(GL11.GL_CULL_FACE);
                    GLStateManager.glColor4f(1, 1, 1, 1);

                    GLStateManager.glTranslated(x, y, z);
                    GLStateManager.glTranslatef(0, 1.62F, 0);
                    GLStateManager.glRotatef(180, 0, 0, 1);
                    GLStateManager.glRotatef(-90, 0, 1, 0);
                    GLStateManager.glTranslatef(.5F, 0, .5F);
                    GLStateManager.glRotatef(rotation(programmer.getBlockMetadata() & 7), 0, 1, 0);
                    GLStateManager.glTranslatef(-.5F, 0, -.5F);
                    float scale = 1F / 300F;
                    GLStateManager.glScalef(scale, scale, -scale);
                    if (magical) {
                        GLStateManager.glRotatef(90, 1, 0, 0);
                        GLStateManager.glTranslated(70, -220, -100 + 10 * Math.sin(total / 50));
                        GLStateManager.glRotatef(-16F + (float) Math.cos(total / 100) * 10F, 1, 0, 0);
                    } else {
                        GLStateManager.glTranslatef(70, 0, -200);
                    }

                    int light = magical ? programmer.getWorldObj()
                        .getLightBrightnessForSkyBlocks(programmer.xCoord, programmer.yCoord, programmer.zCoord, 0)
                        : 0xF000F0;
                    GLStateManager.setLightmapTextureCoords(GL13.GL_TEXTURE1, light & 0xFFFF, light >>> 16 & 0xFFFF);
                    SpellPieceRenderer.draw(document, catalog);
                    drawPanel(magical, light);

                    GLStateManager.setLightmapTextureCoords(GL13.GL_TEXTURE1, 240F, 240F);
                    GLStateManager.glColor4f(1, 1, 1, 1);
                    FontRenderer font = Minecraft.getMinecraft().fontRenderer;
                    int color = magical ? 0 : 0xFFFFFF;
                    font.drawString(I18n.format("psimisc.name"), 0, 164, color);
                    font.drawString(document.name(), 38, 164, color);
                } finally {
                    GLStateManager.glPopMatrix();
                }
            } finally {
                GLStateManager.glPopAttrib();
            }
        } finally {
            try {
                GLStateManager.glMatrixMode(matrixMode);
            } finally {
                try {
                    // Both Java brightness caches are independent of the attribute stack.
                    GLStateManager.setLightmapTextureCoords(GL13.GL_TEXTURE1, brightness[0], brightness[1]);
                } finally {
                    OpenGlHelper.lastBrightnessX = nativeBrightnessX;
                    OpenGlHelper.lastBrightnessY = nativeBrightnessY;
                    try {
                        GLStateManager.glClientActiveTexture(GL13.GL_TEXTURE0 + clientTexture);
                    } finally {
                        GLStateManager.glActiveTexture(activeTexture);
                    }
                }
            }
        }
    }

    private void drawPanel(boolean magical, int light) {
        bindTexture(PROGRAMMER);
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setColorRGBA_F(1, 1, 1, magical ? 1F : .5F);
        tessellator.setBrightness(light);
        tessellator.addVertexWithUV(-7, 177, -.01D, 0, 184 / 256D);
        tessellator.addVertexWithUV(167, 177, -.01D, 174 / 256D, 184 / 256D);
        tessellator.addVertexWithUV(167, -7, -.01D, 174 / 256D, 0);
        tessellator.addVertexWithUV(-7, -7, -.01D, 0, 0);
        tessellator.draw();
    }

    private static float rotation(int facing) {
        switch (facing) {
            case 2:
                return 90F;
            case 5:
                return 180F;
            case 4:
                return 0F;
            default:
                return -90F;
        }
    }
}
