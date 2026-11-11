package vazkii.psi.client.fx;

import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

/** Source fullbright wisp grows then shrinks and retains collision without ground drag. */
public final class FXWisp extends PsiParticle {

    private static final ResourceLocation TEXTURE = new ResourceLocation("psi:textures/particle/wisp.png");
    private final float moteScale;
    private final int halfLife;

    public FXWisp(World world, double x, double y, double z, double mx, double my, double mz, float size, float r,
        float g, float b, float maxAgeMultiplier) {
        super(world, x, y, z, r, g, b, .375F, TEXTURE);
        motionX = mx;
        motionY = my;
        motionZ = mz;
        moteScale = (rand.nextFloat() * .5F + .5F) * 2F * size;
        particleMaxAge = (int) (28D / (Math.random() * .3D + .7D) * maxAgeMultiplier);
        halfLife = particleMaxAge / 2;
        noClip = false;
    }

    @Override
    protected float quadSize() {
        float scale = (float) particleAge / (float) halfLife;
        if (scale > 1F) scale = 2F - scale;
        return moteScale * scale * .5F;
    }

    @Override
    public int getBrightnessForRender(float partial) {
        return 0xF000F0;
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
        motionY -= .04D * particleGravity;
        moveEntity(motionX, motionY, motionZ);
        motionX *= .9800000190734863D;
        motionY *= .9800000190734863D;
        motionZ *= .9800000190734863D;
    }
}
