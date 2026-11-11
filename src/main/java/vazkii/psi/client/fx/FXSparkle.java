package vazkii.psi.client.fx;

import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

/** Source sparkle uses one sprite, world light and direct motion with geometric drag. */
public final class FXSparkle extends PsiParticle {

    private static final ResourceLocation TEXTURE = new ResourceLocation("psi:textures/particle/sparkle_0.png");

    public FXSparkle(World world, double x, double y, double z, float size, float r, float g, float b, int lifetime,
        double mx, double my, double mz) {
        super(world, x, y, z, r, g, b, .5F, TEXTURE);
        motionX = mx;
        motionY = my;
        motionZ = mz;
        particleScale *= size;
        particleMaxAge = 3 * lifetime;
        boundingBox.setBB(boundingBox.expand(mx * 10, my * 10, mz * 10));
    }

    @Override
    protected float quadSize() {
        return .1F * particleScale * (particleMaxAge - particleAge + 1) / (float) particleMaxAge;
    }

    @Override
    public void onUpdate() {
        if (particleAge++ >= particleMaxAge) {
            setDead();
            return;
        }
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        posX += motionX;
        posY += motionY;
        posZ += motionZ;
        motionX *= .9F;
        motionY *= .9F;
        motionZ *= .9F;
        if (onGround) {
            motionX *= .7F;
            motionZ *= .7F;
        }
    }
}
