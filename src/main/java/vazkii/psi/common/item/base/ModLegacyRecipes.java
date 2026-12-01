package vazkii.psi.common.item.base;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.ShapedOreRecipe;

/** Legacy Forge crafting surface for the exosuit and utility item set. */
public final class ModLegacyRecipes {

    private static boolean registered;

    private ModLegacyRecipes() {}

    public static synchronized void register() {
        if (registered) return;

        GameRegistry.addRecipe(new ShapedOreRecipe(
            new ItemStack(ModSpellItems.EXOSUIT_CONTROLLER),
            "R", "G", "I",
            'R', "dustRedstone", 'G', "blockGlass", 'I', "ingotPsimetal"));

        addSensor(ModSpellItems.SENSOR_LIGHT, "dustGlowstone");
        // 1.7.10 has no prismarine item; a water bucket is the closest native
        // ingredient and keeps the water sensor craftable without a modern tag.
        addSensor(ModSpellItems.SENSOR_WATER, Items.water_bucket);
        addSensor(ModSpellItems.SENSOR_HEAT, Items.fire_charge);
        addSensor(ModSpellItems.SENSOR_STRESS, Items.speckled_melon);
        addSensor(ModSpellItems.SENSOR_TRIGGER, Items.gunpowder);

        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModPsimetalItems.EXOSUIT_HELMET),
            "GPG", "P P", 'G', "gemPsigem", 'P', "ingotPsimetal"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModPsimetalItems.EXOSUIT_CHESTPLATE),
            "P P", "GPG", "PPP", 'G', "gemPsigem", 'P', "ingotPsimetal"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModPsimetalItems.EXOSUIT_LEGGINGS),
            "GPG", "P P", "P P", 'G', "gemPsigem", 'P', "ingotPsimetal"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModPsimetalItems.EXOSUIT_BOOTS),
            "G G", "P P", 'G', "gemPsigem", 'P', "ingotPsimetal"));

        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModPsimetalItems.PSIMETAL_SWORD),
            "P", "G", "I", 'P', "ingotPsimetal", 'G', "gemPsigem", 'I', "ingotIron"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModPsimetalItems.PSIMETAL_PICKAXE),
            "PGP", " I ", " I ", 'P', "ingotPsimetal", 'G', "gemPsigem", 'I', "ingotIron"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModPsimetalItems.PSIMETAL_AXE),
            "GP", "PI", " I", 'P', "ingotPsimetal", 'G', "gemPsigem", 'I', "ingotIron"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModPsimetalItems.PSIMETAL_SHOVEL),
            "GP", " I", " I", 'P', "ingotPsimetal", 'G', "gemPsigem", 'I', "ingotIron"));

        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModSpellItems.SPELL_DRIVE),
            "I", "R", "I", 'I', "ingotPsimetal", 'R', "dustRedstone"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModSpellItems.VECTOR_RULER),
            "D", "I", "I", 'D', "dustPsidust", 'I', "ingotIron"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModSpellItems.FLASH_RING),
            " E ", "EGE", " P ", 'E', "ingotEbonyPsimetal", 'G', "dustGlowstone", 'P', "gemPsigem"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModBookItems.ENCYCLOPAEDIA),
            "PBP", "BGB", "PBP", 'P', "ingotPsimetal", 'B', Items.book, 'G', "gemPsigem"));

        registered = true;
    }

    private static void addSensor(Object result, Object middle) {
        ItemStack output = result instanceof ItemStack ? ((ItemStack) result).copy() : new ItemStack((Item) result);
        GameRegistry.addRecipe(new ShapedOreRecipe(output,
            " I ", "IMR", " R ", 'I', "ingotPsimetal", 'M', middle, 'R', "ingotIron"));
    }

}
