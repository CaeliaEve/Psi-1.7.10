package vazkii.psi.common.item.base;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.Item;

import cpw.mods.fml.common.registry.GameRegistry;
import vazkii.psi.common.item.component.ItemCADComponent;
import vazkii.psi.common.legacy.cad.CADComponentRegistry;

/** Physical static components only. Dynamic Rainbow and Psi colorizers remain future work. */
public final class ModCADComponents {

    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private static CADComponentRegistry definitions;
    private static boolean registered;

    private ModCADComponents() {}

    public static synchronized void register() {
        if (registered) return;
        CADComponentRegistry loaded = CADComponentRegistry.loadBuiltin();
        definitions = loaded;
        for (String path : CADComponentRegistry.builtinPaths()) {
            Item item = new ItemCADComponent(
                loaded.get("psi:" + path)
                    .type()).setUnlocalizedName("psi." + path);
            GameRegistry.registerItem(item, path, "psi");
            ITEMS.put(path, item);
        }
        registered = true;
    }

    public static Item get(String path) {
        return ITEMS.get(path);
    }

    public static CADComponentRegistry definitions() {
        if (definitions == null) throw new IllegalStateException("CAD components have not been initialized");
        return definitions;
    }
}
