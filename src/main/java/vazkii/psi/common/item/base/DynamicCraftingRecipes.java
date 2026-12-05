package vazkii.psi.common.item.base;

import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.ItemCraftedEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import vazkii.psi.api.exosuit.IExosuitSensor;
import vazkii.psi.api.exosuit.ISensorHoldable;
import vazkii.psi.common.item.ItemSpellBullet;
import vazkii.psi.common.item.ItemSpellDrive;
import vazkii.psi.common.legacy.spell.SpellDocument;

/** Crafting recipes whose result depends on the input stacks' data. */
public final class DynamicCraftingRecipes {

    private final DynamicRecipe spellCopy = new DynamicRecipe(2, DynamicCraftingRecipes::copySpell);
    private final DynamicRecipe sensorRemove = new DynamicRecipe(1, DynamicCraftingRecipes::removeSensor);

    private DynamicCraftingRecipes() {}

    static void register() {
        DynamicCraftingRecipes recipes = new DynamicCraftingRecipes();
        GameRegistry.addRecipe(new DynamicRecipe(2, DynamicCraftingRecipes::attachSensor));
        GameRegistry.addRecipe(recipes.sensorRemove);
        GameRegistry.addRecipe(recipes.spellCopy);
        FMLCommonHandler.instance().bus().register(recipes);
    }

    @SubscribeEvent
    public void returnRecipeRemainder(ItemCraftedEvent event) {
        if (event.player.worldObj.isRemote || event.crafting == null
            || !(event.craftMatrix instanceof InventoryCrafting)) return;
        InventoryCrafting grid = (InventoryCrafting) event.craftMatrix;
        Result result = spellCopy.resolve(grid);
        if (result == null) result = sensorRemove.resolve(grid);
        if (result == null || !result.output.isItemEqual(event.crafting)
            || !ItemStack.areItemStackTagsEqual(result.output, event.crafting)) return;

        // Forge 1.7.10 fires this before consuming inputs and has no recipe-specific remainder hook.
        ItemStack remainder = result.remainder;
        if (!event.player.inventory.addItemStackToInventory(remainder)) {
            event.player.dropPlayerItemWithRandomChoice(remainder, false);
        }
    }

    private static Result copySpell(ItemStack first, ItemStack second) {
        if (!isSpellMedium(first) || !isSpellMedium(second)) return null;
        SpellDocument firstSpell;
        SpellDocument secondSpell;
        try {
            firstSpell = ItemSpellDrive.getSpell(first);
            secondSpell = ItemSpellDrive.getSpell(second);
        } catch (IllegalArgumentException invalidSpell) {
            return null;
        }
        if ((firstSpell == null) == (secondSpell == null)) return null;

        ItemStack source = firstSpell == null ? second : first;
        ItemStack target = firstSpell == null ? first : second;
        // Copies between drives and between a drive and a bullet are supported.
        if (!(source.getItem() instanceof ItemSpellDrive) && !(target.getItem() instanceof ItemSpellDrive)) return null;
        ItemStack result = single(target);
        ItemSpellDrive.copySpell(source, result);
        return new Result(result, single(source));
    }

    private static boolean isSpellMedium(ItemStack stack) {
        return stack.getItem() instanceof ItemSpellDrive || stack.getItem() instanceof ItemSpellBullet;
    }

    private static Result attachSensor(ItemStack first, ItemStack second) {
        ItemStack sensor = first.getItem() instanceof IExosuitSensor ? first : second;
        ItemStack target = sensor == first ? second : first;
        if (!(sensor.getItem() instanceof IExosuitSensor) || !(target.getItem() instanceof ISensorHoldable)) return null;
        ISensorHoldable holdable = (ISensorHoldable) target.getItem();
        if (holdable.getSensor(target) != null) return null;
        ItemStack result = single(target);
        holdable.setSensor(result, single(sensor));
        return new Result(result, null);
    }

    private static Result removeSensor(ItemStack target, ItemStack unused) {
        if (!(target.getItem() instanceof ISensorHoldable)) return null;
        ISensorHoldable holdable = (ISensorHoldable) target.getItem();
        ItemStack sensor = holdable.getSensor(target);
        if (sensor == null || sensor.stackSize <= 0 || !(sensor.getItem() instanceof IExosuitSensor)) return null;
        ItemStack result = single(target);
        holdable.setSensor(result, null);
        return new Result(result, single(sensor));
    }

    private static ItemStack single(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.stackSize = 1;
        return copy;
    }

    private interface Resolver {

        Result apply(ItemStack first, ItemStack second);
    }

    private static final class Result {

        private final ItemStack output;
        private final ItemStack remainder;

        private Result(ItemStack output, ItemStack remainder) {
            this.output = output;
            this.remainder = remainder;
        }
    }

    private static final class DynamicRecipe implements IRecipe {

        private final int size;
        private final Resolver resolver;

        private DynamicRecipe(int size, Resolver resolver) {
            this.size = size;
            this.resolver = resolver;
        }

        private Result resolve(InventoryCrafting grid) {
            ItemStack first = null;
            ItemStack second = null;
            int count = 0;
            for (int i = 0; i < grid.getSizeInventory(); i++) {
                ItemStack stack = grid.getStackInSlot(i);
                if (stack == null || stack.stackSize <= 0 || stack.getItem() == null) continue;
                if (++count > size) return null;
                if (count == 1) first = stack;
                else second = stack;
            }
            return count == size ? resolver.apply(first, second) : null;
        }

        @Override
        public boolean matches(InventoryCrafting grid, World world) {
            return resolve(grid) != null;
        }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting grid) {
            Result result = resolve(grid);
            return result == null ? null : result.output;
        }

        @Override
        public int getRecipeSize() {
            return size;
        }

        @Override
        public ItemStack getRecipeOutput() {
            return null;
        }
    }
}
