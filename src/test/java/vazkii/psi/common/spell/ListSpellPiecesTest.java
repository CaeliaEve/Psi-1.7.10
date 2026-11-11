package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.wrapper.EntityListWrapper;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class ListSpellPiecesTest {

    private static final String PREFIX = "psi.spellparam.";

    @Test
    void registeredListOperatorsKeepSourceContracts() {
        assertNotNull(
            BasicSpellPieces.registry()
                .resolve("psi:operator_random_entity"));
        PieceRegistry registry = BasicSpellPieces.registry();
        String[] operations = { "add", "union", "intersection", "exclusion", "size", "index" };
        Class<?>[] types = { EntityListWrapper.class, EntityListWrapper.class, EntityListWrapper.class,
            EntityListWrapper.class, Double.class, Entity.class };
        String[][] names = { { "target", "list" }, { "list1", "list2" }, { "list1", "list2" }, { "list1", "list2" },
            { "list" }, { "list", "number" } };
        PieceDocument piece = new PieceDocument(new NBTTagCompound());
        for (int i = 0; i < operations.length; i++) {
            PieceBehavior behavior = registry.resolve("psi:operator_list_" + operations[i]);
            assertNotNull(behavior);
            assertEquals(PieceBehavior.Kind.OPERATOR, behavior.kind());
            assertEquals(types[i], behavior.evaluationType());
            assertNull(behavior.evaluate(piece, null));
            List<SpellParameter> parameters = behavior.parameters();
            assertEquals(names[i].length, parameters.size());
            for (int j = 0; j < parameters.size(); j++) {
                SpellParameter parameter = parameters.get(j);
                String name = names[i][j];
                Class<?> type = name.equals("target") ? Entity.class
                    : name.equals("number") ? Number.class : EntityListWrapper.class;
                assertEquals(PREFIX + name, parameter.name());
                assertEquals(type, parameter.requiredType());
                assertEquals(i == 0 && j == 1, parameter.canDisable());
                assertFalse(parameter.requiresConstant());
                assertEquals(SpellParameter.Side.OFF, parameter.side(piece));
            }
            SpellMetadata metadata = new SpellMetadata();
            behavior.addToMetadata(piece, metadata);
            assertEquals(i == 5 ? 2 : 1, metadata.complexity());
            assertEquals(0, metadata.potency() + metadata.cost() + metadata.projection() + metadata.bandwidth());
        }
        SpellParameter list = new SpellParameter(PREFIX + "list", EntityListWrapper.class, false, false);
        assertTrue(list.canAccept(registry.resolve("psi:operator_list_add")));
        Object[][] selections = { { "random_entity", Entity.class, new Class<?>[] { EntityListWrapper.class } },
            { "list_remove", EntityListWrapper.class, new Class<?>[] { Entity.class, EntityListWrapper.class } } };
        for (Object[] row : selections) {
            PieceBehavior behavior = registry.resolve("psi:operator_" + row[0]);
            assertEquals(PieceBehavior.Kind.OPERATOR, behavior.kind());
            assertEquals(row[1], behavior.evaluationType());
            assertNull(behavior.evaluate(piece, null));
            Class<?>[] parameterTypes = (Class<?>[]) row[2];
            List<SpellParameter> parameters = behavior.parameters();
            assertEquals(parameterTypes.length, parameters.size());
            for (int index = 0; index < parameters.size(); index++) {
                SpellParameter parameter = parameters.get(index);
                assertEquals(PREFIX + (index == 0 ? "target" : "list"), parameter.name());
                assertEquals(parameterTypes[index], parameter.requiredType());
                assertFalse(parameter.canDisable());
                assertFalse(parameter.requiresConstant());
                assertEquals(SpellParameter.Side.OFF, parameter.side(piece));
            }
            SpellMetadata metadata = new SpellMetadata();
            behavior.addToMetadata(piece, metadata);
            assertEquals(1, metadata.complexity());
            assertEquals(0, metadata.potency() + metadata.cost() + metadata.projection() + metadata.bandwidth());
        }
    }

    @Test
    void listErrorsKeepParameterReadOrderAndOptionalFallback() {
        PieceRegistry registry = BasicSpellPieces.registry();
        PieceBehavior add = registry.resolve("psi:operator_list_add");
        List<String> reads = new ArrayList<>();
        nullTarget(add, name -> {
            reads.add(name);
            if (name.equals(PREFIX + "list")) throw new SpellRuntimeException("optional");
            return null;
        });
        assertEquals(Arrays.asList(PREFIX + "target", PREFIX + "list"), reads);
        IllegalStateException unchecked = new IllegalStateException("unchecked");
        assertSame(unchecked, assertThrows(IllegalStateException.class, () -> add.execute(null, (Input) name -> {
            if (name.equals(PREFIX + "list")) throw unchecked;
            return null;
        })));
        SpellRuntimeException target = new SpellRuntimeException("target");
        assertSame(target, failure(add, name -> { throw target; }));
        reads.clear();
        PieceBehavior index = registry.resolve("psi:operator_list_index");
        Input absent = name -> {
            reads.add(name);
            return null;
        };
        nullTarget(index, absent);
        assertEquals(Arrays.asList(PREFIX + "number"), reads);
        reads.clear();
        nullTarget(index, name -> {
            reads.add(name);
            return name.equals(PREFIX + "number") ? .9D : null;
        });
        assertEquals(Arrays.asList(PREFIX + "number", PREFIX + "list"), reads);
        for (String operation : new String[] { "size", "union", "intersection", "exclusion" }) {
            reads.clear();
            PieceBehavior behavior = registry.resolve("psi:operator_list_" + operation);
            nullTarget(behavior, absent);
            assertEquals(Arrays.asList(PREFIX + (operation.equals("size") ? "list" : "list1")), reads);
        }
        reads.clear();
        PieceBehavior remove = registry.resolve("psi:operator_list_remove");
        assertSame(target, failure(remove, name -> {
            reads.add(name);
            if (name.equals(PREFIX + "list")) throw target;
            return null;
        }));
        assertEquals(Arrays.asList(PREFIX + "target", PREFIX + "list"), reads);
        nullTarget(remove, name -> name.equals(PREFIX + "list") ? EntityListWrapper.EMPTY : null);
        PieceBehavior random = registry.resolve("psi:operator_random_entity");
        nullTarget(random, name -> EntityListWrapper.EMPTY);
        assertThrows(NullPointerException.class, () -> random.execute(null, (Input) name -> null));
    }

    @Test
    void closestPointKeepsSourceContractAndReadOrder() {
        PieceRegistry registry = BasicSpellPieces.registry();
        PieceBehavior closest = registry.resolve("psi:operator_closest_to_point");
        assertNotNull(closest);
        PieceDocument piece = new PieceDocument(new NBTTagCompound());
        assertEquals(PieceBehavior.Kind.OPERATOR, closest.kind());
        assertEquals(Entity.class, closest.evaluationType());
        assertNull(closest.evaluate(piece, null));
        List<SpellParameter> parameters = closest.parameters();
        assertEquals(2, parameters.size());
        String[] names = { "position", "target" };
        Class<?>[] types = { Vector3.class, EntityListWrapper.class };
        for (int index = 0; index < names.length; index++) {
            SpellParameter parameter = parameters.get(index);
            assertEquals(PREFIX + names[index], parameter.name());
            assertEquals(types[index], parameter.requiredType());
            assertFalse(parameter.canDisable());
            assertFalse(parameter.requiresConstant());
            assertEquals(SpellParameter.Side.OFF, parameter.side(piece));
        }
        assertTrue(
            parameters.get(0)
                .canAccept(registry.resolve("psi:operator_vector_construct")));
        assertTrue(
            parameters.get(1)
                .canAccept(registry.resolve("psi:operator_list_add")));
        SpellMetadata metadata = new SpellMetadata();
        closest.addToMetadata(piece, metadata);
        assertEquals(1, metadata.complexity());
        assertEquals(0, metadata.potency() + metadata.cost() + metadata.projection() + metadata.bandwidth());
        List<String> reads = new ArrayList<>();
        Input empty = name -> {
            reads.add(name);
            return name.equals(PREFIX + "target") ? EntityListWrapper.EMPTY : null;
        };
        nullTarget(closest, empty);
        assertEquals(Arrays.asList(PREFIX + "target", PREFIX + "position"), reads);
        nullTarget(closest, name -> name.equals(PREFIX + "target") ? EntityListWrapper.EMPTY : new Vector3());
        reads.clear();
        assertThrows(NullPointerException.class, () -> closest.execute(piece, (Input) name -> {
            reads.add(name);
            return null;
        }));
        assertEquals(Arrays.asList(PREFIX + "target", PREFIX + "position"), reads);
        reads.clear();
        SpellRuntimeException target = new SpellRuntimeException("target read");
        assertSame(target, failure(closest, name -> {
            reads.add(name);
            throw target;
        }));
        assertEquals(Arrays.asList(PREFIX + "target"), reads);
        reads.clear();
        SpellRuntimeException position = new SpellRuntimeException("position read");
        assertSame(position, failure(closest, name -> {
            reads.add(name);
            if (name.equals(PREFIX + "position")) throw position;
            return null;
        }));
        assertEquals(Arrays.asList(PREFIX + "target", PREFIX + "position"), reads);
    }

    @Test
    void closestLineValidatesEndpointsBeforeListAndKeepsSourceContract() {
        PieceBehavior line = BasicSpellPieces.registry()
            .resolve("psi:operator_closest_to_line");
        assertNotNull(line);
        PieceDocument piece = new PieceDocument(new NBTTagCompound());
        assertEquals(PieceBehavior.Kind.OPERATOR, line.kind());
        assertEquals(Entity.class, line.evaluationType());
        assertNull(line.evaluate(piece, null));
        List<String> names = Arrays.asList(PREFIX + "ray_start", PREFIX + "ray_end", PREFIX + "list");
        Class<?>[] types = { Vector3.class, Vector3.class, EntityListWrapper.class };
        assertEquals(
            3,
            line.parameters()
                .size());
        for (int i = 0; i < names.size(); i++) {
            SpellParameter parameter = line.parameters()
                .get(i);
            assertEquals(names.get(i), parameter.name());
            assertEquals(types[i], parameter.requiredType());
            assertFalse(parameter.canDisable());
            assertFalse(parameter.requiresConstant());
            assertEquals(SpellParameter.Side.OFF, parameter.side(piece));
        }
        SpellMetadata metadata = new SpellMetadata();
        line.addToMetadata(piece, metadata);
        assertEquals(1, metadata.complexity());
        assertEquals(0, metadata.potency() + metadata.cost() + metadata.projection() + metadata.bandwidth());
        Vector3 start = new Vector3(1, 2, 3);
        Vector3 end = new Vector3(4, 5, 6);
        Object[][] rows = { { null, null, null, 1, "psi.spellerror.nullvector" },
            { new Vector3(-0D, 0, -0D), end, EntityListWrapper.EMPTY, 1, "psi.spellerror.nullvector" },
            { start, null, EntityListWrapper.EMPTY, 2, "psi.spellerror.nullvector" },
            { start, new Vector3(), EntityListWrapper.EMPTY, 2, "psi.spellerror.nullvector" },
            { start, end, null, 3, "psi.spellerror.nulltarget" }, { start, end, EntityListWrapper.EMPTY, 3, null },
            { start, start.copy(), EntityListWrapper.EMPTY, 3, null } };
        List<String> reads = new ArrayList<>();
        for (Object[] row : rows) {
            reads.clear();
            Input input = name -> {
                reads.add(name);
                return row[names.indexOf(name)];
            };
            if (row[4] == null) assertNull(line.execute(piece, input));
            else assertEquals(row[4], failure(line, input).getMessage());
            assertEquals(names.subList(0, (Integer) row[3]), reads);
        }
        for (int i = 0; i < names.size(); i++) {
            final String failing = names.get(i);
            SpellRuntimeException error = new SpellRuntimeException("parameter read");
            reads.clear();
            assertSame(error, failure(line, name -> {
                reads.add(name);
                if (name.equals(failing)) throw error;
                return start;
            }));
            assertEquals(names.subList(0, i + 1), reads);
        }
    }

    private static void nullTarget(PieceBehavior behavior, Input parameters) {
        SpellRuntimeException error = failure(behavior, parameters);
        assertEquals(SpellRuntimeException.NULL_TARGET, error.getMessage());
    }

    private static SpellRuntimeException failure(PieceBehavior behavior, Input parameters) {
        return assertThrows(SpellRuntimeException.class, () -> behavior.execute(null, parameters));
    }

    private interface Input extends PieceBehavior.Execution {

        default void debug(String message) {}

        default void stop() {}
    }
}
