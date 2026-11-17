package vazkii.psi.common.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import vazkii.psi.api.spell.detonator.IDetonationHandler;
import vazkii.psi.api.exosuit.PsiArmorEvent;

/** Handheld trigger for nearby spell charges. */
public final class ItemDetonator extends Item {

    public ItemDetonator() {
        setMaxStackSize(1);
        setUnlocalizedName("psi.detonator");
        setTextureName("psi:detonator");
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) {
            player.swingItem();
        } else {
            IDetonationHandler.performDetonation(world, player);
            java.util.List<?> nearby = world.getEntitiesWithinAABB(
                EntityPlayer.class,
                player.boundingBox.expand(32D, 32D, 32D));
            for (Object entity : nearby) {
                if (entity instanceof EntityPlayer) PsiArmorEvent.post(new PsiArmorEvent((EntityPlayer) entity, PsiArmorEvent.DETONATE));
            }
            world.playSoundAtEntity(player, "random.click", 1F, 1F);
        }
        return stack;
    }
}
