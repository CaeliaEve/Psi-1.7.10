package vazkii.psi.client.core.handler;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.util.IIcon;
import net.minecraftforge.client.event.TextureStitchEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Item atlas sprites are replaced on every resource reload; native item passes own drawing. */
public final class ColorizerTextures {

    private static final Map<String, IIcon> ICONS = new HashMap<>();

    @SubscribeEvent
    public void stitch(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() != 1) return;
        ICONS.clear();
        for (String texture : new String[] { "dye_cannister", "dye_cannister_inside", "dye_cannister_overlay",
            "dye_cannister_special_rainbow", "dye_cannister_special_psi" }) {
            String name = "psi:" + texture;
            ICONS.put(name, event.map.registerIcon(name));
        }
    }

    public static IIcon get(String name) {
        return ICONS.get(name);
    }
}
