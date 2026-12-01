package vazkii.psi.common.item.component;

import java.util.Locale;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import vazkii.psi.Psi;
import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.ICADColorizer;
import vazkii.psi.common.core.handler.ContributorSpellCircleHandler;

/** Colorizer item behavior; atlas ownership stays behind the client proxy. */
public class ItemCADColorizer extends Item implements ICADColorizer {

    public static final String CONTRIBUTOR_TAG = "psi:psi_contributor_name";
    private final int color;
    private final String inside;
    private final boolean tinted;

    public ItemCADColorizer(int color, String inside, boolean tinted) {
        this.color = color;
        this.inside = inside;
        this.tinted = tinted;
        setMaxStackSize(1);
        setTextureName("psi:dye_cannister");
    }

    @Override
    public int getColor(ItemStack stack) {
        return color;
    }

    @Override
    public int getCADStatValue(ItemStack stack, EnumCADStat stat) {
        return 0;
    }

    @Override
    public void onCreated(ItemStack stack, World world, EntityPlayer player) {
        super.onCreated(stack, world, player);
        String name = player.getCommandSenderName();
        if (ContributorSpellCircleHandler.isContributor(name.toLowerCase(Locale.ROOT))) setContributorName(stack, name);
    }

    @Override
    public String getContributorName(ItemStack stack) {
        return stack.hasTagCompound() ? stack.getTagCompound()
            .getString(CONTRIBUTOR_TAG) : "";
    }

    @Override
    public void setContributorName(ItemStack stack, String name) {
        if (!stack.hasTagCompound()) stack.setTagCompound(new net.minecraft.nbt.NBTTagCompound());
        stack.getTagCompound()
            .setString(CONTRIBUTOR_TAG, name);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderPasses(int metadata) {
        return inside == null ? 2 : 3;
    }

    public String texture(int pass) {
        return "psi:" + (pass == 0 ? "dye_cannister" : pass == 1 && inside != null ? inside : "dye_cannister_overlay");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int metadata) {
        return getIconFromDamageForRenderPass(metadata, 0);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int metadata, int pass) {
        return Psi.proxy.colorizerIcon(this, pass);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int pass) {
        return tinted && pass == 1 ? getColor(stack) : -1;
    }
}
