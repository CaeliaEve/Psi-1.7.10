package vazkii.psi.common.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;

public class ItemSpellDrive extends Item {

    private static final String SPELL = "spell";

    public ItemSpellDrive() {
        setMaxStackSize(1);
        setUnlocalizedName("psi.spell_drive");
        setTextureName("psi:spell_drive");
    }

    public static void setSpell(ItemStack stack, SpellDocument spell) {
        if (spell == null) {
            if (stack.hasTagCompound()) stack.getTagCompound()
                .removeTag(SPELL);
            return;
        }
        NBTTagCompound encoded = SpellDocumentCodec.write(spell);
        tagForWrite(stack).setTag(SPELL, encoded);
    }

    public static SpellDocument getSpell(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound()) return null;
        NBTTagCompound root = stack.getTagCompound();
        if (!root.hasKey(SPELL)) return null;
        if (root.func_150299_b(SPELL) != 10) {
            throw new IllegalArgumentException("spell: expected NBT type 10");
        }
        return SpellDocumentCodec.read(root.getCompoundTag(SPELL));
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        String base = super.getItemStackDisplayName(stack);
        SpellDocument spell = getSpell(stack);
        if (spell == null || spell.name()
            .isEmpty()) return base;
        return base + " (" + EnumChatFormatting.GREEN + spell.name() + EnumChatFormatting.RESET + ")";
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return getSpell(stack) == null ? super.getRarity(stack) : EnumRarity.rare;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        return clearIfSneaking(stack, world, player);
    }

    static ItemStack clearIfSneaking(ItemStack stack, World world, EntityPlayer player) {
        if (player.isSneaking() && getSpell(stack) != null) {
            if (world.isRemote) {
                player.swingItem();
            } else {
                world.playSoundAtEntity(player, "psi:compile_error", 0.5F, 1.0F);
            }
            setSpell(stack, null);
        }
        return stack;
    }

    private static NBTTagCompound tagForWrite(ItemStack stack) {
        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
        return stack.getTagCompound();
    }
}
