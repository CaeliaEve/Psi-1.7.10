package vazkii.psi.common.spell;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

public final class SpellCastContext {

    public static final SpellCastContext EMPTY = new SpellCastContext(null, null, 0);

    private final EntityPlayer caster;
    private final Entity focalPoint;
    private final int loopcastIndex;

    public SpellCastContext(EntityPlayer caster) {
        this(caster, caster, 0);
    }

    public SpellCastContext(EntityPlayer caster, Entity focalPoint, int loopcastIndex) {
        this.caster = caster;
        this.focalPoint = focalPoint;
        this.loopcastIndex = loopcastIndex;
    }

    public EntityPlayer caster() {
        return caster;
    }

    public Entity focalPoint() {
        return focalPoint;
    }

    public int loopcastIndex() {
        return loopcastIndex;
    }
}
