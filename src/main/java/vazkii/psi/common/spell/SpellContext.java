package vazkii.psi.common.spell;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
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
    public CompiledSpell cspell;

    public SpellContext setPlayer(EntityPlayer player) {
        caster = player;
        focalPoint = player;
        return this;
    }

    public SpellContext setSpell(SpellDocument spell) {
        try {
            cspell = new SpellCompiler(BasicSpellPieces.registry()).compile(spell);
        } catch (SpellCompilationException invalid) {
            cspell = null;
        }
        return this;
    }

    public SpellContext setCompiledSpell(CompiledSpell spell) {
        cspell = spell;
        return this;
    }

    public boolean isValid() {
        return cspell != null;
    }

    public boolean shouldSuppressErrors() {
        return isValid() && cspell.metadata().errorsSuppressed;
    }

    public void safeExecute() {
        if (caster.worldObj.isRemote) return;
        try {
            cspell.execute(
                new SpellCastContext(caster, focalPoint, loopcastIndex),
                message -> caster.addChatMessage(new ChatComponentText(message)));
        } catch (SpellRuntimeException error) {
            if (!shouldSuppressErrors()) {
                ChatComponentTranslation message = new ChatComponentTranslation(error.getMessage());
                message.getChatStyle()
                    .setColor(EnumChatFormatting.RED);
                caster.addChatMessage(message);
            }
        }
    }
}
