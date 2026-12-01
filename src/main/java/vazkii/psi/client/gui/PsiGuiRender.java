package vazkii.psi.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;

import org.lwjgl.opengl.GL11;

import com.gtnewhorizons.angelica.glsm.GLStateManager;

import vazkii.psi.common.item.ItemExosuitController;

/** Shared state scope for the Psi overlay, wheel, and native item icons. */
public final class PsiGuiRender {

    private PsiGuiRender() {}

    public static String controlName(int controlSlot) {
        int slot = Math.floorMod(controlSlot, ItemExosuitController.CONTROL_SLOT_COUNT);
        return I18n.format("psimisc.socket.armor." + slot);
    }

    public static void withState(Runnable draw) {
        int matrixMode = GLStateManager.glGetInteger(GL11.GL_MATRIX_MODE);
        GLStateManager.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_TEXTURE_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_POLYGON_BIT);
        try {
            GLStateManager.glMatrixMode(GL11.GL_MODELVIEW);
            GLStateManager.glPushMatrix();
            try {
                draw.run();
            } finally {
                GLStateManager.glMatrixMode(GL11.GL_MODELVIEW);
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

    public static void shapes() {
        GLStateManager.glDisable(GL11.GL_TEXTURE_2D);
        GLStateManager.glDisable(GL11.GL_LIGHTING);
        GLStateManager.glDisable(GL11.GL_ALPHA_TEST);
        GLStateManager.glDisable(GL11.GL_DEPTH_TEST);
        GLStateManager.glDisable(GL11.GL_CULL_FACE);
        GLStateManager.glDepthMask(false);
        GLStateManager.glEnable(GL11.GL_BLEND);
        GLStateManager.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
    }

    public static void text() {
        GLStateManager.glEnable(GL11.GL_TEXTURE_2D);
        GLStateManager.glEnable(GL11.GL_ALPHA_TEST);
        GLStateManager.glColor4f(1F, 1F, 1F, 1F);
    }

    public static void color(int argb) {
        GLStateManager.glColor4f((argb >> 16 & 255) / 255F, (argb >> 8 & 255) / 255F, (argb & 255) / 255F,
            (argb >>> 24) / 255F);
    }

    public static void rect(int left, int top, int right, int bottom, int argb) {
        if (left >= right || top >= bottom) return;
        color(argb);
        GLStateManager.glBegin(GL11.GL_QUADS);
        try {
            GLStateManager.glVertex2i(left, top);
            GLStateManager.glVertex2i(left, bottom);
            GLStateManager.glVertex2i(right, bottom);
            GLStateManager.glVertex2i(right, top);
        } finally {
            GLStateManager.glEnd();
        }
    }

    public static void icon(Minecraft mc, RenderItem renderer, ItemStack stack, int x, int y) {
        float oldZ = renderer.zLevel;
        withState(() -> {
            try {
                renderer.zLevel = 100F;
                text();
                renderer.renderItemAndEffectIntoGUI(mc.fontRenderer, mc.getTextureManager(), stack, x, y);
            } finally {
                renderer.zLevel = oldZ;
            }
        });
    }
}
