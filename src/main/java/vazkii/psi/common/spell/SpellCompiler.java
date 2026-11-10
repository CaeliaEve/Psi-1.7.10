package vazkii.psi.common.spell;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;

/** Compiles document snapshots using Psi's reusable Action stack ordering. */
public final class SpellCompiler {

    public interface Availability {

        boolean enabled(String id);

        boolean unlocked(String id);
    }

    private final PieceRegistry registry;
    private final Availability availability;

    public SpellCompiler(PieceRegistry registry) {
        this(registry, new Availability() {

            public boolean enabled(String id) {
                return true;
            }

            public boolean unlocked(String id) {
                return true;
            }
        });
    }

    public SpellCompiler(PieceRegistry registry, Availability availability) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.availability = Objects.requireNonNull(availability, "availability");
    }

    public CompiledSpell compile(SpellDocument document) {
        if (document == null) throw new SpellCompilationException("psi.spellerror.nospell");
        CompiledSpell compiled = new CompiledSpell(document.copy());
        List<CompiledSpell.Action> entries = new ArrayList<>();
        // findPieces traverses y then x and adds to the front in the source.
        for (int y = SpellDocument.GRID_SIZE - 1; y >= 0; y--) {
            for (int x = SpellDocument.GRID_SIZE - 1; x >= 0; x--) {
                PieceDocument piece = compiled.source.get(x, y);
                if (piece == null) continue;
                String id = PieceRegistry.id(piece);
                PieceBehavior behavior = registry.resolve(id);
                if (behavior == null) throw error("unknown_piece", x, y);
                if (!availability.enabled(id)) throw error("disabled_piece", x, y);
                if (!availability.unlocked(id)) throw error("locked_piece", x, y);
                CompiledSpell.Action action = new CompiledSpell.Action(x, y, piece, behavior);
                compiled.grid[x][y] = action;
                if (behavior.kind() == PieceBehavior.Kind.TRICK || behavior.kind() == PieceBehavior.Kind.MODIFIER) {
                    entries.add(action);
                }
            }
        }
        Map<CompiledSpell.Action, CompiledSpell.Action> handlerPieces = new HashMap<>();
        Set<CompiledSpell.Action> redirections = new HashSet<>();
        Set<CompiledSpell.Action> evaluating = new HashSet<>();
        for (int y = SpellDocument.GRID_SIZE - 1; y >= 0; y--) {
            for (int x = SpellDocument.GRID_SIZE - 1; x >= 0; x--) {
                CompiledSpell.Action action = compiled.grid[x][y];
                if (action == null || action.behavior.kind() != PieceBehavior.Kind.ERROR_HANDLER
                    || !(action.behavior instanceof PieceErrorCatcher)) continue;
                PieceErrorCatcher catcher = (PieceErrorCatcher) action.behavior;
                ActionEvaluation evaluation = new ActionEvaluation(compiled, action, evaluating, handlerPieces);
                EnumSet<SpellParameter.Side> usedSides = EnumSet.noneOf(SpellParameter.Side.class);
                for (SpellParameter parameter : action.behavior.parameters()) {
                    if (!parameter.name()
                        .equals(catcher.handledParameter()) || checkSideDisabled(parameter, action, usedSides))
                        continue;
                    CompiledSpell.Action target = resolveRedirects(
                        evaluation,
                        x,
                        y,
                        parameter.side(action.piece),
                        redirections);
                    if (target == null) throw error("nullparam", x, y);
                    if (!parameter.canAccept(target.behavior)) throw error("invalidparam", x, y);
                    handlerPieces.put(target, action);
                }
            }
        }
        if (entries.isEmpty()) throw new SpellCompilationException("psi.spellerror.notricks");
        for (CompiledSpell.Action entry : entries) {
            build(
                new ActionEvaluation(compiled, entry, evaluating, handlerPieces),
                new HashSet<CompiledSpell.Action>(),
                redirections);
        }
        if (compiled.metadata.cost() < 0 || compiled.metadata.potency() < 0) {
            throw new SpellCompilationException("psi.spellerror.statoverflow");
        }
        if (compiled.source.name()
            .isEmpty()) throw new SpellCompilationException("psi.spellerror.noname");
        Map<CompiledSpell.Action, CompiledSpell.CatchHandler> handlers = new HashMap<>();
        for (Map.Entry<CompiledSpell.Action, CompiledSpell.Action> binding : handlerPieces.entrySet()) {
            if (!compiled.actions.contains(binding.getKey())) continue;
            CompiledSpell.Action handler = binding.getValue();
            PieceErrorCatcher catcher = (PieceErrorCatcher) handler.behavior;
            handlers.put(
                binding.getKey(),
                new CompiledSpell.CatchHandler(handler, handler.parameters.get(catcher.replacementParameter())));
        }
        compiled.errorHandlers = Collections.unmodifiableMap(new HashMap<>(handlers));
        return compiled;
    }

    private void build(ActionEvaluation evaluation, Set<CompiledSpell.Action> visited,
        Set<CompiledSpell.Action> redirections) {
        CompiledSpell compiled = evaluation.compiled;
        CompiledSpell.Action action = evaluation.action;
        if (!visited.add(action)) throw error("loop", action.x, action.y);
        if (compiled.actions.remove(action)) {
            compiled.actions.add(action);
        } else {
            compiled.actions.add(action);
            action.behavior.addToMetadata(action.piece, compiled.metadata, evaluation);
        }
        CompiledSpell.Action handler = evaluation.handlerPieces.get(action);
        if (handler != null) build(evaluation.at(handler), new HashSet<>(visited), redirections);
        EnumSet<SpellParameter.Side> usedSides = EnumSet.noneOf(SpellParameter.Side.class);
        Set<CompiledSpell.Action> dependencies = new HashSet<>();
        Set<CompiledSpell.Action> handledErrors = new HashSet<>();
        PieceErrorCatcher catcher = action.behavior instanceof PieceErrorCatcher ? (PieceErrorCatcher) action.behavior
            : null;
        for (SpellParameter parameter : action.behavior.parameters()) {
            SpellParameter.Side side = parameter.side(action.piece);
            if (checkSideDisabled(parameter, action, usedSides)) continue;
            CompiledSpell.Action target = resolveRedirects(evaluation, action.x, action.y, side, redirections);
            if (target == null) throw error("nullparam", action.x, action.y);
            if (!parameter.canAccept(target.behavior)) throw error("invalidparam", action.x, action.y);
            if (catcher != null && parameter.name()
                .equals(catcher.replacementParameter())) {
                CompiledSpell.Action handled = action.parameters.get(catcher.handledParameter());
                if (!handled.behavior.evaluationType()
                    .isAssignableFrom(target.behavior.evaluationType()))
                    throw error("invalidparam", action.x, action.y);
            }
            action.parameters.put(parameter.name(), target);
            if (catcher != null && parameter.name()
                .equals(catcher.handledParameter())) handledErrors.add(target);
            else dependencies.add(target);
        }
        for (CompiledSpell.Action dependency : dependencies) {
            Set<CompiledSpell.Action> next = new HashSet<>(visited);
            next.addAll(handledErrors);
            build(evaluation.at(dependency), next, redirections);
        }
    }

    private CompiledSpell.Action resolveRedirects(ActionEvaluation evaluation, int x, int y, SpellParameter.Side side,
        Set<CompiledSpell.Action> redirections) {
        CompiledSpell compiled = evaluation.compiled;
        Map<CompiledSpell.Action, EnumSet<SpellParameter.Side>> traversed = new HashMap<>();
        while (true) {
            x += side.offx;
            y += side.offy;
            CompiledSpell.Action target = x < 0 || y < 0 || x >= SpellDocument.GRID_SIZE || y >= SpellDocument.GRID_SIZE
                ? null
                : compiled.grid[x][y];
            if (target == null || !(target.behavior instanceof PieceRedirector)) return target;
            if (!traversed.computeIfAbsent(target, ignored -> EnumSet.noneOf(SpellParameter.Side.class))
                .add(side)) {
                // Source grid redirection loops have no consumer coordinates attached.
                throw new SpellCompilationException("psi.spellerror.loop");
            }
            // Source walker validates every parameter before remapSide, even an unused channel.
            if (redirections != null && redirections.add(target)) {
                target.behavior.addToMetadata(target.piece, compiled.metadata, evaluation.at(target));
                EnumSet<SpellParameter.Side> usedSides = EnumSet.noneOf(SpellParameter.Side.class);
                for (SpellParameter parameter : target.behavior.parameters()) {
                    checkSideDisabled(parameter, target, usedSides);
                }
            }
            side = ((PieceRedirector) target.behavior).remapSide(target.piece, side);
            if (side == SpellParameter.Side.OFF) return null;
        }
    }

    /** Bound to a snapshot cell; only explicit consumers request compile-time values. */
    private final class ActionEvaluation implements PieceBehavior.Evaluation {

        private final CompiledSpell compiled;
        private final CompiledSpell.Action action;
        private final Set<CompiledSpell.Action> evaluating;
        private final Map<CompiledSpell.Action, CompiledSpell.Action> handlerPieces;

        private ActionEvaluation(CompiledSpell compiled, CompiledSpell.Action action,
            Set<CompiledSpell.Action> evaluating, Map<CompiledSpell.Action, CompiledSpell.Action> handlerPieces) {
            this.compiled = compiled;
            this.action = action;
            this.evaluating = evaluating;
            this.handlerPieces = handlerPieces;
        }

        private ActionEvaluation at(CompiledSpell.Action target) {
            return new ActionEvaluation(compiled, target, evaluating, handlerPieces);
        }

        public Object parameter(String name) {
            for (SpellParameter parameter : action.behavior.parameters()) {
                if (!parameter.name()
                    .equals(name)) continue;
                SpellParameter.Side side = parameter.side(action.piece);
                if (side == SpellParameter.Side.OFF) return null;
                // Metadata reads the real route without triggering the build walker.
                CompiledSpell.Action target = resolveRedirects(this, action.x, action.y, side, null);
                if (target == null || !parameter.canAccept(target.behavior)) return null;
                return target.behavior.evaluate(target.piece, at(target));
            }
            throw new IllegalArgumentException("Unknown spell parameter: " + name);
        }

        public Object withReentryFallback(Object fallback, Supplier<Object> body) {
            if (!evaluating.add(action)) return fallback;
            try {
                return body.get();
            } finally {
                evaluating.remove(action);
            }
        }

        public SpellCompilationException error(String fullKey) {
            return new SpellCompilationException(fullKey, action.x, action.y);
        }
    }

    private boolean checkSideDisabled(SpellParameter parameter, CompiledSpell.Action action,
        EnumSet<SpellParameter.Side> usedSides) {
        SpellParameter.Side side = parameter.side(action.piece);
        if (side == SpellParameter.Side.OFF) {
            if (!parameter.canDisable()) throw error("unsetparam", action.x, action.y);
            return true;
        }
        if (!usedSides.add(side)) throw error("samesideparams", action.x, action.y);
        return false;
    }

    private static SpellCompilationException error(String suffix, int x, int y) {
        return new SpellCompilationException("psi.spellerror." + suffix, x, y);
    }
}
