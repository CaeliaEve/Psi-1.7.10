package vazkii.psi.common.spell.base;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.wrapper.EntityListWrapper;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.SpellRuntimeException;

public final class ListSpellPieces {

    private static final String TARGET = "psi.spellparam.target";
    private static final String POSITION = "psi.spellparam.position";
    private static final String LIST = "psi.spellparam.list";
    private static final String LIST1 = "psi.spellparam.list1";
    private static final String LIST2 = "psi.spellparam.list2";
    private static final String NUMBER = "psi.spellparam.number";

    private ListSpellPieces() {}

    static void register(PieceRegistry registry) {
        List<SpellParameter> pair = Arrays
            .asList(param(LIST1, EntityListWrapper.class, false), param(LIST2, EntityListWrapper.class, false));
        registry.register(
            "psi:operator_list_add",
            new Operator(
                EntityListWrapper.class,
                Arrays.asList(param(TARGET, Entity.class, false), param(LIST, EntityListWrapper.class, true)),
                1,
                ListSpellPieces::add));
        registry.register("psi:operator_list_union", new Operator(EntityListWrapper.class, pair, 1, e -> {
            EntityListWrapper left = (EntityListWrapper) required(e, LIST1);
            EntityListWrapper right = (EntityListWrapper) required(e, LIST2);
            return EntityListWrapper.union(left, right);
        }));
        registry.register("psi:operator_list_intersection", new Operator(EntityListWrapper.class, pair, 1, e -> {
            EntityListWrapper left = (EntityListWrapper) required(e, LIST1);
            EntityListWrapper right = (EntityListWrapper) required(e, LIST2);
            return EntityListWrapper.intersection(left, right);
        }));
        registry.register("psi:operator_list_exclusion", new Operator(EntityListWrapper.class, pair, 1, e -> {
            EntityListWrapper left = (EntityListWrapper) required(e, LIST1);
            EntityListWrapper right = (EntityListWrapper) required(e, LIST2);
            return EntityListWrapper.exclusion(left, right);
        }));
        registry.register(
            "psi:operator_list_size",
            new Operator(
                Double.class,
                Collections.singletonList(param(LIST, EntityListWrapper.class, false)),
                1,
                e -> ((EntityListWrapper) required(e, LIST)).size()));
        registry.register(
            "psi:operator_list_index",
            new Operator(
                Entity.class,
                Arrays.asList(param(LIST, EntityListWrapper.class, false), param(NUMBER, Number.class, false)),
                2,
                ListSpellPieces::index));
        registry.register(
            "psi:operator_random_entity",
            new Operator(
                Entity.class,
                Collections.singletonList(param(TARGET, EntityListWrapper.class, false)),
                1,
                e -> {
                    EntityListWrapper list = (EntityListWrapper) e.parameter(TARGET);
                    if (list.size() == 0) throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
                    return list.get(
                        ThreadLocalRandom.current()
                            .nextInt(list.size()));
                }));
        registry.register(
            "psi:operator_list_remove",
            new Operator(
                EntityListWrapper.class,
                Arrays.asList(param(TARGET, Entity.class, false), param(LIST, EntityListWrapper.class, false)),
                1,
                e -> {
                    Entity target = (Entity) e.parameter(TARGET);
                    EntityListWrapper list = (EntityListWrapper) e.parameter(LIST);
                    if (target == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
                    return EntityListWrapper.withRemoved(list, target);
                }));
        registry.register(
            "psi:operator_closest_to_point",
            new Operator(
                Entity.class,
                Arrays.asList(param(POSITION, Vector3.class, false), param(TARGET, EntityListWrapper.class, false)),
                1,
                ListSpellPieces::closestToPoint));
    }

    private static Object closestToPoint(PieceBehavior.Execution execution) {
        EntityListWrapper list = (EntityListWrapper) execution.parameter(TARGET);
        Vector3 position = (Vector3) execution.parameter(POSITION);
        double closest = Double.MAX_VALUE;
        Entity found = null;
        for (Entity entity : list) {
            // Legacy Euclidean adapter: retain Source's per-candidate world access before coordinates.
            World level = execution.castContext()
                .focalPoint().worldObj;
            double x = position.x;
            double y = position.y;
            double z = position.z;
            double entityX = entity.posX;
            double entityY = entity.posY;
            double entityZ = entity.posZ;
            double dx = x - entityX;
            double dy = y - entityY;
            double dz = z - entityZ;
            double distance = dx * dx + dy * dy + dz * dz;
            if (distance < closest) {
                closest = distance;
                found = entity;
            }
        }
        if (found == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
        return found;
    }

    private static SpellParameter param(String name, Class<?> type, boolean optional) {
        return new SpellParameter(name, type, optional, false);
    }

    private static Object required(PieceBehavior.Execution execution, String name) {
        Object value = execution.parameter(name);
        if (value == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
        return value;
    }

    private static EntityListWrapper optionalList(PieceBehavior.Execution execution) {
        try {
            EntityListWrapper value = (EntityListWrapper) execution.parameter(LIST);
            return value == null ? EntityListWrapper.EMPTY : value;
        } catch (SpellRuntimeException error) {
            return EntityListWrapper.EMPTY;
        }
    }

    private static Object add(PieceBehavior.Execution execution) {
        Entity target = (Entity) execution.parameter(TARGET);
        EntityListWrapper list = optionalList(execution);
        if (target == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
        return EntityListWrapper.withAdded(list, target);
    }

    private static Object index(PieceBehavior.Execution execution) {
        int number = ((Number) required(execution, NUMBER)).intValue();
        EntityListWrapper list = (EntityListWrapper) required(execution, LIST);
        if (number < 0 || number >= list.size()) throw new SpellRuntimeException(SpellRuntimeException.OUT_OF_BOUNDS);
        return list.get(number);
    }

    private static final class Operator implements PieceBehavior {

        private final Class<?> type;
        private final List<SpellParameter> parameters;
        private final int complexity;
        private final Function<Execution, Object> action;

        private Operator(Class<?> type, List<SpellParameter> parameters, int complexity,
            Function<Execution, Object> action) {
            this.type = type;
            this.parameters = Collections.unmodifiableList(parameters);
            this.complexity = complexity;
            this.action = action;
        }

        public Kind kind() {
            return Kind.OPERATOR;
        }

        public Class<?> evaluationType() {
            return type;
        }

        public List<SpellParameter> parameters() {
            return parameters;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(complexity);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            return action.apply(execution);
        }
    }
}
