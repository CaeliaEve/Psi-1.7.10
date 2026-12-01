package vazkii.psi.common.legacy.spell;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import cpw.mods.fml.common.network.NetworkRegistry;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.CADComponentLookup;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.item.base.ModPsiItems;
import vazkii.psi.common.network.PsiNetwork;
import vazkii.psi.common.network.message.MessageVisualEffect;

/**
 * 1.7.10 bridge for modern Psi trick recipes. The CAD acts on dropped item
 * entities around the caster, matching the native trick-crafting behavior.
 */
public final class LegacyInfusionCrafting {

    private static final double CRAFT_RANGE = 8D;

    public enum Kind {
        PSIDUST(1),
        INFUSION(1),
        GREATER_INFUSION(3),
        EBONY_IVORY(3);

        private final int minimumTier;

        Kind(int minimumTier) {
            this.minimumTier = minimumTier;
        }
    }

    private LegacyInfusionCrafting() {}

    public static boolean craft(EntityPlayer player, Kind kind) {
        if (player == null || player.worldObj == null || player.worldObj.isRemote) return false;
        World world = player.worldObj;
        ItemStack cad = PsiAPI.getPlayerCAD(player);
        if (assemblyTier(cad) < kind.minimumTier) return false;
        int dimension = world.provider.dimensionId;
        AxisAlignedBB bounds = player.boundingBox.expand(CRAFT_RANGE, CRAFT_RANGE, CRAFT_RANGE);
        boolean crafted = false;
        for (Object value : world.getEntitiesWithinAABB(EntityItem.class, bounds)) {
            EntityItem entity = (EntityItem) value;
            if (!entity.isEntityAlive() || entity.getDistanceSqToEntity(player) > CRAFT_RANGE * CRAFT_RANGE) continue;
            ItemStack input = entity.getEntityItem();
            Item output = outputFor(input, kind, dimension);
            if (output == null) continue;
            // Keep the dropped entity's owner, pickup delay and position; each recipe is one to one.
            entity.setEntityItemStack(new ItemStack(output, input.stackSize));
            sendEffect(cad, entity, dimension);
            crafted = true;
        }
        return crafted;
    }

    private static int assemblyTier(ItemStack cad) {
        if (cad == null || !(cad.getItem() instanceof ItemCAD)) return 0;
        ItemStack assembly = ((ItemCAD) cad.getItem()).getComponentInSlot(cad, EnumCADComponent.ASSEMBLY);
        if (assembly == null) return 0;
        Item item = assembly.getItem();
        if (item == ModCADComponents.get("cad_assembly_iron")) return 1;
        if (item == ModCADComponents.get("cad_assembly_gold")) return 2;
        if (item == ModCADComponents.get("cad_assembly_psimetal")) return 3;
        if (item == ModCADComponents.get("cad_assembly_ebony_psimetal")
            || item == ModCADComponents.get("cad_assembly_ivory_psimetal")) return 4;
        if (item == ModCADComponents.get("cad_assembly_creative")) return 5;
        return 0;
    }

    private static Item outputFor(ItemStack input, Kind kind, int dimension) {
        if (input == null || input.getItem() == null || input.stackSize <= 0) return null;
        Item item = input.getItem();
        if (item == Items.redstone) return ModPsiItems.PSIDUST;
        if (kind == Kind.PSIDUST) return null;
        if (item == Items.gold_ingot) return ModPsiItems.PSIMETAL;
        if (item == ModCADComponents.get("cad_assembly_gold")) return ModCADComponents.get("cad_assembly_psimetal");
        if (kind == Kind.INFUSION) return null;
        if (item == Items.diamond) return ModPsiItems.PSIGEM;
        if (kind == Kind.EBONY_IVORY && dimension == 1) {
            if (item == Items.coal && input.getItemDamage() == 0) return ModPsiItems.EBONY_SUBSTANCE;
            if (item == Items.quartz) return ModPsiItems.IVORY_SUBSTANCE;
        }
        return null;
    }

    private static void sendEffect(ItemStack cad, EntityItem entity, int dimension) {
        ItemStack colorizer = ((ItemCAD) cad.getItem()).getComponentInSlot(cad, EnumCADComponent.DYE);
        PsiNetwork.channel().sendToAllAround(
            new MessageVisualEffect(
                CADComponentLookup.color(colorizer), entity.posX, entity.posY, entity.posZ,
                entity.width, entity.height, entity.yOffset, MessageVisualEffect.TYPE_CRAFT),
            new NetworkRegistry.TargetPoint(dimension, entity.posX, entity.posY, entity.posZ, 32D));
    }
}
