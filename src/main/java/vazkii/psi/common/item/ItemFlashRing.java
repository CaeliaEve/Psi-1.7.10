package vazkii.psi.common.item;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import vazkii.psi.Psi;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.common.block.BlockProgrammer;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.spell.SpellContext;

/** Standalone spell container that casts directly and costs twice as much as a bullet. */
public final class ItemFlashRing extends Item implements ISpellAcceptor.Provider {

    private static final double COST_MULTIPLIER = 2D;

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
        if (player.isSneaking()) {
            if (world.isRemote) Psi.proxy.openFlashRing(player, stack);
            return stack;
        }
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
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        return BlockProgrammer.setSpell(world, x, y, z, player, stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconIndex(ItemStack stack) {
        IIcon icon = Psi.proxy.flashRingIcon(ISpellAcceptor.hasSpell(stack));
        return icon != null ? icon : super.getIconIndex(stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack stack, int pass) {
        return getIconIndex(stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(StatCollector.translateToLocalFormatted("psimisc.bullet_cost", Math.round(COST_MULTIPLIER * 100D)));
        SpellDocument spell = ItemSpellDrive.getSpell(stack);
        if (spell != null && !spell.name().isEmpty()) {
            tooltip.add(StatCollector.translateToLocal("psimisc.name") + ": " + spell.name());
        }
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
            return COST_MULTIPLIER;
        }

        public boolean requiresSneakForSpellSet() {
            return true;
        }
    }
}
