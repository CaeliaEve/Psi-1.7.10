package vazkii.psi.common.item.armor;

import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import vazkii.psi.Psi;
import vazkii.psi.api.exosuit.IExosuitSensor;
import vazkii.psi.api.exosuit.PsiArmorEvent;

public final class ItemPsimetalExosuitHelmet extends ItemPsimetalArmor {

    public ItemPsimetalExosuitHelmet(ArmorMaterial material, int renderIndex) {
        super(material, renderIndex, 0, "psimetal_exosuit_helmet");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderPasses(int metadata) {
        return 2;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int metadata) {
        IIcon icon = Psi.proxy.exosuitHelmetIcon(false);
        return icon != null ? icon : super.getIconFromDamage(metadata);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int metadata, int pass) {
        // Without a stack, no sensor can be resolved.
        return getIconFromDamage(metadata);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack stack, int pass) {
        if (pass == 1 && getSensor(stack) != null) {
            IIcon sensor = Psi.proxy.exosuitHelmetIcon(true);
            if (sensor != null) return sensor;
        }
        return getIconFromDamage(stack.getItemDamage());
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int pass) {
        return pass == 1 && getSensor(stack) != null && Psi.proxy.exosuitHelmetIcon(true) != null
            ? getColor(stack) & 0xFFFFFF : 0xFFFFFF;
    }

    @Override
    public String getEvent(ItemStack stack) {
        ItemStack sensor = getSensor(stack);
        return sensor != null && sensor.getItem() instanceof IExosuitSensor
            ? ((IExosuitSensor) sensor.getItem()).getEventType(sensor)
            : PsiArmorEvent.NONE;
    }

    @Override
    public int getCastCooldown(ItemStack stack) {
        return 40;
    }
}
