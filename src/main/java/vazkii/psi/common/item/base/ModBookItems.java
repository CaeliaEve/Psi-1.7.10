package vazkii.psi.common.item.base;

import cpw.mods.fml.common.registry.GameRegistry;
import vazkii.psi.common.item.ItemEncyclopaedia;

/** Book item and registration surface for the native 1.7.10 guide. */
public final class ModBookItems {

    public static final ItemEncyclopaedia ENCYCLOPAEDIA = new ItemEncyclopaedia();
    private static boolean registered;

    private ModBookItems() {}

    public static synchronized void register() {
        if (registered) return;
        GameRegistry.registerItem(ENCYCLOPAEDIA.setCreativeTab(PsiCreativeTab.INSTANCE), "encyclopaedia_psionica", "psi");
        registered = true;
    }
}
