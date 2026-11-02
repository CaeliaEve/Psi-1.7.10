package vazkii.psi.common.spell;

import java.util.Objects;
import java.util.function.Consumer;

import vazkii.psi.common.legacy.spell.SpellDocument;

/** Result grid, current action and stop state isolated to one invocation. */
public final class SpellExecutionContext implements PieceBehavior.Execution {

    final Object[][] results = new Object[SpellDocument.GRID_SIZE][SpellDocument.GRID_SIZE];
    CompiledSpell.Action current;
    private final SpellCastContext cast;
    private final Consumer<String> debug;
    private boolean stopped;

    SpellExecutionContext(SpellCastContext cast, Consumer<String> debug) {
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

    public boolean stopped() {
        return stopped;
    }

    public Object result(int x, int y) {
        return results[x][y];
    }
}
