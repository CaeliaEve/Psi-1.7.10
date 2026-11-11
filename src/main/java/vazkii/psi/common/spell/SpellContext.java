package vazkii.psi.common.spell;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;

import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.spell.base.BasicSpellPieces;

/** Mutable cast session. Compiled graphs and execution state are isolated from other casts. */
public final class SpellContext {

    public EntityPlayer caster;
    public Entity focalPoint;
    public int loopcastIndex;
    public ItemStack tool;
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

    public boolean isValid() {
        return cspell != null;
    }

    public boolean shouldSuppressErrors() {
        CompiledSpell owner = execution == null ? cspell : execution.owner;
        return owner != null && owner.metadata().errorsSuppressed;
    }

    public void safePredict() {
        cspell.safePredict(new SpellCastContext(caster, focalPoint, loopcastIndex, () -> tool));
    }

    public void safeExecute() {
        if (caster.worldObj.isRemote) return;
        try {
            if (execution == null) {
                execution = cspell.begin(
                    new SpellCastContext(caster, focalPoint, loopcastIndex, () -> tool),
                    message -> caster.addChatMessage(new ChatComponentText(message)));
            }
            execution.owner.resume(execution);
            if (waiting()) DelayedSpellHandler.schedule(this);
        } catch (SpellRuntimeException error) {
            if (!shouldSuppressErrors()) {
                ChatComponentTranslation message = new ChatComponentTranslation(error.getMessage());
                message.getChatStyle()
                    .setColor(EnumChatFormatting.RED);
                caster.addChatMessage(message);
            }
        } finally {
            if (!waiting()) DelayedSpellHandler.remove(this);
        }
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
