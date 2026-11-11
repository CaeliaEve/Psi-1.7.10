package vazkii.psi.client.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import com.gtnewhorizons.angelica.glsm.GLStateManager;

/** Native lit-particle channel supplies lightmap/camera rotation; each effect owns its texture and batch. */
abstract class PsiParticle extends EntityFX {

    private final ResourceLocation texture;

    protected PsiParticle(World world, double x, double y, double z, float r, float g, float b, float alpha,
        ResourceLocation texture) {
        super(world, x, y, z, 0, 0, 0);
        this.texture = texture;
        particleRed = r;
        particleGreen = g;
        particleBlue = b;
        particleAlpha = alpha;
        particleGravity = 0;
        setSize(.01F, .01F);
        yOffset = 0;
        setPosition(x, y, z);
        prevPosX = x;
        prevPosY = y;
        prevPosZ = z;
    }

    protected abstract float quadSize();

    @Override
    public int getBrightnessForRender(float partial) {
        int x = net.minecraft.util.MathHelper.floor_double(posX), y = net.minecraft.util.MathHelper.floor_double(posY),
            z = net.minecraft.util.MathHelper.floor_double(posZ);
        if (!worldObj.getChunkFromChunkCoords(x >> 4, z >> 4).isChunkLoaded) return 0;
        return worldObj.getLightBrightnessForSkyBlocks(
            x,
            y,
            z,
            worldObj.getBlock(x, y, z)
                .getLightValue(worldObj, x, y, z));
    }

    @Override
    public int getFXLayer() {
        return 3;
    }

    @Override
    public final void renderParticle(Tessellator tessellator, float partial, float a, float b, float c, float d,
        float e) {
        Minecraft mc = Minecraft.getMinecraft();
        Entity camera = mc.renderViewEntity;
        if (camera == null) return;
        // renderLitParticles precedes the vanilla update of EntityFX.interpPosXYZ.
        double x = prevPosX + (posX - prevPosX) * partial
            - (camera.lastTickPosX + (camera.posX - camera.lastTickPosX) * partial);
        double y = prevPosY + (posY - prevPosY) * partial
            - (camera.lastTickPosY + (camera.posY - camera.lastTickPosY) * partial);
        double z = prevPosZ + (posZ - prevPosZ) * partial
            - (camera.lastTickPosZ + (camera.posZ - camera.lastTickPosZ) * partial);
        float size = quadSize();
        float oldX = OpenGlHelper.lastBrightnessX, oldY = OpenGlHelper.lastBrightnessY;
        int active = GLStateManager.glGetInteger(GL13.GL_ACTIVE_TEXTURE),
            client = GLStateManager.getClientActiveTextureUnit();
        float[] brightness = new float[4];
        try {
            GLStateManager.glActiveTexture(GL13.GL_TEXTURE1);
            GLStateManager.glGetFloat(GL11.GL_CURRENT_TEXTURE_COORDS, brightness);
        } finally {
            GLStateManager.glActiveTexture(active);
        }
        try {
            GLStateManager.glPushAttrib(
                GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT
                    | GL11.GL_COLOR_BUFFER_BIT
                    | GL11.GL_DEPTH_BUFFER_BIT
                    | GL11.GL_TEXTURE_BIT
                    | GL11.GL_LIGHTING_BIT);
            try {
                // EntityRenderer has already bound the lightmap and its texture matrix for layer 3.
                GLStateManager.glActiveTexture(GL13.GL_TEXTURE1);
                GLStateManager.glEnable(GL11.GL_TEXTURE_2D);
                GLStateManager.glActiveTexture(GL13.GL_TEXTURE0);
                GLStateManager.glEnable(GL11.GL_TEXTURE_2D);
                GLStateManager.glEnable(GL11.GL_ALPHA_TEST);
                GLStateManager.glAlphaFunc(GL11.GL_GREATER, .1F);
                GLStateManager.glEnable(GL11.GL_BLEND);
                GLStateManager.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
                GLStateManager.glEnable(GL11.GL_DEPTH_TEST);
                GLStateManager.glDepthMask(false);
                GLStateManager.glDisable(GL11.GL_LIGHTING);
                GLStateManager.glDisable(GL11.GL_CULL_FACE);
                GLStateManager.glColor4f(1, 1, 1, 1);
                mc.getTextureManager()
                    .bindTexture(texture);
                GLStateManager.glClientActiveTexture(GL13.GL_TEXTURE0);
                tessellator.startDrawingQuads();
                tessellator.setBrightness(getBrightnessForRender(partial));
                tessellator.setColorRGBA_F(particleRed, particleGreen, particleBlue, particleAlpha);
                tessellator.addVertexWithUV(x - a * size - d * size, y - b * size, z - c * size - e * size, 1, 1);
                tessellator.addVertexWithUV(x - a * size + d * size, y + b * size, z - c * size + e * size, 1, 0);
                tessellator.addVertexWithUV(x + a * size + d * size, y + b * size, z + c * size + e * size, 0, 0);
                tessellator.addVertexWithUV(x + a * size - d * size, y - b * size, z + c * size - e * size, 0, 1);
                tessellator.draw();
            } finally {
                GLStateManager.glPopAttrib();
            }
        } finally {
            try {
                GLStateManager.setLightmapTextureCoords(GL13.GL_TEXTURE1, brightness[0], brightness[1]);
            } finally {
                OpenGlHelper.lastBrightnessX = oldX;
                OpenGlHelper.lastBrightnessY = oldY;
                try {
                    GLStateManager.glClientActiveTexture(GL13.GL_TEXTURE0 + client);
                } finally {
                    GLStateManager.glActiveTexture(active);
                }
            }
        }
    }
}
