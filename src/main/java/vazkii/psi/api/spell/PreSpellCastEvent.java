package vazkii.psi.api.spell;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.spell.SpellContext;

/** Posted before payment and dispatch. Listeners may cancel or replace the cast session. */
@Cancelable
public class PreSpellCastEvent extends Event {

    private int cost;
    private float sound;
    private int particles;
    private int cooldown;
    private SpellDocument spell;
    private SpellContext context;
    private final EntityPlayer player;
    private final PsiPlayerProperties playerData;
    private final ItemStack cad;
    private final ItemStack bullet;
    private String cancellationMessage = "psimisc.canceled_spell";

    public PreSpellCastEvent(int cost, float sound, int particles, int cooldown, SpellDocument spell,
        SpellContext context, EntityPlayer player, PsiPlayerProperties playerData, ItemStack cad, ItemStack bullet) {
        this.cost = cost;
        this.sound = sound;
        this.particles = particles;
        this.cooldown = cooldown;
        this.spell = spell;
        this.context = context;
        this.player = player;
        this.playerData = playerData;
        this.cad = cad;
        this.bullet = bullet;
    }

    public int getCost() {
        return cost;
    }

    public void setCost(int cost) {
        this.cost = cost;
    }

    public float getSound() {
        return sound;
    }

    public void setSound(float sound) {
        this.sound = sound;
    }

    public int getParticles() {
        return particles;
    }

    public void setParticles(int particles) {
        this.particles = particles;
    }

    public int getCooldown() {
        return cooldown;
    }

    public void setCooldown(int cooldown) {
        this.cooldown = cooldown;
    }

    public SpellDocument getSpell() {
        return spell;
    }

    public void setSpell(SpellDocument spell) {
        this.spell = spell;
        this.context.setSpell(spell);
    }

    public SpellContext getContext() {
        return context;
    }

    public void setContext(SpellContext context) {
        this.context = context;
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

    public ItemStack getBullet() {
        return bullet;
    }

    public String getCancellationMessage() {
        return cancellationMessage;
    }

    public void setCancellationMessage(String cancellationMessage) {
        this.cancellationMessage = cancellationMessage;
    }
}
