package vazkii.psi.common.item.component;

import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import vazkii.psi.api.cad.CADStatEvent;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.common.item.base.ModCADComponents;

/** Default-priority creative stats remain editable by later addon listeners. */
public final class DefaultStats {

    private static boolean registered;

    public static synchronized void register() {
        if (registered) return;
        MinecraftForge.EVENT_BUS.register(new DefaultStats());
        registered = true;
    }

    @SubscribeEvent
    public void onStat(CADStatEvent event) {
        ItemStack cad = event.getCad();
        ItemStack assembly = ((ICAD) cad.getItem()).getComponentInSlot(cad, EnumCADComponent.ASSEMBLY);
        if (assembly == null || assembly.getItem() != ModCADComponents.get("cad_assembly_creative")) return;
        switch (event.getStat()) {
            case BANDWIDTH:
                event.setStatValue(9);
                break;
            case SOCKETS:
                event.setStatValue(12);
                break;
            default:
                event.setStatValue(-1);
        }
    }
}
