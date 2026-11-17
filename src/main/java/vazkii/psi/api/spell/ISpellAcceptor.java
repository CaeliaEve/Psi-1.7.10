package vazkii.psi.api.spell;

import java.util.ArrayList;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.spell.SpellContext;

public interface ISpellAcceptor {

    interface Provider {

        ISpellAcceptor getSpellAcceptor(ItemStack stack);
    }

    static boolean isAcceptor(ItemStack stack) {
        return stack != null && stack.stackSize > 0
            && stack.getItem() instanceof Provider
            && ((Provider) stack.getItem()).getSpellAcceptor(stack) != null;
    }

    static boolean isContainer(ItemStack stack) {
        ISpellAcceptor acceptor = stack != null && stack.stackSize > 0 && stack.getItem() instanceof Provider
            ? ((Provider) stack.getItem()).getSpellAcceptor(stack)
            : null;
        return acceptor != null && acceptor.castableFromSocket();
    }

    static boolean hasSpell(ItemStack stack) {
        ISpellAcceptor acceptor = stack != null && stack.stackSize > 0 && stack.getItem() instanceof Provider
            ? ((Provider) stack.getItem()).getSpellAcceptor(stack)
            : null;
        return acceptor != null && acceptor.containsSpell();
    }

    static ISpellAcceptor acceptor(ItemStack stack) {
        ISpellAcceptor acceptor = stack != null && stack.stackSize > 0 && stack.getItem() instanceof Provider
            ? ((Provider) stack.getItem()).getSpellAcceptor(stack)
            : null;
        if (acceptor == null) throw new IllegalArgumentException("Item stack has no spell acceptor");
        return acceptor;
    }

    void setSpell(EntityPlayer player, SpellDocument spell);

    SpellDocument getSpell();

    default boolean requiresSneakForSpellSet() {
        return false;
    }

    default boolean containsSpell() {
        return getSpell() != null;
    }

    default boolean castableFromSocket() {
        return false;
    }

    default ArrayList<Entity> castSpell(SpellContext context) {
        return null;
    }

    default void predictSpell(SpellContext context) {}

    /**
     * Executes one iteration of a held loopcast. Returning {@code false}
     * terminates the loopcast state for the current player.
     */
    default boolean loopcastSpell(SpellContext context) {
        castSpell(context);
        return false;
    }

    /** Client-side prediction counterpart for one loopcast iteration. */
    default boolean predictLoopcastSpell(SpellContext context) {
        return false;
    }

    default double getCostModifier() {
        return 1.0;
    }

    /**
     * Returns the cost multiplier for the concrete stack being accepted.
     *
     * <p>The no-argument method remains the compatibility entry point used by
     * older integrations.  Stack-aware acceptors may override this overload
     * when the item subtype changes its multiplier.</p>
     */
    default double getCostModifier(ItemStack stack) {
        return getCostModifier();
    }

    default boolean isCADOnlyContainer() {
        return false;
    }
}
