package vazkii.psi.client.core.handler;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.event.TextureStitchEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Item atlas sprites are replaced on every resource reload; native item passes own drawing. */
public final class ColorizerTextures {

    private static final Map<String, IIcon> ICONS = new HashMap<>();
    private static final String DEFAULT_CAD = "psi:cad_assembly_iron";
    private static final String CAD_OVERLAY = "psi:cad_color";

    @SubscribeEvent
    public void stitch(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() != 1) return;
        ICONS.clear();
        for (String texture : new String[] { "dye_cannister", "dye_cannister_inside", "dye_cannister_overlay",
            "dye_cannister_special_rainbow", "dye_cannister_special_psi", "cad_color", "cad_assembly_iron",
            "cad_assembly_gold", "cad_assembly_psimetal", "cad_assembly_ebony_psimetal",
            "cad_assembly_ivory_psimetal", "cad_assembly_creative", "flash_ring", "flash_ring_active" }) {
            String name = "psi:" + texture;
            ICONS.put(name, event.map.registerIcon(name));
        }
    }

    public static IIcon get(String name) {
        return ICONS.get(name);
    }

    public static IIcon cadIcon(ItemStack assembly, int pass) {
        if (pass == 1) return get(CAD_OVERLAY);
        String id = assembly == null ? null : (String) Item.itemRegistry.getNameForObject(assembly.getItem());
        IIcon icon = id != null && id.startsWith("psi:cad_assembly_") ? get(id) : null;
        return icon == null ? get(DEFAULT_CAD) : icon;
    }
}
