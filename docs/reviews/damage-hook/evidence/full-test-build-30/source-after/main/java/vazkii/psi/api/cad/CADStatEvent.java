package vazkii.psi.api.cad;

import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.eventhandler.Event;

/** Non-cancelable, uncached stat query. Listeners may change the result on every read. */
public class CADStatEvent extends Event {

    private final EnumCADStat stat;
    private final ItemStack cad;
    private final ItemStack component;
    private int statValue;

    public CADStatEvent(EnumCADStat stat, ItemStack cad, ItemStack component, int statValue) {
        this.stat = stat;
        this.cad = cad;
        this.component = component;
        this.statValue = statValue;
    }

    public EnumCADStat getStat() {
        return stat;
    }

    public EnumCADComponent getStatProvider() {
        return stat.getSourceType();
    }

    public ItemStack getCad() {
        return cad;
    }

    public ItemStack getComponent() {
        return component;
    }

    public int getStatValue() {
        return statValue;
    }

    public void setStatValue(int value) {
        statValue = value;
    }
}
