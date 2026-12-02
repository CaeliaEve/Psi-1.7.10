package vazkii.psi.api.cad;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import vazkii.psi.common.item.base.ModCADComponents;

/** Registry definitions take precedence over the legacy item interface. Reads never create NBT. */
public final class CADComponentLookup {

    private CADComponentLookup() {}

    private static boolean empty(ItemStack stack) {
        return stack == null || stack.stackSize <= 0 || stack.getItem() == null;
    }

    private static CADComponentDefinition definition(ItemStack stack) {
        String id = (String) Item.itemRegistry.getNameForObject(stack.getItem());
        return id == null ? null
            : ModCADComponents.definitions()
                .get(id);
    }

    public static EnumCADComponent componentType(ItemStack stack) {
        if (empty(stack)) return null;
        CADComponentDefinition d = definition(stack);
        if (d != null) return d.type();
        return stack.getItem() instanceof ICADComponent ? ((ICADComponent) stack.getItem()).getComponentType(stack)
            : null;
    }

    public static int color(ItemStack stack) {
        if (empty(stack)) return ICADColorizer.DEFAULT_SPELL_COLOR;
        if (stack.getItem() instanceof ICAD) {
            ItemStack dye = ((ICAD) stack.getItem()).getComponentInSlot(stack, EnumCADComponent.DYE);
            // Resolve the slot once so a CAD returned as its own dye cannot recurse.
            if (!empty(dye)) stack = dye;
        }
        CADComponentDefinition definition = definition(stack);
        if (definition != null && definition.color() != null) return definition.color();
        return stack.getItem() instanceof ICADColorizer ? ((ICADColorizer) stack.getItem()).getColor(stack)
            : ICADColorizer.DEFAULT_SPELL_COLOR;
    }

    public static int statValue(ItemStack stack, EnumCADStat stat) {
        if (empty(stack)) return 0;
        CADComponentDefinition d = definition(stack);
        if (d != null) return d.stat(stat);
        return stack.getItem() instanceof ICADComponent ? ((ICADComponent) stack.getItem()).getCADStatValue(stack, stat)
            : 0;
    }
}
