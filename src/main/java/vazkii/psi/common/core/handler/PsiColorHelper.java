package vazkii.psi.common.core.handler;

import net.minecraft.util.MathHelper;

import vazkii.psi.Psi;

/** Source palette animation using the native sine lookup table and proxy clock. */
public final class PsiColorHelper {

    private PsiColorHelper() {}

    public static int slide(int[] colors, float speed) {
        int count = colors.length;
        double time = (Psi.proxy.colorizerTime() * speed * count / Math.PI) % count;
        int phase = (int) time;
        double delta = time - phase;
        if (delta == 0) return colors[phase];
        int next = (phase + 1) % count;
        float shift = (1 - MathHelper.cos((float) (delta * Math.PI))) / 2;
        int red = (int) (((colors[phase] >> 16) & 0xFF) * (1 - shift) + ((colors[next] >> 16) & 0xFF) * shift);
        int green = (int) (((colors[phase] >> 8) & 0xFF) * (1 - shift) + ((colors[next] >> 8) & 0xFF) * shift);
        int blue = (int) ((colors[phase] & 0xFF) * (1 - shift) + (colors[next] & 0xFF) * shift);
        return 0xFF000000 | (red << 16) | (green << 8) | blue;
    }
}
