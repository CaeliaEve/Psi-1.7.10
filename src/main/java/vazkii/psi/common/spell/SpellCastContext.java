package vazkii.psi.common.spell;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import vazkii.psi.api.spell.ISpellImmune;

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

    public void verifyEntity(Entity target) {
        if (target == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
        if (ISpellImmune.isImmune(target)) throw new SpellRuntimeException(SpellRuntimeException.IMMUNE_TARGET);
    }

    public boolean isInRadius(Entity target) {
        if (target == null) return false;
        if (target == focalPoint || target == caster) return true;
        double x = target.posX, y = target.posY, z = target.posZ;
        // Route A preserves the focal-world evaluation and uses ordinary legacy coordinates.
        World world = focalPoint.worldObj;
        double dx = x - focalPoint.posX, dy = y - focalPoint.posY, dz = z - focalPoint.posZ;
        return dx * dx + dy * dy + dz * dz <= 1024D;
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
