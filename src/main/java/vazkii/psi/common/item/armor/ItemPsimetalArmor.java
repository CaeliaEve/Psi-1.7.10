package vazkii.psi.common.item.armor;

import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import java.util.ArrayList;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

import vazkii.psi.api.cad.ICADColorizer;
import vazkii.psi.api.exosuit.IExosuitSensor;
import vazkii.psi.api.exosuit.ISensorHoldable;
import vazkii.psi.api.exosuit.PsiArmorEvent;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.ItemSpellDrive;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.spell.SpellContext;

/** Minimal source-compatible exosuit armor base for 1.7.10. */
public class ItemPsimetalArmor extends ItemArmor implements ISensorHoldable, ISpellAcceptor.Provider {

    protected ItemPsimetalArmor(ArmorMaterial material, int renderIndex, int armorType, String name) {
        super(material, renderIndex, armorType);
        setUnlocalizedName("psi." + name);
        setTextureName("psi:" + name);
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
        if (!event.type.equals(getEvent(armor))) return;
        ItemStack cad = PsiAPI.getPlayerCAD(player);
        ItemStack bullet = getSelectedBullet(armor);
        if (cad == null || bullet == null || !ISpellAcceptor.hasSpell(bullet)) return;
        ItemCAD.cast(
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
            });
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
            ItemStack bullet = bullet();
            if (bullet != null && ISpellAcceptor.isAcceptor(bullet)) {
                ISpellAcceptor.acceptor(bullet).setSpell(player, spell);
                ISocketable.socketable(armor).setBulletInSocket(
                    ISocketable.socketable(armor).getSelectedSlot(), bullet);
            }
        }

        @Override
        public SpellDocument getSpell() {
            ItemStack bullet = bullet();
            return bullet == null ? null : ItemSpellDrive.getSpell(bullet);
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
