package vazkii.psi.common.legacy.player;

import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.ai.attributes.RangedAttribute;
import net.minecraft.entity.player.EntityPlayer;

/** Real watched attributes, independent of the player's persisted energy balance. */
public final class PsiPlayerAttributes {

    public static final IAttribute TOTAL_PSI = new RangedAttribute("psi.total_psi", 5000, 0, Integer.MAX_VALUE)
        .setShouldWatch(true);
    public static final IAttribute REGEN = new RangedAttribute("psi.regen", 25, 0, Integer.MAX_VALUE)
        .setShouldWatch(true);

    private PsiPlayerAttributes() {}

    public static void register(EntityPlayer player) {
        for (IAttribute attribute : new IAttribute[] { TOTAL_PSI, REGEN }) {
            if (player.getEntityAttribute(attribute) == null) player.getAttributeMap()
                .registerAttribute(attribute);
        }
    }

    public static int totalPsi(EntityPlayer player) {
        return value(player, TOTAL_PSI);
    }

    public static int regenPerTick(EntityPlayer player) {
        return value(player, REGEN);
    }

    private static int value(EntityPlayer player, IAttribute attribute) {
        IAttributeInstance instance = player == null ? null : player.getEntityAttribute(attribute);
        return (int) (instance == null ? attribute.getDefaultValue() : instance.getAttributeValue());
    }
}
