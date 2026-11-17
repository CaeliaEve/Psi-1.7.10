package vazkii.psi.common.item.base;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.Item;

import cpw.mods.fml.common.registry.GameRegistry;
import vazkii.psi.common.item.component.ItemCADComponent;
import vazkii.psi.common.legacy.cad.CADComponentRegistry;

/** All physical components; dynamic colorizers intentionally have no builtin static definition. */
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
            vazkii.psi.api.cad.CADComponentDefinition definition = loaded.get("psi:" + path);
            boolean empty = path.equals("cad_colorizer_empty");
            Item item = definition.type() == vazkii.psi.api.cad.EnumCADComponent.DYE
                ? new vazkii.psi.common.item.component.ItemCADColorizer(
                    definition.color(),
                    empty ? null : "dye_cannister_inside",
                    !empty)
                : new ItemCADComponent(definition.type());
            item.setUnlocalizedName("psi." + path);
            if (definition.type() != vazkii.psi.api.cad.EnumCADComponent.DYE) {
                item.setTextureName("psi:" + path);
            }
            GameRegistry.registerItem(item, path, "psi");
            ITEMS.put(path, item);
        }
        registerDynamic("cad_colorizer_rainbow", new vazkii.psi.common.item.component.ItemCADColorizerRainbow());
        registerDynamic("cad_colorizer_psi", new vazkii.psi.common.item.component.ItemCADColorizerPsi());
        registered = true;
    }

    private static void registerDynamic(String path, Item item) {
        item.setUnlocalizedName("psi." + path);
        GameRegistry.registerItem(item, path, "psi");
        ITEMS.put(path, item);
    }

    public static Item get(String path) {
        return ITEMS.get(path);
    }

    public static CADComponentRegistry definitions() {
        if (definitions == null) throw new IllegalStateException("CAD components have not been initialized");
        return definitions;
    }
}
