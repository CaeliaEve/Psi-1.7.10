package vazkii.psi.common.item.base;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraftforge.common.util.EnumHelper;

import vazkii.psi.common.item.armor.ItemPsimetalExosuitBoots;
import vazkii.psi.common.item.armor.ItemPsimetalExosuitChestplate;
import vazkii.psi.common.item.armor.ItemPsimetalExosuitHelmet;
import vazkii.psi.common.item.armor.ItemPsimetalExosuitLeggings;
import vazkii.psi.common.item.tool.ItemPsimetalAxe;
import vazkii.psi.common.item.tool.ItemPsimetalPickaxe;
import vazkii.psi.common.item.tool.ItemPsimetalShovel;
import vazkii.psi.common.item.tool.ItemPsimetalSword;

/** Psimetal tools and exosuit armor with legacy Forge registrations. */
public final class ModPsimetalItems {

    private static final Item.ToolMaterial TOOL_MATERIAL = EnumHelper.addToolMaterial("PSIMETAL", 3, 2048, 12F, 4F, 30);
    private static final ItemArmor.ArmorMaterial ARMOR_MATERIAL = EnumHelper.addArmorMaterial(
        "PSIMETAL",
        25,
        new int[] { 3, 8, 6, 3 },
        30);

    public static final ItemPsimetalShovel PSIMETAL_SHOVEL = new ItemPsimetalShovel(TOOL_MATERIAL);
    public static final ItemPsimetalPickaxe PSIMETAL_PICKAXE = new ItemPsimetalPickaxe(TOOL_MATERIAL);
    public static final ItemPsimetalAxe PSIMETAL_AXE = new ItemPsimetalAxe(TOOL_MATERIAL);
    public static final ItemPsimetalSword PSIMETAL_SWORD = new ItemPsimetalSword(TOOL_MATERIAL);
    public static final ItemPsimetalExosuitHelmet EXOSUIT_HELMET = new ItemPsimetalExosuitHelmet(ARMOR_MATERIAL, 2);
    public static final ItemPsimetalExosuitChestplate EXOSUIT_CHESTPLATE = new ItemPsimetalExosuitChestplate(
        ARMOR_MATERIAL,
        2);
    public static final ItemPsimetalExosuitLeggings EXOSUIT_LEGGINGS = new ItemPsimetalExosuitLeggings(ARMOR_MATERIAL, 2);
    public static final ItemPsimetalExosuitBoots EXOSUIT_BOOTS = new ItemPsimetalExosuitBoots(ARMOR_MATERIAL, 2);
    private static boolean registered;

    private ModPsimetalItems() {}

    public static synchronized void register() {
        if (registered) return;
        register(PSIMETAL_SHOVEL, "psimetal_shovel");
        register(PSIMETAL_PICKAXE, "psimetal_pickaxe");
        register(PSIMETAL_AXE, "psimetal_axe");
        register(PSIMETAL_SWORD, "psimetal_sword");
        register(EXOSUIT_HELMET, "psimetal_exosuit_helmet");
        register(EXOSUIT_CHESTPLATE, "psimetal_exosuit_chestplate");
        register(EXOSUIT_LEGGINGS, "psimetal_exosuit_leggings");
        register(EXOSUIT_BOOTS, "psimetal_exosuit_boots");
        registered = true;
    }

    private static void register(Item item, String path) {
        GameRegistry.registerItem(item, path, "psi");
    }
}
