package vazkii.psi.common.legacy.spell;

import java.util.List;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import vazkii.psi.common.item.base.ModPsiItems;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.EnumCADComponent;

/**
 * 1.7.10 bridge for modern Psi trick recipes. The CAD acts on dropped item
 * entities around the caster, matching the native trick-crafting behavior.
 */
public final class LegacyInfusionCrafting {

    public enum Kind {
        INFUSION,
        GREATER_INFUSION,
        EBONY_IVORY
    }

    private LegacyInfusionCrafting() {}

    public static boolean craft(EntityPlayer player, Kind kind) {
        if (player == null || player.worldObj == null || player.worldObj.isRemote) return false;
        if (kind == Kind.EBONY_IVORY && player.worldObj.provider.dimensionId != 1) return false;
        ItemStack cad = PsiAPI.getPlayerCAD(player);
        if (!hasAssembly(cad, kind)) return false;
        AxisAlignedBB bounds = player.boundingBox.expand(8D, 8D, 8D);
        List<?> entities = player.worldObj.getEntitiesWithinAABB(EntityItem.class, bounds);
        boolean crafted = false;
        for (Object value : entities) {
            if (!(value instanceof EntityItem)) continue;
            EntityItem entity = (EntityItem) value;
            if (!entity.isEntityAlive() || entity.getDistanceSqToEntity(player) > 64D) continue;
            ItemStack input = entity.getEntityItem();
            ItemStack output = outputFor(input, kind);
            if (output == null) continue;
            int count = input.stackSize;
            entity.setDead();
            spawnOutput(player.worldObj, entity.posX, entity.posY, entity.posZ, output, count);
            crafted = true;
        }
        return crafted;
    }

    private static boolean hasAssembly(ItemStack cad, Kind kind) {
        if (cad == null || !(cad.getItem() instanceof ItemCAD)) return false;
        ItemStack assembly = ((ItemCAD) cad.getItem()).getComponentInSlot(cad, EnumCADComponent.ASSEMBLY);
        String required = kind == Kind.INFUSION ? "cad_assembly_iron" : "cad_assembly_psimetal";
        return assembly != null && assembly.getItem() == ModCADComponents.get(required);
    }

    private static ItemStack outputFor(ItemStack input, Kind kind) {
        if (input == null || input.getItem() == null || input.stackSize <= 0) return null;
        Item item = input.getItem();
        if (kind == Kind.INFUSION) {
            if (item == ModCADComponents.get("cad_assembly_gold")) {
                return new ItemStack(ModCADComponents.get("cad_assembly_psimetal"));
            }
            if (item == Items.gold_ingot) return new ItemStack(ModPsiItems.PSIMETAL);
            if (item == Items.redstone) return new ItemStack(ModPsiItems.PSIDUST);
            return null;
        }
        if (kind == Kind.GREATER_INFUSION) {
            return item == Items.diamond ? new ItemStack(ModPsiItems.PSIGEM) : null;
        }
        if (item == Items.coal) return new ItemStack(ModPsiItems.EBONY_SUBSTANCE);
        if (item == Items.quartz) return new ItemStack(ModPsiItems.IVORY_SUBSTANCE);
        return null;
    }

    private static void spawnOutput(World world, double x, double y, double z, ItemStack output, int count) {
        while (count > 0) {
            int amount = Math.min(64, count);
            ItemStack stack = output.copy();
            stack.stackSize = amount;
            EntityItem result = new EntityItem(world, x, y, z, stack);
            result.motionX *= 0.25D;
            result.motionY *= 0.25D;
            result.motionZ *= 0.25D;
            world.spawnEntityInWorld(result);
            count -= amount;
        }
    }
}
