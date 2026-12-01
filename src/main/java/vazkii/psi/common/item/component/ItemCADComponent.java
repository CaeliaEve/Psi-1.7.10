package vazkii.psi.common.item.component;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import vazkii.psi.api.cad.CADComponentLookup;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.ICADComponent;

/** A static CAD component; data is resolved through CADComponentLookup. */
public final class ItemCADComponent extends Item implements ICADComponent {

    private final EnumCADComponent type;

    public ItemCADComponent(EnumCADComponent type) {
        this.type = type;
        setMaxStackSize(1);
    }

    public EnumCADComponent getComponentType(ItemStack stack) {
        return type;
    }

    public int getCADStatValue(ItemStack stack, EnumCADStat stat) {
        return 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(StatCollector.translateToLocalFormatted(
            "psimisc.component_type", StatCollector.translateToLocal(type.getName())));
        for (EnumCADStat stat : EnumCADStat.values()) {
            int value = CADComponentLookup.statValue(stack, stat);
            if (value == 0) continue;
            tooltip.add(StatCollector.translateToLocal(stat.getName()) + ": " + (value == -1
                ? StatCollector.translateToLocal("psimisc.hud.unlimited") : Integer.toString(value)));
        }
    }
}
