package vazkii.psi.api.cad;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;
import vazkii.psi.common.legacy.player.PsiRegeneration;

/** Cancellable snapshot of one regeneration tick; modifiers preserve source numeric ordering. */
@Cancelable
public class RegenPsiEvent extends Event {

    private final EntityPlayer player;
    private final PsiPlayerProperties playerData;
    private final ItemStack cad;
    private final PsiRegeneration regeneration;

    public RegenPsiEvent(EntityPlayer player, PsiPlayerProperties playerData, ItemStack cad) {
        int capacity = playerData.getTotalPsi();
        int current = playerData.state()
            .availablePsi();
        int rate = playerData.getRegenPerTick();
        boolean overflow = playerData.state()
            .overflowed();
        int cooldown = playerData.state()
            .regenCooldown();
        int cadCapacity = 0;
        int stored = 0;
        if (cad != null) {
            ICAD item = (ICAD) cad.getItem();
            cadCapacity = item.getStatValue(cad, EnumCADStat.OVERFLOW);
            stored = item.getStoredPsi(cad);
        }
        this.player = player;
        this.playerData = playerData;
        this.cad = cad;
        regeneration = new PsiRegeneration(capacity, current, cadCapacity, stored, overflow, cooldown, rate);
    }

    public EntityPlayer getPlayer() {
        return player;
    }

    public PsiPlayerProperties getPlayerData() {
        return playerData;
    }

    public ItemStack getCad() {
        return cad;
    }

    public int getPlayerPsiCapacity() {
        return regeneration.getPlayerPsiCapacity();
    }

    public int getPlayerPsi() {
        return regeneration.getPlayerPsi();
    }

    public int getCadPsiCapacity() {
        return regeneration.getCadPsiCapacity();
    }

    public int getCadPsi() {
        return regeneration.getCadPsi();
    }

    public int getBaseRegenRate() {
        return regeneration.getBaseRegenRate();
    }

    public int getPreviousRegenCooldown() {
        return regeneration.getPreviousRegenCooldown();
    }

    public boolean wasOverflowed() {
        return regeneration.wasOverflowed();
    }

    public int getRegenRate() {
        return regeneration.getRegenRate();
    }

    public int getRegenCooldown() {
        return regeneration.getRegenCooldown();
    }

    public int getPlayerRegen() {
        return regeneration.getPlayerRegen();
    }

    public int getCadRegen() {
        return regeneration.getCadRegen();
    }

    public int getCadRegenCost() {
        return regeneration.getCadRegenCost();
    }

    public boolean willHealOverflow() {
        return regeneration.willHealOverflow();
    }

    public int getMaxPlayerRegen() {
        return regeneration.getMaxPlayerRegen();
    }

    public int getMaxCadRegen() {
        return regeneration.getMaxCadRegen();
    }

    public boolean willRegenCadFirst() {
        return regeneration.willRegenCadFirst();
    }

    public void setRegenCooldown(int regenCooldown) {
        regeneration.setRegenCooldown(regenCooldown);
    }

    public void addRegen(int amount) {
        regeneration.addRegen(amount);
    }

    public void removeRegen(int amount) {
        regeneration.removeRegen(amount);
    }

    public void setMaxPlayerRegen(int maxPlayerRegen) {
        regeneration.setMaxPlayerRegen(maxPlayerRegen);
    }

    public void setMaxCadRegen(int maxCadRegen) {
        regeneration.setMaxCadRegen(maxCadRegen);
    }

    public void regenCadFirst(boolean regenCadFirst) {
        regeneration.regenCadFirst(regenCadFirst);
    }
}
