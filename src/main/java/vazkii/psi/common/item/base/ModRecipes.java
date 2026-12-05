package vazkii.psi.common.item.base;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;
import net.minecraftforge.oredict.OreDictionary;

import vazkii.psi.common.block.base.ModBasicBlocks;
import vazkii.psi.common.block.base.ModProgrammerBlock;

/**
 * Native 1.7.10 crafting equivalents for Psi's ordinary crafting recipes.
 *
 * CAD trick recipes remain server-side world interactions and are handled by
 * the legacy infusion/trick bridge instead of being silently turned into table
 * recipes.
 */
public final class ModRecipes {

    private static boolean registered;

    private ModRecipes() {}

    public static synchronized void register() {
        if (registered) return;

        registerEquipmentAndUtilityRecipes();
        registerCADParts();
        registerColorizers();
        registerMaterials();
        registerBlocks();
        registerUtilityItems();
        registerBullets();
        DynamicCraftingRecipes.register();
        registered = true;
    }

    private static void registerEquipmentAndUtilityRecipes() {
        shaped(new ItemStack(ModSpellItems.EXOSUIT_CONTROLLER),
            "R", "G", "I",
            'R', "dustRedstone", 'G', "blockGlass", 'I', "ingotPsimetal");

        addSensor(ModSpellItems.SENSOR_LIGHT, "dustGlowstone");
        // 1.7.10 has no prismarine item; a water bucket is the closest native
        // ingredient and keeps the water sensor craftable without a modern tag.
        addSensor(ModSpellItems.SENSOR_WATER, Items.water_bucket);
        addSensor(ModSpellItems.SENSOR_HEAT, Items.fire_charge);
        addSensor(ModSpellItems.SENSOR_STRESS, Items.speckled_melon);
        addSensor(ModSpellItems.SENSOR_TRIGGER, Items.gunpowder);

        shaped(new ItemStack(ModPsimetalItems.EXOSUIT_HELMET),
            "GPG", "P P", 'G', "gemPsigem", 'P', "ingotPsimetal");
        shaped(new ItemStack(ModPsimetalItems.EXOSUIT_CHESTPLATE),
            "P P", "GPG", "PPP", 'G', "gemPsigem", 'P', "ingotPsimetal");
        shaped(new ItemStack(ModPsimetalItems.EXOSUIT_LEGGINGS),
            "GPG", "P P", "P P", 'G', "gemPsigem", 'P', "ingotPsimetal");
        shaped(new ItemStack(ModPsimetalItems.EXOSUIT_BOOTS),
            "G G", "P P", 'G', "gemPsigem", 'P', "ingotPsimetal");

        shaped(new ItemStack(ModPsimetalItems.PSIMETAL_SWORD),
            "P", "G", "I", 'P', "ingotPsimetal", 'G', "gemPsigem", 'I', "ingotIron");
        shaped(new ItemStack(ModPsimetalItems.PSIMETAL_PICKAXE),
            "PGP", " I ", " I ", 'P', "ingotPsimetal", 'G', "gemPsigem", 'I', "ingotIron");
        shaped(new ItemStack(ModPsimetalItems.PSIMETAL_AXE),
            "GP", "PI", " I", 'P', "ingotPsimetal", 'G', "gemPsigem", 'I', "ingotIron");
        shaped(new ItemStack(ModPsimetalItems.PSIMETAL_SHOVEL),
            "GP", " I", " I", 'P', "ingotPsimetal", 'G', "gemPsigem", 'I', "ingotIron");

        shaped(new ItemStack(ModSpellItems.SPELL_DRIVE),
            "I", "R", "I", 'I', "ingotPsimetal", 'R', "dustRedstone");
        shaped(new ItemStack(ModSpellItems.VECTOR_RULER),
            "D", "I", "I", 'D', "dustPsidust", 'I', "ingotIron");
        shaped(new ItemStack(ModSpellItems.FLASH_RING),
            " E ", "EGE", " P ", 'E', "ingotEbonyPsimetal", 'G', "dustGlowstone", 'P', "gemPsigem");
        shaped(new ItemStack(ModBookItems.ENCYCLOPAEDIA),
            "PBP", "BGB", "PBP", 'P', "ingotPsimetal", 'B', Items.book, 'G', "gemPsigem");
    }

    private static void addSensor(Object result, Object middle) {
        ItemStack output = result instanceof ItemStack ? ((ItemStack) result).copy() : new ItemStack((Item) result);
        shaped(output,
            " I ", "IMR", " R ", 'I', "ingotPsimetal", 'M', middle, 'R', "ingotIron");
    }

    private static void registerCADParts() {
        shaped(component("cad_battery_basic"), "I", "D", "G", 'I', "ingotIron", 'D', "dustPsidust", 'G', "ingotGold");
        shaped(component("cad_battery_extended"), "I", "D", "G", 'I', "ingotIron", 'D', "ingotPsimetal", 'G', "ingotGold");
        shaped(component("cad_battery_ultradense"), "I", "D", "G", 'I', "ingotIron", 'D', "gemPsigem", 'G', "ingotGold");

        shaped(component("cad_core_basic"), " I ", "IDI", " I ", 'I', "ingotIron", 'D', "dustPsidust");
        shaped(component("cad_core_conductive"), " I ", "IDI", " I ", 'I', "ingotPsimetal", 'D', "dustGlowstone");
        shaped(component("cad_core_overclocked"), " I ", "IDI", " I ", 'I', "ingotPsimetal", 'D', "dustRedstone");
        shaped(component("cad_core_hyperclocked"), " G ", "IDI", " G ", 'I', "ingotPsimetal", 'D', "dustRedstone", 'G', "gemPsigem");
        shaped(component("cad_core_radiative"), " G ", "IDI", " G ", 'I', "ingotPsimetal", 'D', "dustGlowstone", 'G', "gemPsigem");

        shaped(component("cad_socket_basic"), "DI ", "I  ", 'D', "dustPsidust", 'I', "ingotIron");
        shaped(component("cad_socket_large"), "DI ", "I  ", 'D', "dustGlowstone", 'I', "ingotPsimetal");
        shaped(component("cad_socket_signaling"), "DI ", "I  ", 'D', "dustRedstone", 'I', "ingotPsimetal");
        shaped(component("cad_socket_huge"), "DI ", "IG ", 'D', "dustGlowstone", 'I', "ingotPsimetal", 'G', "gemPsigem");
        shaped(component("cad_socket_transmissive"), "DI ", "IG ", 'D', "dustRedstone", 'I', "ingotPsimetal", 'G', "gemPsigem");
    }

    private static void registerColorizers() {
        String[] names = {
            "black", "red", "green", "brown", "blue", "purple", "cyan", "light_gray", "gray", "pink", "lime",
            "yellow", "light_blue", "magenta", "orange", "white"
        };
        for (int metadata = 0; metadata < names.length; metadata++) {
            shaped(component("cad_colorizer_" + names[metadata]), " D ", "GCG", " I ",
                'D', "dustPsidust", 'G', Blocks.glass, 'C', dye(metadata), 'I', "ingotIron");
        }
        shaped(component("cad_colorizer_empty"), " D ", "G G", " I ",
            'D', "dustPsidust", 'G', Blocks.glass, 'I', "ingotIron");
        // 1.7.10 has no prismarine crystals; use glowstone dust as the luminous ingredient.
        shaped(component("cad_colorizer_rainbow"), " D ", "GCG", " I ",
            'D', "dustPsidust", 'G', Blocks.glass, 'C', "dustGlowstone", 'I', "ingotIron");
        shaped(component("cad_colorizer_psi"), " D ", "GCG", " I ",
            'D', "dustPsidust", 'G', Blocks.glass, 'C', "dustPsidust", 'I', "ingotIron");
    }

    private static void registerMaterials() {
        shaped(new ItemStack(ModBasicBlocks.PSIDUST_BLOCK), "III", "III", "III", 'I', "dustPsidust");
        shaped(new ItemStack(ModBasicBlocks.PSIMETAL_BLOCK), "III", "III", "III", 'I', "ingotPsimetal");
        shaped(new ItemStack(ModBasicBlocks.PSIGEM_BLOCK), "III", "III", "III", 'I', "gemPsigem");
        shaped(new ItemStack(ModBasicBlocks.EBONY_PSIMETAL_BLOCK), "III", "III", "III", 'I', "ingotEbonyPsimetal");
        shaped(new ItemStack(ModBasicBlocks.IVORY_PSIMETAL_BLOCK), "III", "III", "III", 'I', "ingotIvoryPsimetal");

        shapeless(new ItemStack(ModPsiItems.PSIDUST, 9), new ItemStack(ModBasicBlocks.PSIDUST_BLOCK));
        shapeless(new ItemStack(ModPsiItems.PSIMETAL, 9), new ItemStack(ModBasicBlocks.PSIMETAL_BLOCK));
        shapeless(new ItemStack(ModPsiItems.PSIGEM, 9), new ItemStack(ModBasicBlocks.PSIGEM_BLOCK));
        shapeless(new ItemStack(ModPsiItems.EBONY_PSIMETAL, 9), new ItemStack(ModBasicBlocks.EBONY_PSIMETAL_BLOCK));
        shapeless(new ItemStack(ModPsiItems.IVORY_PSIMETAL, 9), new ItemStack(ModBasicBlocks.IVORY_PSIMETAL_BLOCK));
    }

    private static void registerBlocks() {
        shaped(new ItemStack(ModBasicBlocks.BLACK_PSIMETAL_PLATE), " C ", "CIC", " C ", 'C',
            new ItemStack(Items.coal, 1, OreDictionary.WILDCARD_VALUE), 'I', "ingotPsimetal");
        shaped(new ItemStack(ModBasicBlocks.WHITE_PSIMETAL_PLATE), " C ", "CIC", " C ", 'C', "gemQuartz", 'I', "ingotPsimetal");
        shapeless(new ItemStack(ModBasicBlocks.LIT_BLACK_PSIMETAL_PLATE), "dustGlowstone", new ItemStack(ModBasicBlocks.BLACK_PSIMETAL_PLATE));
        shapeless(new ItemStack(ModBasicBlocks.LIT_WHITE_PSIMETAL_PLATE), "dustGlowstone", new ItemStack(ModBasicBlocks.WHITE_PSIMETAL_PLATE));
    }

    private static void registerUtilityItems() {
        shaped(new ItemStack(ModProgrammerBlock.BLOCK), "IDI", "I I", " I ", 'I', "ingotIron", 'D', "dustPsidust");
        shaped(new ItemStack(ModSpellItems.DETONATOR),
            " B ", "IPI", 'B', Blocks.stone_button, 'I', "ingotIron", 'P', "dustPsidust");
    }

    private static void registerBullets() {
        shaped(new ItemStack(ModSpellItems.SPELL_BULLET), "ID", 'I', "ingotIron", 'D', "dustPsidust");
        shaped(new ItemStack(ModSpellItems.SPELL_BULLET_PROJECTILE), "AID", 'A', Items.arrow, 'I', "ingotIron", 'D', "dustPsidust");
        shaped(new ItemStack(ModSpellItems.SPELL_BULLET_LOOP), "AID", 'A', Items.string, 'I', "ingotIron", 'D', "dustPsidust");
        shaped(new ItemStack(ModSpellItems.SPELL_BULLET_CIRCLE), "AID", 'A', Items.slime_ball, 'I', "ingotIron", 'D', "dustPsidust");
        shaped(new ItemStack(ModSpellItems.SPELL_BULLET_GRENADE), "AID", 'A', Items.gunpowder, 'I', "ingotIron", 'D', "dustPsidust");
        shaped(new ItemStack(ModSpellItems.SPELL_BULLET_CHARGE), "AID", 'A', "dustRedstone", 'I', "ingotIron", 'D', "dustPsidust");
        shaped(new ItemStack(ModSpellItems.SPELL_BULLET_MINE), "AID", 'A', Blocks.stone_button, 'I', "ingotIron", 'D', "dustPsidust");
    }

    private static ItemStack component(String path) {
        Item item = ModCADComponents.get(path);
        if (item == null) throw new IllegalStateException("Missing CAD component item: " + path);
        return new ItemStack(item);
    }

    private static ItemStack dye(int metadata) {
        return new ItemStack(Items.dye, 1, metadata);
    }

    private static void shaped(ItemStack output, Object... recipe) {
        GameRegistry.addRecipe(new ShapedOreRecipe(output, recipe));
    }

    private static void shapeless(ItemStack output, Object... ingredients) {
        GameRegistry.addRecipe(new ShapelessOreRecipe(output, ingredients));
    }
}
