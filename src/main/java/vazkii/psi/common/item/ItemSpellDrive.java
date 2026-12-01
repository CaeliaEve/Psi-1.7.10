package vazkii.psi.common.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

import vazkii.psi.common.block.tile.TileProgrammer;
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
        NBTTagCompound spell = storedSpell(stack);
        return spell == null ? null : SpellDocumentCodec.read(spell);
    }

    public static void copySpell(ItemStack source, ItemStack target) {
        NBTTagCompound spell = storedSpell(source);
        if (spell != null) tagForWrite(target).setTag(SPELL, spell.copy());
    }

    private static NBTTagCompound storedSpell(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound()) return null;
        NBTTagCompound root = stack.getTagCompound();
        if (!root.hasKey(SPELL)) return null;
        if (root.func_150299_b(SPELL) != 10) {
            throw new IllegalArgumentException("spell: expected NBT type 10");
        }
        return root.getCompoundTag(SPELL);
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
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (!world.blockExists(x, y, z)) return false;
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileProgrammer)) return false;
        TileProgrammer programmer = (TileProgrammer) tile;
        if (!programmer.canPlayerInteract(player)) return false;
        SpellDocument stored = getSpell(stack);
        if (stored == null && !programmer.canCompile(player)) return false;
        if (!world.isRemote) {
            boolean completed;
            if (stored == null) {
                setSpell(stack, programmer.getSpellForDrive());
                completed = true;
            } else {
                completed = programmer.setSpellFromDrive(player, stored);
            }
            if (completed) {
                world.playSoundEffect(x + 0.5D, y + 0.5D, z + 0.5D, "psi:bullet_create", 0.5F, 1F);
            } else {
                ChatComponentTranslation message = new ChatComponentTranslation("psimisc.not_your_programmer");
                message.getChatStyle()
                    .setColor(EnumChatFormatting.RED);
                player.addChatMessage(message);
            }
            if (player instanceof EntityPlayerMP) {
                ((EntityPlayerMP) player).playerNetServerHandler.sendPacket(programmer.getDescriptionPacket());
            }
        }
        return true;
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
