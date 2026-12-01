package vazkii.psi.common.item.base;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class PsiCreativeTab extends CreativeTabs {

    public static final PsiCreativeTab INSTANCE = new PsiCreativeTab();

    private PsiCreativeTab() {
        super("psi");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Item getTabIconItem() {
        return ModPsiItems.PSIDUST;
    }
}
