/*
 * Distributed as part of Psi under the Psi License.
 * Source artwork and rendering geometry: https://github.com/VazkiiMods/Psi
 */
package vazkii.psi.client.render.spell;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.gtnewhorizons.angelica.glsm.GLStateManager;

import vazkii.psi.client.programmer.ProgrammerPieceCatalog;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellParameter.Side;

/** Shared, read-only drawing at the caller's model origin, on the client render thread. */
public final class SpellPieceRenderer {

    private static final ResourceLocation PROGRAMMER = new ResourceLocation("psi:textures/gui/programmer.png");
    private static final ResourceLocation CONNECTOR_LINES = new ResourceLocation(
        "psi:textures/spell/connector_lines.png");

    private SpellPieceRenderer() {}

    /** Draws the grid with 18 pixel spacing, using the caller's projection and lightmap. */
    public static void draw(SpellDocument document, ProgrammerPieceCatalog catalog) {
        render(document, catalog, 0, 0, true, true);
    }

    /** Draws the requested cell at the current origin; previews omit parameters and comments. */
    public static void drawPiece(SpellDocument document, int x, int y, ProgrammerPieceCatalog catalog, boolean inGrid) {
        render(document, catalog, x, y, inGrid, false);
    }

    private static void render(SpellDocument document, ProgrammerPieceCatalog catalog, int x, int y, boolean inGrid,
        boolean entireGrid) {
        int matrixMode = GLStateManager.glGetInteger(GL11.GL_MATRIX_MODE);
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
                GLStateManager.glEnable(GL11.GL_TEXTURE_2D);
                GLStateManager.glEnable(GL11.GL_ALPHA_TEST);
                GLStateManager.glAlphaFunc(GL11.GL_GREATER, 0.1F);
                GLStateManager.glEnable(GL11.GL_BLEND);
                GLStateManager.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                GLStateManager.glDisable(GL11.GL_LIGHTING);
                white();
                if (entireGrid) {
                    for (int gx = 0; gx < SpellDocument.GRID_SIZE; gx++) {
                        for (int gy = 0; gy < SpellDocument.GRID_SIZE; gy++) {
                            drawCell(document, catalog, gx, gy, true, gx * 18, gy * 18);
                        }
                    }
                } else {
                    drawCell(document, catalog, x, y, inGrid, 0, 0);
                }
            } finally {
                GLStateManager.glPopMatrix();
            }
        } finally {
            try {
                GLStateManager.glPopAttrib();
            } finally {
                GLStateManager.glMatrixMode(matrixMode);
            }
        }
    }

    private static void drawCell(SpellDocument document, ProgrammerPieceCatalog catalog, int x, int y, boolean inGrid,
        int offsetX, int offsetY) {
        PieceDocument piece = document.get(x, y);
        if (piece == null) return;
        ProgrammerPieceCatalog.Entry entry = catalog.byId(PieceRegistry.id(piece));
        SpellRenderLayout.Cell cell = SpellRenderLayout.cell(document, catalog, x, y, inGrid);
        GLStateManager.glPushMatrix();
        try {
            GLStateManager.glTranslatef(offsetX, offsetY, 0);
            white();
            if (entry == null) {
                drawUnknown();
            } else {
                bind(new ResourceLocation(entry.iconPath()));
                quad(0, 0, 16, 16, 0, 0, 1, 1);
            }
            GLStateManager.glTranslatef(0, 0, 0.1F);
            for (SpellRenderLayout.Line line : cell.lines()) {
                drawConnectorLine(line);
            }
            NBTTagCompound data = piece.data();
            if (entry != null && entry.numberInput()) {
                drawNumber(data.getString("constantValue"));
            }
            if (inGrid) {
                GLStateManager.glTranslatef(0, 0, 0.1F);
                for (SpellRenderLayout.Arrow arrow : cell.arrows()) {
                    drawParameterArrow(arrow);
                }
                GLStateManager.glTranslatef(0, 0, 0.1F);
                if (!data.getString("comment")
                    .isEmpty()) {
                    white();
                    bind(PROGRAMMER);
                    quad(-2, -2, 6, 6, 150 / 256F, 184 / 256F, 156 / 256F, 190 / 256F);
                }
            }
        } finally {
            GLStateManager.glPopMatrix();
        }
    }

    private static void drawConnectorLine(SpellRenderLayout.Line line) {
        Side side = line.side();
        float u = side == Side.LEFT || side == Side.BOTTOM ? 0.5F : 0;
        float v = side == Side.TOP || side == Side.BOTTOM ? 0.5F : 0;
        bind(CONNECTOR_LINES);
        color(line.color());
        quad(0, 0, 16, 16, u, v, u + 0.5F, v + 0.5F);
        white();
    }

    private static void drawParameterArrow(SpellRenderLayout.Arrow arrow) {
        int u;
        int v;
        switch (arrow.side()) {
            case TOP:
                u = 222;
                v = 8;
                break;
            case BOTTOM:
                u = 230;
                v = 8;
                break;
            case LEFT:
                u = 230;
                v = 0;
                break;
            case RIGHT:
                u = 222;
                v = 0;
                break;
            default:
                return;
        }
        bind(PROGRAMMER);
        color(arrow.color());
        quad(arrow.x(), arrow.y(), 8, 8, u / 256F, v / 256F, (u + 8) / 256F, (v + 8) / 256F);
        white();
    }

    private static void drawNumber(String value) {
        String display = value == null || value.isEmpty() || value.length() > 5 ? "0" : value;
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        int width = font.getStringWidth(display);
        int scale = 1;
        while ((float) width / scale > 16) scale++;
        float effectiveWidth = (float) width / scale;
        GLStateManager.glPushMatrix();
        try {
            GLStateManager.glScalef(1F / scale, 1F / scale, 1);
            GLStateManager.glTranslatef((9 - effectiveWidth / 2) * scale, 4 * scale, 0);
            font.drawString(display, 0, 0, 0xFFFFFF);
            white();
        } finally {
            GLStateManager.glPopMatrix();
        }
    }

    private static void drawUnknown() {
        GLStateManager.glDisable(GL11.GL_TEXTURE_2D);
        try {
            color(0x767676);
            quad(0, 0, 16, 16, 0, 0, 1, 1);
        } finally {
            GLStateManager.glEnable(GL11.GL_TEXTURE_2D);
            white();
        }
        Minecraft.getMinecraft().fontRenderer.drawString("?", 5, 4, 0xFFFFFF);
        white();
    }

    private static void bind(ResourceLocation texture) {
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(texture);
    }

    private static void color(int rgb) {
        GLStateManager.glColor4f((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F, 1);
    }

    private static void white() {
        GLStateManager.glColor4f(1, 1, 1, 1);
    }

    private static void quad(float x, float y, float width, float height, float u, float v, float maxU, float maxV) {
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.addVertexWithUV(x, y + height, 0, u, maxV);
        tessellator.addVertexWithUV(x + width, y + height, 0, maxU, maxV);
        tessellator.addVertexWithUV(x + width, y, 0, maxU, v);
        tessellator.addVertexWithUV(x, y, 0, u, v);
        tessellator.draw();
    }
}
