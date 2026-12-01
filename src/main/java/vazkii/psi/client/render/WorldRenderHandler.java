package vazkii.psi.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import com.gtnewhorizons.angelica.glsm.GLStateManager;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.CADComponentLookup;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.client.render.entity.RenderSpellCircle;
import vazkii.psi.common.item.ItemVectorRuler;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;

/** Draws world markers relative to the same camera origin as vanilla's entity renderers. */
public final class WorldRenderHandler {

    private static final double OUTLINE_MARGIN = 0.004D;
    private static final double BEAM_HEIGHT = 1.015D;

    @SubscribeEvent
    public void renderWorldLast(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) return;
        ItemStack held = mc.thePlayer.getHeldItem();
        if (held != null && held.getItem() instanceof ItemVectorRuler) {
            NBTTagCompound tag = held.getTagCompound();
            if (tag != null && tag.hasKey("src", 10)) {
                drawRuler(tag.getCompoundTag("src"), tag.hasKey("dst", 10) ? tag.getCompoundTag("dst") : null);
            }
        }
        for (Object entry : mc.theWorld.playerEntities) {
            if (!(entry instanceof EntityPlayer)) continue;
            EntityPlayer player = (EntityPlayer) entry;
            if (!player.isEntityAlive() || !PsiPlayerProperties.get(player).loopcasting()) continue;

            // Remote clients normally only have the held item, not the rest of the player's inventory.
            ItemStack cadStack = player.getHeldItem();
            if (cadStack == null || !(cadStack.getItem() instanceof ICAD)) cadStack = PsiAPI.getPlayerCAD(player);
            ItemStack colorizer = cadStack == null ? null
                : ((ICAD) cadStack.getItem()).getComponentInSlot(cadStack, EnumCADComponent.DYE);
            float partial = event.partialTicks;
            double x = interpolate(player.lastTickPosX, player.posX, partial) - RenderManager.renderPosX;
            double y = interpolate(player.lastTickPosY, player.posY, partial) - RenderManager.renderPosY
                + (player.boundingBox.minY - player.posY);
            double z = interpolate(player.lastTickPosZ, player.posZ, partial) - RenderManager.renderPosZ;
            float time = (player.ticksExisted % 360 + partial) * 3F;
            RenderSpellCircle.renderHorizontal(mc.getTextureManager(), x, y, z, time,
                CADComponentLookup.color(colorizer));
        }
    }

    private static double interpolate(double previous, double current, float partial) {
        return previous + (current - previous) * partial;
    }

    private static double coordinate(NBTTagCompound point, String axis, double camera) {
        return point.getDouble(axis) - camera;
    }

    private static void drawRuler(NBTTagCompound src, NBTTagCompound dst) {
        double sx = coordinate(src, "x", RenderManager.renderPosX);
        double sy = coordinate(src, "y", RenderManager.renderPosY);
        double sz = coordinate(src, "z", RenderManager.renderPosZ);
        double dx = dst == null ? sx : coordinate(dst, "x", RenderManager.renderPosX);
        double dy = dst == null ? sy : coordinate(dst, "y", RenderManager.renderPosY);
        double dz = dst == null ? sz : coordinate(dst, "z", RenderManager.renderPosZ);
        if (!Double.isFinite(sx) || !Double.isFinite(sy) || !Double.isFinite(sz)
            || !Double.isFinite(dx) || !Double.isFinite(dy) || !Double.isFinite(dz)) return;
        boolean hasDestination = sx != dx || sy != dy || sz != dz;

        int activeTexture = GLStateManager.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GLStateManager.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_LINE_BIT | GL11.GL_TEXTURE_BIT);
        try {
            GLStateManager.glActiveTexture(GL13.GL_TEXTURE1);
            GLStateManager.glDisable(GL11.GL_TEXTURE_2D);
            GLStateManager.glActiveTexture(GL13.GL_TEXTURE0);
            GLStateManager.glDisable(GL11.GL_TEXTURE_2D);
            GLStateManager.glDisable(GL11.GL_LIGHTING);
            GLStateManager.glDisable(GL11.GL_ALPHA_TEST);
            GLStateManager.glEnable(GL11.GL_DEPTH_TEST);
            GLStateManager.glDepthMask(false);
            GLStateManager.glEnable(GL11.GL_BLEND);
            GLStateManager.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            for (int pass = 0; pass < 2; pass++) {
                float alpha = pass == 0 ? 0.12F : 0.52F;
                GLStateManager.glLineWidth(pass == 0 ? 4F : 1F);
                GLStateManager.glColor4f(0.32F, 0.95F, 0.9F, alpha);
                GLStateManager.glBegin(GL11.GL_LINES);
                try {
                    outline(sx, sy, sz);
                    if (hasDestination) {
                        outline(dx, dy, dz);
                        edge(sx + 0.5D, sy + BEAM_HEIGHT, sz + 0.5D, dx + 0.5D, dy + BEAM_HEIGHT, dz + 0.5D);
                    }
                } finally {
                    GLStateManager.glEnd();
                }
            }
        } finally {
            try {
                GLStateManager.glPopAttrib();
            } finally {
                GLStateManager.glActiveTexture(activeTexture);
            }
        }
    }

    private static void outline(double x, double y, double z) {
        double loX = x - OUTLINE_MARGIN, hiX = x + 1D + OUTLINE_MARGIN;
        double loY = y - OUTLINE_MARGIN, hiY = y + 1D + OUTLINE_MARGIN;
        double loZ = z - OUTLINE_MARGIN, hiZ = z + 1D + OUTLINE_MARGIN;
        square(loX, hiX, loY, loZ, hiZ);
        square(loX, hiX, hiY, loZ, hiZ);
        edge(loX, loY, loZ, loX, hiY, loZ);
        edge(hiX, loY, loZ, hiX, hiY, loZ);
        edge(hiX, loY, hiZ, hiX, hiY, hiZ);
        edge(loX, loY, hiZ, loX, hiY, hiZ);
    }

    private static void square(double loX, double hiX, double y, double loZ, double hiZ) {
        edge(loX, y, loZ, hiX, y, loZ);
        edge(hiX, y, loZ, hiX, y, hiZ);
        edge(hiX, y, hiZ, loX, y, hiZ);
        edge(loX, y, hiZ, loX, y, loZ);
    }

    private static void edge(double x, double y, double z, double toX, double toY, double toZ) {
        GLStateManager.glVertex3d(x, y, z);
        GLStateManager.glVertex3d(toX, toY, toZ);
    }
}
