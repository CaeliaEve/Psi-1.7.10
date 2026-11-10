package vazkii.psi.common.spell;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Server END ticks resume each suspended cast once, without repeating admission or payment. */
public final class DelayedSpellHandler {

    private static final DelayedSpellHandler INSTANCE = new DelayedSpellHandler();
    private static final Set<SpellContext> CONTEXTS = new LinkedHashSet<>();
    private static boolean registered;

    private DelayedSpellHandler() {}

    public static synchronized void register() {
        if (registered) return;
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
        registered = true;
    }

    static void schedule(SpellContext context) {
        if (!context.caster.worldObj.isRemote && context.waiting()) CONTEXTS.add(context);
    }

    static void remove(SpellContext context) {
        CONTEXTS.remove(context);
    }

    public static void clear() {
        for (SpellContext context : new ArrayList<>(CONTEXTS)) context.cancel();
        CONTEXTS.clear();
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        for (SpellContext context : new ArrayList<>(CONTEXTS)) {
            if (!CONTEXTS.contains(context)) continue;
            if (context.caster.worldObj.isRemote) {
                context.cancel();
            } else if (!context.waiting()) {
                remove(context);
            } else if (context.advanceDelay()) {
                // Remove first: a second Delay may requeue this context for the next END.
                remove(context);
                context.safeExecute();
            }
        }
    }
}
