package vazkii.psi.common.spell;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

import vazkii.psi.common.legacy.spell.SpellDocument;

/** Remaining actions, results and suspension state owned by one cast session. */
public final class SpellExecutionContext implements PieceBehavior.Execution {

    final CompiledSpell owner;
    final ArrayDeque<CompiledSpell.Action> remaining;
    final Object[][] results = new Object[SpellDocument.GRID_SIZE][SpellDocument.GRID_SIZE];
    CompiledSpell.Action current;
    int delayTicks;
    boolean terminal;
    private final SpellCastContext cast;
    private final Consumer<String> debug;
    private boolean stopped;
    private final Set<Integer> lockedMemorySlots = new HashSet<>();

    SpellExecutionContext(CompiledSpell owner, SpellCastContext cast, Consumer<String> debug) {
        this.owner = Objects.requireNonNull(owner, "owner");
        remaining = new ArrayDeque<>(owner.actions);
        this.cast = Objects.requireNonNull(cast, "cast");
        this.debug = Objects.requireNonNull(debug, "debug");
    }

    @Override
    public SpellCastContext castContext() {
        return cast;
    }

    public Object parameter(String name) {
        if (current == null) throw new IllegalStateException("No current spell action");
        CompiledSpell.Action dependency = current.parameters.get(name);
        Object value = dependency == null ? null : results[dependency.x][dependency.y];
        if (value instanceof Number) {
            double number = ((Number) value).doubleValue();
            if (Double.isNaN(number) || Double.isInfinite(number))
                throw new SpellRuntimeException("psi.spellerror.nan");
        }
        return value;
    }

    public void debug(String message) {
        debug.accept(message);
    }

    public void stop() {
        stopped = true;
    }

    @Override
    public void breakLoop() {
        stop();
        SpellContext slotContext = cast.slotContext();
        if (slotContext != null) slotContext.stopped = true;
    }

    @Override
    public void delay(int ticks) {
        delayTicks = ticks;
    }

    @Override
    public boolean isMemorySlotLocked(int memorySlot) {
        return lockedMemorySlots.contains(memorySlot);
    }

    @Override
    public void lockMemorySlot(int memorySlot) {
        lockedMemorySlots.add(memorySlot);
    }

    void finish() {
        remaining.clear();
        delayTicks = 0;
        terminal = true;
    }

    public boolean stopped() {
        return stopped;
    }

    public Object result(int x, int y) {
        return results[x][y];
    }
}
