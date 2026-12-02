package vazkii.psi.common.spell;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MovingObjectPosition;

import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.network.PsiNetwork;
import vazkii.psi.common.network.message.MessageSpellError;
import vazkii.psi.common.spell.base.BasicSpellPieces;

/** Mutable cast session. Compiled graphs and execution state are isolated from other casts. */
public final class SpellContext {

    public EntityPlayer caster;
    public Entity focalPoint;
    public EntityLivingBase attackedEntity;
    public EntityLivingBase attackingEntity;
    public MovingObjectPosition positionBroken;
    /** Damage amount supplied by event-driven CAD casters such as Psi armor. */
    public double damageTaken;
    public int loopcastIndex;
    /** Whether this cast requested that its loopcast end. */
    public boolean stopped;
    public ItemStack tool;
    public int targetSlot = 1;
    public boolean shiftTargetSlot = true;
    public boolean customTargetSlot = false;
    public CompiledSpell cspell;
    private SpellExecutionContext execution;

    public SpellContext setPlayer(EntityPlayer player) {
        caster = player;
        focalPoint = player;
        return this;
    }

    public SpellContext setSpell(SpellDocument spell) {
        cancel();
        execution = null;
        try {
            cspell = new SpellCompiler(BasicSpellPieces.registry()).compile(spell);
        } catch (SpellCompilationException invalid) {
            cspell = null;
        }
        return this;
    }

    public SpellContext setCompiledSpell(CompiledSpell spell) {
        cancel();
        execution = null;
        cspell = spell;
        return this;
    }

    public int getTargetSlot() {
        int slot = targetSlot;
        int cadSlot = PsiAPI.getPlayerCADSlot(caster);
        if (cadSlot == -1) throw new SpellRuntimeException(SpellRuntimeException.NO_CAD);
        // Logical offhand is retained, but bare 1.7.10 has no native inventory slot 40.
        if (customTargetSlot) return targetSlot == 36 ? 40 : targetSlot % 36;
        if (shiftTargetSlot) slot = (cadSlot >= 0 && cadSlot < 9 ? cadSlot : caster.inventory.currentItem) + targetSlot;
        if (slot == -1) return 40;
        if (slot < 0) slot += 10;
        return slot % 9;
    }

    public boolean isValid() {
        return cspell != null;
    }

    public boolean shouldSuppressErrors() {
        CompiledSpell owner = execution == null ? cspell : execution.owner;
        return owner != null && owner.metadata().errorsSuppressed;
    }

    public void safePredict() {
        cspell.safePredict(new SpellCastContext(caster, focalPoint, loopcastIndex, () -> tool, this));
    }

    public void safeExecute() {
        if (caster.worldObj.isRemote) return;
        try {
            if (execution == null) {
                execution = cspell.begin(
                    new SpellCastContext(caster, focalPoint, loopcastIndex, () -> tool, this),
                    message -> caster.addChatMessage(new ChatComponentText(message)));
            }
            execution.owner.resume(execution);
            if (waiting()) DelayedSpellHandler.schedule(this);
        } catch (SpellRuntimeException error) {
            if (!shouldSuppressErrors()) reportError(error);
        } finally {
            if (!waiting()) DelayedSpellHandler.remove(this);
        }
    }

    private void reportError(SpellRuntimeException error) {
        SimpleNetworkWrapper channel = PsiNetwork.channel();
        if (caster instanceof EntityPlayerMP) {
            EntityPlayerMP player = (EntityPlayerMP) caster;
            if (player.playerNetServerHandler == null) return;
            if (channel != null) {
                channel.sendTo(new MessageSpellError(error.getMessage(), error.x(), error.y()), player);
                return;
            }
        }
        ChatComponentTranslation message = new ChatComponentTranslation(error.getMessage());
        message.getChatStyle().setColor(EnumChatFormatting.RED);
        caster.addChatMessage(message);
    }

    boolean waiting() {
        return execution != null && !execution.terminal && !execution.stopped() && execution.delayTicks > 0;
    }

    boolean advanceDelay() {
        if (!waiting()) return false;
        return --execution.delayTicks == 0;
    }

    void cancel() {
        DelayedSpellHandler.remove(this);
        if (execution != null) execution.finish();
    }
}
