package vazkii.psi.common.item;

import java.util.ArrayList;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.common.block.BlockProgrammer;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.spell.SpellContext;

public class ItemSpellBullet extends Item implements ISpellAcceptor.Provider {

    public ItemSpellBullet() {
        setMaxStackSize(16);
        setUnlocalizedName("psi.spell_bullet");
        setTextureName("psi:spell_bullet");
    }

    @Override
    public ISpellAcceptor getSpellAcceptor(ItemStack stack) {
        return new SpellAcceptor(stack);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        return BlockProgrammer.setSpell(world, x, y, z, player, stack);
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        SpellDocument spell = ItemSpellDrive.getSpell(stack);
        return spell == null || spell.name()
            .isEmpty() ? super.getItemStackDisplayName(stack) : spell.name();
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return ItemSpellDrive.getSpell(stack) == null ? super.getRarity(stack) : EnumRarity.rare;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        return ItemSpellDrive.clearIfSneaking(stack, world, player);
    }

    public void predictSpell(ItemStack stack, SpellContext context) {
        context.safePredict();
    }

    public ArrayList<Entity> castSpell(ItemStack stack, SpellContext context) {
        context.safeExecute();
        return new ArrayList<>();
    }

    public boolean loopcastSpell(ItemStack stack, SpellContext context) {
        castSpell(stack, context);
        return false;
    }

    public boolean predictLoopcastSpell(ItemStack stack, SpellContext context) {
        return false;
    }

    public double getCostModifier(ItemStack stack) {
        return 1.0;
    }

    public String getBulletType() {
        return "default";
    }

    public boolean isCADOnlyContainer(ItemStack stack) {
        return false;
    }

    private static final class SpellAcceptor implements ISpellAcceptor {

        private final ItemStack stack;

        private SpellAcceptor(ItemStack stack) {
            this.stack = stack;
        }

        @Override
        public void setSpell(EntityPlayer player, SpellDocument spell) {
            if (stack.stackSize == 1) {
                ItemSpellDrive.setSpell(stack, spell);
                return;
            }
            ItemStack programmed = stack.copy();
            programmed.stackSize = 1;
            ItemSpellDrive.setSpell(programmed, spell);
            stack.stackSize--;
            if (!player.inventory.addItemStackToInventory(programmed)) {
                player.dropPlayerItemWithRandomChoice(programmed, false);
            }
        }

        @Override
        public SpellDocument getSpell() {
            return ItemSpellDrive.getSpell(stack);
        }

        @Override
        public ArrayList<Entity> castSpell(SpellContext context) {
            return ((ItemSpellBullet) stack.getItem()).castSpell(stack, context);
        }

        @Override
        public void predictSpell(SpellContext context) {
            ((ItemSpellBullet) stack.getItem()).predictSpell(stack, context);
        }

        @Override
        public boolean loopcastSpell(SpellContext context) {
            return ((ItemSpellBullet) stack.getItem()).loopcastSpell(stack, context);
        }

        @Override
        public boolean predictLoopcastSpell(SpellContext context) {
            return ((ItemSpellBullet) stack.getItem()).predictLoopcastSpell(stack, context);
        }

        @Override
        public double getCostModifier() {
            return ((ItemSpellBullet) stack.getItem()).getCostModifier(stack);
        }

        @Override
        public double getCostModifier(ItemStack ignored) {
            return getCostModifier();
        }

        @Override
        public boolean isCADOnlyContainer() {
            return ((ItemSpellBullet) stack.getItem()).isCADOnlyContainer(stack);
        }

        @Override
        public boolean castableFromSocket() {
            return true;
        }
    }
}
