package vazkii.psi.common.spell;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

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
        if (entries.isEmpty()) throw new SpellCompilationException("psi.spellerror.notricks");
        for (CompiledSpell.Action entry : entries) build(compiled, entry, new HashSet<CompiledSpell.Action>());
        if (compiled.metadata.cost() < 0 || compiled.metadata.potency() < 0) {
            throw new SpellCompilationException("psi.spellerror.statoverflow");
        }
        if (compiled.source.name()
            .isEmpty()) throw new SpellCompilationException("psi.spellerror.noname");
        return compiled;
    }

    private void build(CompiledSpell compiled, CompiledSpell.Action action, Set<CompiledSpell.Action> visited) {
        if (!visited.add(action)) throw error("loop", action.x, action.y);
        if (compiled.actions.remove(action)) {
            compiled.actions.add(action);
        } else {
            compiled.actions.add(action);
            action.behavior.addToMetadata(action.piece, compiled.metadata);
        }
        EnumSet<SpellParameter.Side> usedSides = EnumSet.noneOf(SpellParameter.Side.class);
        Set<CompiledSpell.Action> dependencies = new HashSet<>();
        for (SpellParameter parameter : action.behavior.parameters()) {
            SpellParameter.Side side = parameter.side(action.piece);
            if (side == SpellParameter.Side.OFF) {
                if (!parameter.canDisable()) throw error("unsetparam", action.x, action.y);
                continue;
            }
            if (!usedSides.add(side)) throw error("samesideparams", action.x, action.y);
            int x = action.x + side.offx;
            int y = action.y + side.offy;
            CompiledSpell.Action target = x < 0 || y < 0 || x >= SpellDocument.GRID_SIZE || y >= SpellDocument.GRID_SIZE
                ? null
                : compiled.grid[x][y];
            if (target == null) throw error("nullparam", action.x, action.y);
            if (!parameter.canAccept(target.behavior)) throw error("invalidparam", action.x, action.y);
            action.parameters.put(parameter.name(), target);
            dependencies.add(target);
        }
        for (CompiledSpell.Action dependency : dependencies) {
            build(compiled, dependency, new HashSet<>(visited));
        }
    }

    private static SpellCompilationException error(String suffix, int x, int y) {
        return new SpellCompilationException("psi.spellerror." + suffix, x, y);
    }
}
