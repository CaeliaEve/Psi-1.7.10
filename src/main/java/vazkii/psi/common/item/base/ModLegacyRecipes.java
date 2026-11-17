package vazkii.psi.common.item.base;

import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.ShapedOreRecipe;
import vazkii.psi.api.exosuit.IExosuitSensor;
import vazkii.psi.api.exosuit.ISensorHoldable;
import vazkii.psi.common.block.base.ModBasicBlocks;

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
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModSpellItems.DETONATOR),
            " B ", "IPI", 'B', "stoneButton", 'I', "ingotIron", 'P', "dustPsidust"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModSpellItems.VECTOR_RULER),
            "D", "I", "I", 'D', "dustPsidust", 'I', "ingotIron"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModSpellItems.FLASH_RING),
            " E ", "EGE", " P ", 'E', "ingotEbonyPsimetal", 'G', "dustGlowstone", 'P', "gemPsigem"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModBookItems.ENCYCLOPAEDIA),
            "PBP", "BGB", "PBP", 'P', "ingotPsimetal", 'B', Items.book, 'G', "gemPsigem"));

        addSensorAttachRemoveRecipes();
        addBlockCompressionRecipes();
        registered = true;
    }

    private static void addSensor(Object result, Object middle) {
        ItemStack output = result instanceof ItemStack ? ((ItemStack) result).copy() : new ItemStack((Item) result);
        GameRegistry.addRecipe(new ShapedOreRecipe(output,
            " I ", "IMR", " R ", 'I', "ingotPsimetal", 'M', middle, 'R', "ingotIron"));
    }

    private static void addSensorAttachRemoveRecipes() {
        GameRegistry.addRecipe(new SensorAttachRecipe());
        GameRegistry.addRecipe(new SensorRemoveRecipe());
    }

    private static void addBlockCompressionRecipes() {
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModBasicBlocks.PSIDUST_BLOCK),
            "III", "III", "III", 'I', "dustPsidust"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModBasicBlocks.PSIMETAL_BLOCK),
            "III", "III", "III", 'I', "ingotPsimetal"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModBasicBlocks.PSIGEM_BLOCK),
            "III", "III", "III", 'I', "gemPsigem"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModBasicBlocks.EBONY_PSIMETAL_BLOCK),
            "III", "III", "III", 'I', "ingotEbonyPsimetal"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModBasicBlocks.IVORY_PSIMETAL_BLOCK),
            "III", "III", "III", 'I', "ingotIvoryPsimetal"));
    }

    private static boolean empty(ItemStack stack) {
        return stack == null || stack.stackSize <= 0 || stack.getItem() == null;
    }

    private static final class SensorAttachRecipe implements IRecipe {

        @Override
        public boolean matches(InventoryCrafting inv, World world) {
            boolean target = false;
            boolean sensor = false;
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack stack = inv.getStackInSlot(i);
                if (empty(stack)) continue;
                if (stack.getItem() instanceof ISensorHoldable
                    && ((ISensorHoldable) stack.getItem()).getSensor(stack) == null) {
                    if (target) return false;
                    target = true;
                } else if (stack.getItem() instanceof IExosuitSensor) {
                    if (sensor) return false;
                    sensor = true;
                } else return false;
            }
            return target && sensor;
        }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting inv) {
            ItemStack target = null;
            ItemStack sensor = null;
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack stack = inv.getStackInSlot(i);
                if (empty(stack)) continue;
                if (stack.getItem() instanceof IExosuitSensor) sensor = stack;
                else target = stack;
            }
            if (target == null || sensor == null) return null;
            ItemStack result = target.copy();
            ((ISensorHoldable) result.getItem()).setSensor(result, sensor.copy());
            return result;
        }

        @Override
        public int getRecipeSize() { return 2; }

        @Override
        public ItemStack getRecipeOutput() {
            return new ItemStack(ModPsimetalItems.EXOSUIT_HELMET);
        }
    }

    private static final class SensorRemoveRecipe implements IRecipe {

        @Override
        public boolean matches(InventoryCrafting inv, World world) {
            ItemStack target = null;
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack stack = inv.getStackInSlot(i);
                if (empty(stack)) continue;
                if (target != null || !(stack.getItem() instanceof ISensorHoldable)
                    || ((ISensorHoldable) stack.getItem()).getSensor(stack) == null) return false;
                target = stack;
            }
            return target != null;
        }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting inv) {
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack stack = inv.getStackInSlot(i);
                if (!empty(stack) && stack.getItem() instanceof ISensorHoldable) {
                    ItemStack result = stack.copy();
                    ((ISensorHoldable) result.getItem()).setSensor(result, null);
                    return result;
                }
            }
            return null;
        }

        @Override
        public int getRecipeSize() { return 1; }

        @Override
        public ItemStack getRecipeOutput() {
            return new ItemStack(ModPsimetalItems.EXOSUIT_HELMET);
        }
    }
}
