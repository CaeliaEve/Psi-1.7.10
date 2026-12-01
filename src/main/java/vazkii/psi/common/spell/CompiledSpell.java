package vazkii.psi.common.spell;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

import vazkii.psi.api.spell.IClientPredictable;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;

/** Reusable compiled actions; evaluation state belongs to each execution. */
public final class CompiledSpell {

    final SpellDocument source;
    final SpellMetadata metadata = new SpellMetadata();
    final Action[][] grid = new Action[SpellDocument.GRID_SIZE][SpellDocument.GRID_SIZE];
    final List<Action> actions = new ArrayList<>();
    Map<Action, CatchHandler> errorHandlers = Collections.emptyMap();

    CompiledSpell(SpellDocument source) {
        this.source = source;
        metadata.setBandwidth(source);
    }

    public SpellMetadata metadata() {
        return metadata;
    }

    public SpellExecutionContext execute(Consumer<String> debug) {
        return execute(SpellCastContext.EMPTY, debug);
    }

    public SpellExecutionContext execute(SpellCastContext cast, Consumer<String> debug) {
        SpellExecutionContext context = begin(cast, debug);
        resume(context);
        return context;
    }

    SpellExecutionContext begin(SpellCastContext cast, Consumer<String> debug) {
        return new SpellExecutionContext(
            this,
            cast == SpellCastContext.EMPTY ? new SpellCastContext(null) : cast,
            debug);
    }

    public void safePredict(SpellCastContext cast) {
        if (!cast.caster().worldObj.isRemote) return;
        SpellExecutionContext context = begin(cast, ignored -> {});
        try {
            resume(context, true);
        } catch (SpellRuntimeException ignored) {
            // Authoritative execution supplies runtime feedback.
        } finally {
            context.current = null;
            context.finish();
        }
    }

    void resume(SpellExecutionContext context) {
        resume(context, false);
    }

    private void resume(SpellExecutionContext context, boolean prediction) {
        if (context.owner != this) throw new IllegalArgumentException("Execution belongs to another spell");
        if (context.terminal || context.delayTicks > 0) return;
        try {
            while (!context.remaining.isEmpty()) {
                Action action = context.remaining.removeLast();
                if (prediction && action.behavior.kind() == PieceBehavior.Kind.TRICK
                    && !(action.behavior instanceof IClientPredictable)) {
                    context.finish();
                    return;
                }
                context.current = action;
                try {
                    Object result = prediction && action.behavior instanceof IClientPredictable
                        ? ((IClientPredictable) action.behavior).executePrediction(action.piece, context)
                        : action.behavior.execute(action.piece, context);
                    Class<?> type = action.behavior.evaluationType();
                    if (type != null && type != Void.class) context.results[action.x][action.y] = result;
                } catch (SpellRuntimeException error) {
                    CatchHandler handler = errorHandlers.get(action);
                    if (handler == null) throw error.withPosition(action.x + 1, action.y + 1);
                    Class<?> type = action.behavior.evaluationType();
                    if (type != null && type != Void.class) {
                        Action fallback = handler.fallback;
                        context.results[action.x][action.y] = context.results[fallback.x][fallback.y];
                    }
                } finally {
                    context.current = null;
                }
                if (context.stopped()) {
                    context.finish();
                    return;
                }
                // Even a trailing Delay retains its pending tick.
                if (context.delayTicks > 0) return;
            }
            context.finish();
        } catch (RuntimeException error) {
            context.finish();
            throw error;
        }
    }

    static final class CatchHandler {

        final Action handler;
        final Action fallback;

        CatchHandler(Action handler, Action fallback) {
            this.handler = handler;
            this.fallback = fallback;
        }
    }

    static final class Action {

        final int x;
        final int y;
        final PieceDocument piece;
        final PieceBehavior behavior;
        final Map<String, Action> parameters = new HashMap<>();
        private final int contentHash;

        Action(int x, int y, PieceDocument piece, PieceBehavior behavior) {
            this.x = x;
            this.y = y;
            this.piece = piece;
            this.behavior = behavior;
            // Raw snapshot NBT is stable; canonical component serialization is a later parity step.
            contentHash = Objects.hash(x, y, piece.data());
        }

        @Override
        public int hashCode() {
            return contentHash;
        }
    }
}
