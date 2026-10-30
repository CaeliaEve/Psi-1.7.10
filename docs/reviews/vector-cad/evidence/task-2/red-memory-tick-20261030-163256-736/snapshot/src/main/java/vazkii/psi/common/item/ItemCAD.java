package vazkii.psi.common.item;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.MinecraftForge;

import vazkii.psi.api.cad.CADComponentLookup;
import vazkii.psi.api.cad.CADStatEvent;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.common.item.base.ModCADItem;
import vazkii.psi.common.spell.Vector3;

/** Legacy identity-only CAD slots and signed-int battery. Reads never allocate NBT. */
public final class ItemCAD extends Item implements ICAD {

    private static final String SLOTS = "psi:cad_components";
    private static final String BATTERY = "storedPsi";

    public ItemCAD() {
        setMaxStackSize(1);
        setUnlocalizedName("psi.cad");
    }

    public static ItemStack makeCAD(ItemStack... components) {
        ItemStack result = new ItemStack(ModCADItem.CAD);
        for (ItemStack component : components) ModCADItem.CAD.setCADComponent(result, component);
        return result;
    }

    private static NBTTagCompound tagForWrite(ItemStack stack) {
        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
        return stack.getTagCompound();
    }

    @Override
    public void setCADComponent(ItemStack cad, ItemStack component) {
        EnumCADComponent type = CADComponentLookup.componentType(component);
        if (type == null) return;
        String id = (String) Item.itemRegistry.getNameForObject(component.getItem());
        if (id == null) return;
        NBTTagCompound root = tagForWrite(cad);
        if (!root.hasKey(SLOTS, 10)) root.setTag(SLOTS, new NBTTagCompound());
        root.getCompoundTag(SLOTS)
            .setString(type.getSerializedName(), id);
    }

    @Override
    public ItemStack getComponentInSlot(ItemStack cad, EnumCADComponent slot) {
        if (cad == null || cad.stackSize <= 0 || !cad.hasTagCompound()) return null;
        NBTTagCompound root = cad.getTagCompound();
        if (root.hasKey(SLOTS, 10)) {
            NBTTagCompound slots = root.getCompoundTag(SLOTS);
            if (slots.hasKey(slot.getSerializedName(), 8)) {
                Item item = (Item) Item.itemRegistry.getObject(slots.getString(slot.getSerializedName()));
                return item == null ? null : new ItemStack(item);
            }
        }
        String oldKey = "component" + slot.name();
        if (!root.hasKey(oldKey, 10)) return null;
        ItemStack old = ItemStack.loadItemStackFromNBT(root.getCompoundTag(oldKey));
        return old == null || old.stackSize <= 0 ? null : new ItemStack(old.getItem());
    }

    @Override
    public int getStatValue(ItemStack cad, EnumCADStat stat) {
        ItemStack component = getComponentInSlot(cad, stat.getSourceType());
        CADStatEvent event = new CADStatEvent(stat, cad, component, CADComponentLookup.statValue(component, stat));
        MinecraftForge.EVENT_BUS.post(event);
        return event.getStatValue();
    }

    @Override
    public int getStoredPsi(ItemStack cad) {
        int max = getStatValue(cad, EnumCADStat.OVERFLOW);
        int raw = cad.hasTagCompound() ? cad.getTagCompound()
            .getInteger(BATTERY) : 0;
        return Math.min(raw, max);
    }

    @Override
    public void regenPsi(ItemStack cad, int psi) {
        int max = getStatValue(cad, EnumCADStat.OVERFLOW);
        if (max == -1) return;
        int current = getStoredPsi(cad);
        int end = Math.min(current + psi, max);
        if (end != current) tagForWrite(cad).setInteger(BATTERY, end);
    }

    @Override
    public int consumePsi(ItemStack cad, int psi) {
        if (psi == 0) return 0;
        int current = getStoredPsi(cad);
        if (current == -1) return 0;
        if (current >= psi) {
            tagForWrite(cad).setInteger(BATTERY, current - psi);
            return 0;
        }
        tagForWrite(cad).setInteger(BATTERY, 0);
        return psi - current;
    }

    @Override
    public int getTime(ItemStack stack) {
        return 0;
    }

    @Override
    public void incrementTime(ItemStack stack) {}

    @Override
    public int getMemorySize(ItemStack stack) {
        return 0;
    }

    @Override
    public void setStoredVector(ItemStack stack, int memorySlot, Vector3 value) {}

    @Override
    public Vector3 getStoredVector(ItemStack stack, int memorySlot) {
        return Vector3.zero.copy();
    }
}
