package vazkii.psi.common.spell;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Consumer;

import net.minecraft.nbt.NBTTagCompound;

import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;

final class SpellFixtures {

    static final String INPUT = "psi.spellparam.number1";
    static final String SECOND = "psi.spellparam.number2";

    static CompiledSpell compile(PieceRegistry registry, SpellDocument spell) {
        CompiledSpell compiled = new SpellCompiler(registry).compile(spell);
        org.junit.jupiter.api.Assertions.assertNotNull(compiled, "compiler must produce executable spell");
        return compiled;
    }

    static SpellDocument spell(String name) {
        return new SpellDocument(name, new UUID(0, 1));
    }

    static PieceDocument piece(String id, Object... parameters) {
        NBTTagCompound data = new NBTTagCompound();
        data.setString("key", id.contains(":") || id.startsWith("_") ? id : "psi:" + id);
        NBTTagCompound params = new NBTTagCompound();
        for (int i = 0; i < parameters.length; i += 2) {
            params.setInteger((String) parameters[i], (Integer) parameters[i + 1]);
        }
        data.setTag("params", params);
        return new PieceDocument(data);
    }

    static SpellParameter parameter(String name, boolean optional) {
        return new SpellParameter(name, Number.class, optional, false);
    }

    static PieceRegistry registry() {
        PieceRegistry registry = new PieceRegistry();
        registry
            .register("psi:entry", behavior(PieceBehavior.Kind.TRICK, Void.class, Collections.emptyList(), (p, e) -> {
                e.debug("entry");
                return null;
            }));
        registry.register(
            "psi:value",
            behavior(PieceBehavior.Kind.CONSTANT, Integer.class, Collections.emptyList(), (p, e) -> {
                e.debug("value");
                return 7;
            }));
        registry.register(
            "psi:text",
            behavior(PieceBehavior.Kind.CONSTANT, String.class, Collections.emptyList(), (p, e) -> "text"));
        registry.register(
            "psi:read",
            behavior(PieceBehavior.Kind.TRICK, Void.class, Arrays.asList(parameter(INPUT, false)), (p, e) -> {
                e.debug("read:" + e.parameter(INPUT));
                return null;
            }));
        registry.register(
            "psi:operator",
            behavior(PieceBehavior.Kind.OPERATOR, Number.class, Arrays.asList(parameter(INPUT, false)), (p, e) -> {
                e.debug("operator");
                return e.parameter(INPUT);
            }));
        return registry;
    }

    static PieceBehavior behavior(PieceBehavior.Kind kind, Class<?> type, List<SpellParameter> params,
        BiFunction<PieceDocument, PieceBehavior.Execution, Object> function) {
        return behavior(kind, type, params, function, metadata -> {
            metadata.addComplexity(1);
            metadata.addPotency(2);
            metadata.addCost(3);
            metadata.addProjection(4);
            metadata.addBandwidth(5);
        });
    }

    static PieceBehavior behavior(PieceBehavior.Kind kind, Class<?> type, List<SpellParameter> params,
        BiFunction<PieceDocument, PieceBehavior.Execution, Object> function, Consumer<SpellMetadata> contribution) {
        return new PieceBehavior() {

            public Kind kind() {
                return kind;
            }

            public Class<?> evaluationType() {
                return type;
            }

            public List<SpellParameter> parameters() {
                return params;
            }

            public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
                contribution.accept(metadata);
            }

            public Object execute(PieceDocument piece, Execution execution) {
                return function.apply(piece, execution);
            }
        };
    }
}
