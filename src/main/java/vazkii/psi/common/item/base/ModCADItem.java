package vazkii.psi.common.item.base;

import cpw.mods.fml.common.registry.GameRegistry;
import vazkii.psi.common.item.ItemCAD;

public final class ModCADItem {

    public static final ItemCAD CAD = new ItemCAD();
    private static boolean registered;

    private ModCADItem() {}

    public static synchronized void register() {
        if (registered) return;
        GameRegistry.registerItem(CAD.setCreativeTab(PsiCreativeTab.INSTANCE), "cad", "psi");
        registered = true;
    }
}
