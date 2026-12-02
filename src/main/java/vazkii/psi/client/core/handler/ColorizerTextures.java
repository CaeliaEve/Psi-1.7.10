package vazkii.psi.client.core.handler;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.event.TextureStitchEvent;

import com.gtnewhorizon.gtnhlib.client.model.loading.TexHelper.BaseCheckedTex;

import cpw.mods.fml.common.eventhandler.EventPriority;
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
            "cad_assembly_ivory_psimetal", "cad_assembly_creative", "flash_ring", "flash_ring_active",
            "exosuit_sensor", "exosuit_sensor_overlay", "psimetal_exosuit_helmet", "psimetal_exosuit_helmet_sensor",
            "spell_bullet_active", "spell_bullet_projectile_active", "spell_bullet_loop_active",
            "spell_bullet_circle_active", "spell_bullet_grenade_active", "spell_bullet_charge_active",
            "spell_bullet_mine_active" }) {
            String name = "psi:" + texture;
            ICONS.put(name, event.map.registerIcon(name));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void fixAngelicaTestBlock(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() != 0) return;
        TextureAtlasSprite sprite = event.map.getTextureExtry("angelica:test_block");
        // Angelica 2.2.29's test model omits "blocks/". After GTNHLib registers it,
        // let the block atlas supply that prefix while keeping the model's sprite key.
        if (sprite instanceof BaseCheckedTex) ((BaseCheckedTex) sprite).nhlib$setHasBase(true);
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
