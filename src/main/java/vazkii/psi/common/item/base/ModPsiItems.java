package vazkii.psi.common.item.base;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;

/** Material items produced by Psi's crafting tricks. */
public final class ModPsiItems {

    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();

    public static final Item PSIDUST = material("psidust");
    public static final Item PSIMETAL = material("psimetal");
    public static final Item PSIGEM = material("psigem");
    public static final Item EBONY_SUBSTANCE = material("ebony_substance");
    public static final Item IVORY_SUBSTANCE = material("ivory_substance");
    public static final Item EBONY_PSIMETAL = material("ebony_psimetal");
    public static final Item IVORY_PSIMETAL = material("ivory_psimetal");
    private static boolean registered;

    private ModPsiItems() {}

    private static Item material(String path) {
        Item item = new Item();
        item.setMaxStackSize(64);
        item.setUnlocalizedName("psi." + path);
        item.setTextureName("psi:" + path);
        ITEMS.put(path, item);
        return item;
    }

    public static synchronized void register() {
        if (registered) return;
        for (Map.Entry<String, Item> entry : ITEMS.entrySet()) {
            GameRegistry.registerItem(entry.getValue().setCreativeTab(PsiCreativeTab.INSTANCE), entry.getKey(), "psi");
        }
        OreDictionary.registerOre("dustPsidust", new ItemStack(PSIDUST));
        OreDictionary.registerOre("ingotPsimetal", new ItemStack(PSIMETAL));
        OreDictionary.registerOre("gemPsigem", new ItemStack(PSIGEM));
        OreDictionary.registerOre("ingotEbonyPsimetal", new ItemStack(EBONY_PSIMETAL));
        OreDictionary.registerOre("ingotIvoryPsimetal", new ItemStack(IVORY_PSIMETAL));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(EBONY_PSIMETAL), "SSS", "SIS", "SSS",
            'S', EBONY_SUBSTANCE, 'I', "ingotPsimetal"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(IVORY_PSIMETAL), "SSS", "SIS", "SSS",
            'S', IVORY_SUBSTANCE, 'I', "ingotPsimetal"));
        registered = true;
    }

    public static Item get(String path) {
        return ITEMS.get(path);
    }
}
