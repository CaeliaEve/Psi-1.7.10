package vazkii.psi.common.item.armor;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.ICADColorizer;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.exosuit.IExosuitSensor;
import vazkii.psi.api.exosuit.ISensorHoldable;
import vazkii.psi.api.exosuit.PsiArmorEvent;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.common.block.BlockProgrammer;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.tool.PsimetalToolHelper;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.spell.SpellContext;

/** Shared spell, sensor and repair behavior for the Psimetal exosuit. */
public class ItemPsimetalArmor extends ItemArmor implements ISensorHoldable, ISpellAcceptor.Provider {

    private static final String CAST_COUNT = "timesCast";

    protected ItemPsimetalArmor(ArmorMaterial material, int renderIndex, int armorType, String name) {
        super(material, renderIndex, armorType);
        setUnlocalizedName("psi." + name);
        setTextureName("psi:" + name);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return armorType == 2 ? "psi:textures/models/armor/psimetal_exosuit_layer_2.png"
            : "psi:textures/models/armor/psimetal_exosuit_layer_1.png";
    }

    @Override
    public void onArmorTick(World world, EntityPlayer player, ItemStack stack) {
        PsimetalToolHelper.regen(stack, player);
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        PsimetalToolHelper.regen(stack, entity);
    }

    @Override
    public boolean getIsRepairable(ItemStack toRepair, ItemStack repair) {
        return PsimetalToolHelper.isRepairMaterial(repair);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        return BlockProgrammer.setSpell(world, x, y, z, player, stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(PsimetalToolHelper.selectedSpellTooltip(stack));
        if (armorType == 0) {
            ItemStack sensor = getSensor(stack);
            tooltip.add(StatCollector.translateToLocalFormatted("psimisc.sensor_attached",
                sensor == null ? StatCollector.translateToLocal("psimisc.none") : sensor.getDisplayName()));
        }
    }

    public String getEvent(ItemStack stack) {
        return PsiArmorEvent.NONE;
    }

    public int getColor(ItemStack stack) {
        ItemStack sensor = getSensor(stack);
        return sensor != null && sensor.getItem() instanceof IExosuitSensor
            ? ((IExosuitSensor) sensor.getItem()).getColor(sensor)
            : ICADColorizer.DEFAULT_SPELL_COLOR;
    }

    public ItemStack getSensor(ItemStack armor) {
        if (armor == null || !armor.hasTagCompound()) return null;
        NBTTagCompound root = armor.getTagCompound();
        return root.hasKey("sensor", 10) ? ItemStack.loadItemStackFromNBT(root.getCompoundTag("sensor")) : null;
    }

    public void setSensor(ItemStack armor, ItemStack sensor) {
        if (armor == null) return;
        if (!armor.hasTagCompound()) armor.setTagCompound(new NBTTagCompound());
        if (sensor == null || sensor.getItem() == null) armor.getTagCompound().removeTag("sensor");
        else armor.getTagCompound().setTag("sensor", sensor.writeToNBT(new NBTTagCompound()));
    }

    /** Hook for legacy event adapters; subclasses may override to cast their selected bullet. */
    public void onPsiEvent(ItemStack armor, EntityPlayer player, String event) {}

    /** Casts the selected armor bullet through the player's unique CAD. */
    public void onPsiEvent(ItemStack armor, EntityPlayer player, PsiArmorEvent event) {
        if (player.worldObj.isRemote || !event.type.equals(getEvent(armor))) return;
        ItemStack cad = PsiAPI.getPlayerCAD(player);
        ItemStack bullet = getSelectedBullet(armor);
        boolean cast = cad != null && ISpellAcceptor.hasSpell(bullet) && ItemCAD.cast(
            player.worldObj,
            player,
            PsiPlayerProperties.get(player),
            bullet,
            cad,
            getCastCooldown(armor),
            0,
            getCastVolume(),
            context -> {
                context.tool = armor;
                context.attackingEntity = event.attacker;
                context.damageTaken = event.damage;
                context.loopcastIndex = selectedSlot(armor);
            }).isPresent();
        if (cast) {
            NBTTagCompound tag = armor.getTagCompound();
            int count = tag.hasKey(CAST_COUNT) ? tag.getInteger(CAST_COUNT) : tag.getInteger("psiTimesCast");
            tag.setInteger(CAST_COUNT, Math.max(0, count) + 1);
        } else {
            resetCastCount(armor);
        }
    }

    public static void resetCastCount(ItemStack armor) {
        if (armor.hasTagCompound()) armor.getTagCompound().setInteger(CAST_COUNT, 0);
    }

    public int getCastCooldown(ItemStack armor) {
        return 5;
    }

    public float getCastVolume() {
        return 0.025F;
    }

    public ItemStack getSelectedBullet(ItemStack armor) {
        return ISocketable.socketable(armor).getSelectedBullet();
    }

    public int selectedSlot(ItemStack armor) {
        return ISocketable.socketable(armor).getSelectedSlot();
    }

    @Override
    public ISpellAcceptor getSpellAcceptor(ItemStack armor) {
        return new ArmorSpellAcceptor(armor);
    }

    private static final class ArmorSpellAcceptor implements ISpellAcceptor {

        private final ItemStack armor;

        private ArmorSpellAcceptor(ItemStack armor) {
            this.armor = armor;
        }

        private ItemStack bullet() {
            return ((ItemPsimetalArmor) armor.getItem()).getSelectedBullet(armor);
        }

        @Override
        public void setSpell(EntityPlayer player, SpellDocument spell) {
            ISocketable magazine = ISocketable.socketable(armor);
            int slot = magazine.getSelectedSlot();
            ItemStack bullet = magazine.getBulletInSocket(slot);
            if (bullet != null && ISpellAcceptor.isAcceptor(bullet)) {
                ISpellAcceptor.acceptor(bullet).setSpell(player, spell);
                magazine.setBulletInSocket(slot, bullet);
            }
        }

        @Override
        public SpellDocument getSpell() {
            ItemStack bullet = bullet();
            return ISpellAcceptor.isAcceptor(bullet) ? ISpellAcceptor.acceptor(bullet).getSpell() : null;
        }

        @Override
        public boolean castableFromSocket() {
            return true;
        }

        @Override
        public double getCostModifier() {
            ItemStack bullet = bullet();
            return bullet == null ? 1D : ISpellAcceptor.acceptor(bullet).getCostModifier(bullet);
        }

        @Override
        public ArrayList<Entity> castSpell(SpellContext context) {
            context.safeExecute();
            return new ArrayList<>();
        }

        @Override
        public void predictSpell(SpellContext context) {
            context.safePredict();
        }
    }
}
