package vazkii.psi.common.item;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import vazkii.psi.Psi;
import vazkii.psi.api.cad.ICADColorizer;
import vazkii.psi.api.exosuit.IExosuitSensor;
import vazkii.psi.api.exosuit.PsiArmorEvent;

/** Base class for the five source exosuit sensors. */
public class ItemExosuitSensor extends Item implements IExosuitSensor {

    public static final int DEFAULT_COLOR = ICADColorizer.DEFAULT_SPELL_COLOR;
    public static final int LIGHT_COLOR = 0xFFFFEC13;
    public static final int UNDERWATER_COLOR = 0xFF1350FF;
    public static final int FIRE_COLOR = 0xFFFF1E13;
    public static final int LOW_HEALTH_COLOR = 0xFFFF8CC5;

    public ItemExosuitSensor(String name) {
        setMaxStackSize(1);
        setUnlocalizedName("psi." + name);
        setTextureName("psi:" + name);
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
        return getIconFromDamageForRenderPass(metadata, 0);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int metadata, int pass) {
        IIcon icon = Psi.proxy.sensorIcon(pass);
        return icon != null ? icon : super.getIconFromDamage(metadata);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int pass) {
        return pass == 1 ? getColor(stack) & 0xFFFFFF : 0xFFFFFF;
    }

    public String getEventType(ItemStack stack) {
        return PsiArmorEvent.NONE;
    }

    public int getColor(ItemStack stack) {
        return DEFAULT_COLOR;
    }
}
