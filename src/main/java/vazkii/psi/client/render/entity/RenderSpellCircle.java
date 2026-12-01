package vazkii.psi.client.render.entity;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import com.gtnewhorizons.angelica.glsm.GLStateManager;

import vazkii.psi.api.cad.CADComponentLookup;
import vazkii.psi.common.entity.EntitySpellCircle;

/** Angelica-safe legacy renderer for the three-layer spell circle effect. */
public final class RenderSpellCircle extends Render {

    private static final ResourceLocation[] LAYERS = {
        new ResourceLocation("psi:textures/misc/spell_circle0.png"),
        new ResourceLocation("psi:textures/misc/spell_circle1.png"),
        new ResourceLocation("psi:textures/misc/spell_circle2.png")
    };

    private static final float BRIGHTNESS_FACTOR = 0.7F;
    private static final Orientation UP = new Orientation(90F, -1F, 0F, 0F);

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        if (!(entity instanceof EntitySpellCircle)) return;
        EntitySpellCircle circle = (EntitySpellCircle) entity;
        int color = CADComponentLookup.color(circle.getColorizer());
        float alive = circle.getTimeAlive() + partialTicks;
        float entityScale = circle.getScale();
        float scale = Math.min(entityScale, alive / EntitySpellCircle.CAST_DELAY);
        int lifetime = circle.getLifetime();
        if (alive > lifetime - EntitySpellCircle.CAST_DELAY) {
            scale = entityScale - Math.min(entityScale,
                Math.max(0, alive - (lifetime - EntitySpellCircle.CAST_DELAY)) / EntitySpellCircle.CAST_DELAY);
        }
        Vec3 normal = circle.getDirection();
        renderAt(renderManager.renderEngine, x, y, z, orientation(normal.xCoord, normal.yCoord, normal.zCoord),
            scale, alive, color, 1F);
    }

    public static void renderHorizontal(TextureManager textures, double x, double y, double z, float time, int color) {
        renderAt(textures, x, y, z, UP, 0.4F, time, color, 0.7F);
    }

    private static void renderAt(TextureManager textures, double x, double y, double z, Orientation normal,
        float scale, float time, int color, float opacity) {
        if (scale <= 0F) return;
        int matrixMode = GLStateManager.glGetInteger(GL11.GL_MATRIX_MODE);
        int activeTexture = GLStateManager.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GLStateManager.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_TEXTURE_BIT);
        try {
            GLStateManager.glMatrixMode(GL11.GL_MODELVIEW);
            GLStateManager.glActiveTexture(GL13.GL_TEXTURE1);
            GLStateManager.glDisable(GL11.GL_TEXTURE_2D);
            GLStateManager.glActiveTexture(GL13.GL_TEXTURE0);
            GLStateManager.glEnable(GL11.GL_TEXTURE_2D);
            GLStateManager.glEnable(GL11.GL_ALPHA_TEST);
            GLStateManager.glAlphaFunc(GL11.GL_GREATER, 0.1F);
            GLStateManager.glEnable(GL11.GL_BLEND);
            GLStateManager.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GLStateManager.glDisable(GL11.GL_LIGHTING);
            GLStateManager.glDisable(GL11.GL_CULL_FACE);
            GLStateManager.glEnable(GL11.GL_DEPTH_TEST);
            GLStateManager.glDepthMask(false);

            GLStateManager.glPushMatrix();
            try {
                GLStateManager.glTranslated(x, y, z);
                if (normal.angle != 0F)
                    GLStateManager.glRotatef(normal.angle, normal.axisX, normal.axisY, normal.axisZ);
                GLStateManager.glTranslatef(0F, 0F, 0.012F);
                GLStateManager.glScalef(scale / 16F, scale / 16F, 1F);
                drawLayers(textures, time, color, opacity);
            } finally {
                GLStateManager.glPopMatrix();
            }
        } finally {
            try {
                GLStateManager.glPopAttrib();
            } finally {
                try {
                    GLStateManager.glMatrixMode(matrixMode);
                } finally {
                    GLStateManager.glActiveTexture(activeTexture);
                }
            }
        }
    }

    private static void drawLayers(TextureManager textures, float time, int color, float opacity) {
        for (int i = 0; i < LAYERS.length; i++) {
            int r = color >> 16 & 255;
            int g = color >> 8 & 255;
            int b = color & 255;
            if (i == 1) {
                r = g = b = 255;
            } else if (i == 2) {
                int minBrightness = (int) (1F / (1F - BRIGHTNESS_FACTOR));
                if (r == 0 && g == 0 && b == 0) r = g = b = minBrightness;
                if (r > 0 && r < minBrightness) r = minBrightness;
                if (g > 0 && g < minBrightness) g = minBrightness;
                if (b > 0 && b < minBrightness) b = minBrightness;
                r = Math.min((int) (r / BRIGHTNESS_FACTOR), 255);
                g = Math.min((int) (g / BRIGHTNESS_FACTOR), 255);
                b = Math.min((int) (b / BRIGHTNESS_FACTOR), 255);
            }

            GLStateManager.glPushMatrix();
            try {
                GLStateManager.glRotatef(i == 0 ? -time : time, 0F, 0F, 1F);
                textures.bindTexture(LAYERS[i]);
                GLStateManager.glColor4f(r / 255F, g / 255F, b / 255F, opacity);
                GLStateManager.glBegin(GL11.GL_TRIANGLE_STRIP);
                try {
                    vertex(-32F, 32F, 0F, 1F);
                    vertex(32F, 32F, 1F, 1F);
                    vertex(-32F, -32F, 0F, 0F);
                    vertex(32F, -32F, 1F, 0F);
                } finally {
                    GLStateManager.glEnd();
                }
            } finally {
                GLStateManager.glPopMatrix();
            }
            GLStateManager.glTranslatef(0F, 0F, 0.001F);
        }
    }

    private static void vertex(float x, float y, float u, float v) {
        GLStateManager.glTexCoord2f(u, v);
        GLStateManager.glVertex2f(x, y);
    }

    /** Rotates the quad's local +Z normal onto the surface normal. */
    static Orientation orientation(double x, double y, double z) {
        double max = Math.max(Math.max(Math.abs(x), Math.abs(y)), Math.abs(z));
        if (max == 0D || !Double.isFinite(max)) return UP;
        x /= max;
        y /= max;
        z /= max;
        double axisLength = Math.hypot(x, y);
        if (axisLength == 0D) return new Orientation(z < 0D ? 180F : 0F, 1F, 0F, 0F);
        float angle = (float) Math.toDegrees(Math.atan2(axisLength, z));
        return new Orientation(angle, (float) (-y / axisLength), (float) (x / axisLength), 0F);
    }

    static final class Orientation {

        final float angle;
        final float axisX;
        final float axisY;
        final float axisZ;

        private Orientation(float angle, float axisX, float axisY, float axisZ) {
            this.angle = angle;
            this.axisX = axisX;
            this.axisY = axisY;
            this.axisZ = axisZ;
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return LAYERS[0];
    }
}
