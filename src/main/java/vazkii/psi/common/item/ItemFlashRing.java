package vazkii.psi.common.item;

import java.util.ArrayList;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.spell.SpellContext;

/** Standalone spell container that casts directly and costs twice as much as a bullet. */
public final class ItemFlashRing extends Item implements ISpellAcceptor.Provider {

    public ItemFlashRing() {
        setMaxStackSize(1);
        setUnlocalizedName("psi.flash_ring");
        setTextureName("psi:flash_ring");
    }

    @Override
    public ISpellAcceptor getSpellAcceptor(ItemStack stack) {
        return new Acceptor(stack);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (player.isSneaking()) return ItemSpellDrive.clearIfSneaking(stack, world, player);
        if (!world.isRemote && ISpellAcceptor.hasSpell(stack)) {
            ItemStack cad = PsiAPI.getPlayerCAD(player);
            if (cad != null) ItemCAD.cast(
                world,
                player,
                PsiPlayerProperties.get(player),
                stack,
                cad,
                100,
                25,
                0.5F,
                null);
        }
        return stack;
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        SpellDocument spell = ItemSpellDrive.getSpell(stack);
        return spell == null || spell.name().isEmpty() ? super.getItemStackDisplayName(stack) : spell.name();
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return ItemSpellDrive.getSpell(stack) == null ? super.getRarity(stack) : EnumRarity.rare;
    }

    private static final class Acceptor implements ISpellAcceptor {

        private final ItemStack stack;

        private Acceptor(ItemStack stack) {
            this.stack = stack;
        }

        public void setSpell(EntityPlayer player, SpellDocument spell) {
            ItemSpellDrive.setSpell(stack, spell);
        }

        public SpellDocument getSpell() {
            return ItemSpellDrive.getSpell(stack);
        }

        public ArrayList<Entity> castSpell(SpellContext context) {
            context.safeExecute();
            return new ArrayList<>();
        }

        public void predictSpell(SpellContext context) {
            context.safePredict();
        }

        public double getCostModifier() {
            return 2D;
        }

        public boolean requiresSneakForSpellSet() {
            return true;
        }
    }
}
