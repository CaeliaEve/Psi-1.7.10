package vazkii.psi.common.spell;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;

/** Reusable compiled actions; evaluation state belongs to each execution. */
public final class CompiledSpell {

    final SpellDocument source;
    final SpellMetadata metadata = new SpellMetadata();
    final Action[][] grid = new Action[SpellDocument.GRID_SIZE][SpellDocument.GRID_SIZE];
    final List<Action> actions = new ArrayList<>();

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
        SpellExecutionContext context = new SpellExecutionContext(Objects.requireNonNull(cast, "cast"), debug);
        ArrayDeque<Action> remaining = new ArrayDeque<>(actions);
        while (!remaining.isEmpty()) {
            Action action = remaining.removeLast();
            context.current = action;
            try {
                Object result = action.behavior.execute(action.piece, context);
                Class<?> type = action.behavior.evaluationType();
                if (type != null && type != Void.class) context.results[action.x][action.y] = result;
            } finally {
                context.current = null;
            }
            if (context.stopped()) break;
        }
        return context;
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
