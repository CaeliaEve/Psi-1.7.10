package vazkii.psi.common.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import vazkii.psi.Psi;

/** Handheld native replacement for the modern Patchouli Encyclopaedia Psionica. */
public final class ItemEncyclopaedia extends Item {

    public ItemEncyclopaedia() {
        setMaxStackSize(1);
        setUnlocalizedName("psi.encyclopaedia_psionica");
        setTextureName("psi:encyclopaedia_psionica");
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) Psi.proxy.openEncyclopaedia();
        return stack;
    }
}
