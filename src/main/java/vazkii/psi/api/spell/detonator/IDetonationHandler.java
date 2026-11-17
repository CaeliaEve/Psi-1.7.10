package vazkii.psi.api.spell.detonator;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import vazkii.psi.api.internal.Vector3;

/**
 * Legacy detonation contract for spell charges and compatible entities.
 *
 * <p>The modern capability lookup is represented by a direct interface in the
 * 1.7.10 backport. Objects that do not expose a locus are ignored by the
 * detonation trick.</p>
 */
public interface IDetonationHandler {

    default Vector3 objectLocus() {
        return null;
    }

    void detonate();

    /** Detonates compatible loaded entities in the same radius used by the Detonate trick. */
    static void performDetonation(World world, EntityPlayer player) {
        if (world == null || player == null || world.isRemote) return;
        double radius = 32D;
        double limit = radius * radius;
        for (Object value : world.loadedEntityList) {
            if (!(value instanceof Entity) || !(value instanceof IDetonationHandler)) continue;
            Entity entity = (Entity) value;
            IDetonationHandler handler = (IDetonationHandler) entity;
            Vector3 locus = handler.objectLocus();
            if (locus == null) locus = Vector3.fromEntity(entity);
            double dx = locus.x - player.posX, dy = locus.y - player.posY, dz = locus.z - player.posZ;
            if (dx * dx + dy * dy + dz * dz <= limit) handler.detonate();
        }
    }
}
