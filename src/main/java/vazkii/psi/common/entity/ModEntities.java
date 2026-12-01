package vazkii.psi.common.entity;

import cpw.mods.fml.common.registry.EntityRegistry;
import vazkii.psi.Psi;

/** Legacy entity registrations; IDs are scoped to the Psi mod namespace. */
public final class ModEntities {

    private static boolean registered;

    private ModEntities() {}

    public static synchronized void register() {
        if (registered) return;
        EntityRegistry.registerModEntity(EntitySpellProjectile.class, "spell_projectile", 0, Psi.INSTANCE, 256, 10, true);
        EntityRegistry.registerModEntity(EntitySpellCircle.class, "spell_circle", 1, Psi.INSTANCE, 256, 10, true);
        EntityRegistry.registerModEntity(EntitySpellGrenade.class, "spell_grenade", 2, Psi.INSTANCE, 256, 10, true);
        EntityRegistry.registerModEntity(EntitySpellCharge.class, "spell_charge", 3, Psi.INSTANCE, 256, 10, true);
        EntityRegistry.registerModEntity(EntitySpellMine.class, "spell_mine", 4, Psi.INSTANCE, 256, 10, true);
        registered = true;
    }
}
