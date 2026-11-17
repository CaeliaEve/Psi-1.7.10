package vazkii.psi.client.render.entity;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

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

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        if (!(entity instanceof EntitySpellCircle)) return;
        EntitySpellCircle circle = (EntitySpellCircle) entity;
        ItemStack colorizer = circle.getColorizer();
        int color = CADComponentLookup.color(colorizer);
        float alive = circle.getTimeAlive() + partialTicks;
        float entityScale = circle.getScale();
        float scale = Math.min(entityScale, alive / EntitySpellCircle.CAST_DELAY);
        int lifetime = circle.getLifetime();
        if (alive > lifetime - EntitySpellCircle.CAST_DELAY) {
            scale = entityScale - Math.min(entityScale,
                Math.max(0, alive - (lifetime - EntitySpellCircle.CAST_DELAY)) / EntitySpellCircle.CAST_DELAY);
        }

        GLStateManager.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_TEXTURE_BIT);
        GLStateManager.glPushMatrix();
        try {
            GLStateManager.glTranslated(x, y, z);
            GLStateManager.glRotatef(180F - renderManager.playerViewY, 0F, 1F, 0F);
            GLStateManager.glRotatef(-renderManager.playerViewX, 1F, 0F, 0F);
            orient(circle);
            GLStateManager.glTranslatef(0F, 0F, 0.1F);
            GLStateManager.glScalef(scale / 16F, scale / 16F, 1F);
            GLStateManager.glEnable(GL11.GL_TEXTURE_2D);
            GLStateManager.glEnable(GL11.GL_ALPHA_TEST);
            GLStateManager.glAlphaFunc(GL11.GL_GREATER, 0.1F);
            GLStateManager.glEnable(GL11.GL_BLEND);
            GLStateManager.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GLStateManager.glDisable(GL11.GL_LIGHTING);
            GLStateManager.glDisable(GL11.GL_CULL_FACE);
            GLStateManager.glDepthMask(false);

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
                    GLStateManager.glRotatef(i == 0 ? -alive : alive, 0F, 0F, 1F);
                    bindTexture(LAYERS[i]);
                    GLStateManager.glColor4f(r / 255F, g / 255F, b / 255F, 1F);
                    Tessellator tessellator = Tessellator.instance;
                    tessellator.startDrawingQuads();
                    tessellator.addVertexWithUV(-32, 32, 0, 0, 1);
                    tessellator.addVertexWithUV(32, 32, 0, 1, 1);
                    tessellator.addVertexWithUV(32, -32, 0, 1, 0);
                    tessellator.addVertexWithUV(-32, -32, 0, 0, 0);
                    tessellator.draw();
                } finally {
                    GLStateManager.glPopMatrix();
                }
                GLStateManager.glTranslatef(0F, 0F, -0.5F);
            }
        } finally {
            GLStateManager.glDepthMask(true);
            GLStateManager.glColor4f(1F, 1F, 1F, 1F);
            GLStateManager.glPopMatrix();
            GLStateManager.glPopAttrib();
        }
    }

    private static void orient(EntitySpellCircle circle) {
        net.minecraft.util.Vec3 direction = circle.getDirection();
        double length = Math.sqrt(direction.xCoord * direction.xCoord + direction.yCoord * direction.yCoord
            + direction.zCoord * direction.zCoord);
        if (length < 1E-6) return;
        double dx = direction.xCoord / length;
        double dy = direction.yCoord / length;
        double dz = direction.zCoord / length;
        double axisLength = Math.sqrt(dx * dx + dy * dy);
        if (axisLength < 1E-6) {
            if (dz < 0) GLStateManager.glRotatef(180F, 1F, 0F, 0F);
            return;
        }
        float angle = (float) Math.toDegrees(Math.acos(Math.max(-1D, Math.min(1D, dz))));
        GLStateManager.glRotatef(angle, (float) -dy, (float) dx, 0F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return LAYERS[0];
    }
}
