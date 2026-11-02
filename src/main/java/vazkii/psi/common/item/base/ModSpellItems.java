package vazkii.psi.common.item.base;

import cpw.mods.fml.common.registry.GameRegistry;
import vazkii.psi.common.item.ItemSpellBullet;
import vazkii.psi.common.item.ItemSpellDrive;

public final class ModSpellItems {

    public static final ItemSpellBullet SPELL_BULLET = new ItemSpellBullet();
    public static final ItemSpellDrive SPELL_DRIVE = new ItemSpellDrive();
    private static boolean registered;

    private ModSpellItems() {}

    public static synchronized void register() {
        if (registered) return;
        GameRegistry.registerItem(SPELL_BULLET, "spell_bullet", "psi");
        GameRegistry.registerItem(SPELL_DRIVE, "spell_drive", "psi");
        registered = true;
    }
}
