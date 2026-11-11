package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;

import vazkii.psi.api.spell.wrapper.EntityListWrapper;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;
import vazkii.psi.common.spell.CompiledSpell;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellCastContext;
import vazkii.psi.common.spell.SpellCompiler;
import vazkii.psi.common.spell.SpellExecutionContext;
import vazkii.psi.common.spell.SpellRuntimeException;
import vazkii.psi.common.spell.base.BasicSpellPieces;

final class LegacyListPieceScenarios {

    private LegacyListPieceScenarios() {}

    static void run(EntityPlayerMP player) {
        EntityItem low = new EntityItem(player.worldObj);
        EntityItem left = new EntityItem(player.worldObj);
        EntityItem right = new EntityItem(player.worldObj);
        low.setEntityId(10);
        left.setEntityId(20);
        right.setEntityId(20);
        player.setEntityId(30);
        List<Entity> input = new ArrayList<>(Arrays.asList(left, null, low, left));
        EntityListWrapper a = EntityListWrapper.make(input);
        EntityListWrapper b = EntityListWrapper.make(Arrays.asList(right, player));
        input.clear();
        assertEquals(3, a.size());
        assertSame(low, a.get(0));
        assertSame(left, a.get(1));
        assertSame(left, a.get(2));
        assertSame(
            left,
            EntityListWrapper.withAdded(a, right)
                .get(1));
        assertSame(
            right,
            EntityListWrapper.make(Arrays.asList(right, left))
                .get(0));
        EntityListWrapper union = EntityListWrapper.union(a, b);
        EntityListWrapper intersection = EntityListWrapper.intersection(a, b);
        EntityListWrapper exclusion = EntityListWrapper.exclusion(a, b);
        assertEquals(3, union.size());
        assertSame(right, union.get(1));
        assertEquals(2, intersection.size());
        assertSame(left, intersection.get(0));
        assertSame(left, intersection.get(1));
        assertEquals(1, exclusion.size());
        assertSame(low, exclusion.get(0));
        PieceRegistry registry = BasicSpellPieces.registry();
        PieceBehavior.Execution binary = execution(name -> name.equals("psi.spellparam.list1") ? a : b);
        String[] operators = { "union", "intersection", "exclusion" };
        EntityListWrapper[] expected = { union, intersection, exclusion };
        for (int i = 0; i < operators.length; i++) {
            PieceBehavior behavior = registry.resolve("psi:operator_list_" + operators[i]);
            EntityListWrapper actual = (EntityListWrapper) behavior.execute(null, binary);
            assertEquals(expected[i].size(), actual.size());
            for (int j = 0; j < actual.size(); j++) assertSame(expected[i].get(j), actual.get(j));
        }
        Iterator<Entity> iterator = union.iterator();
        iterator.next();
        iterator.remove();
        assertEquals(2, union.size());
        assertEquals(3, a.size());
        assertEquals(2, b.size());
        PieceBehavior add = registry.resolve("psi:operator_list_add");
        EntityListWrapper fallback = (EntityListWrapper) add.execute(null, execution(name -> {
            if (name.equals("psi.spellparam.target")) return player;
            throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
        }));
        assertEquals(1, fallback.size());
        assertSame(player, fallback.get(0));
        SpellCastContext cast = new SpellCastContext(player);
        List<String> output = new ArrayList<>();
        CompiledSpell size = compile(graph(null));
        assertEquals(
            Integer.valueOf(1),
            size.execute(cast, output::add)
                .result(1, 0));
        assertEquals(Collections.singletonList("1"), output);
        SpellDocument index = graph(".9");
        CompiledSpell indexed = compile(index);
        assertEquals(
            4,
            indexed.metadata()
                .complexity());
        assertSame(player, result(indexed, cast));
        for (String value : new String[] { "-.5", "-1", "1" }) {
            index.put(1, 1, number(value));
            CompiledSpell current = compile(index);
            if (value.equals("-.5")) assertSame(player, result(current, cast));
            else fails("psi.spellerror.out_of_bounds", current, cast);
        }
        index.put(1, 1, number(".9"));
        index.put(3, 0, piece("selector_focal_point"));
        CompiledSpell focal = compile(index);
        fails("psi.spellerror.nulltarget", focal, new SpellCastContext(player, null, 0));
        assertSame(player, result(focal, cast));
        Entity[] originalReferences = { low, left, right, left };
        EntityListWrapper repeated = EntityListWrapper.make(Arrays.asList(originalReferences));
        EntityListWrapper firstRemoved = EntityListWrapper.withRemoved(repeated, right);
        assertNotSame(repeated, firstRemoved);
        assertEquals(3, firstRemoved.size());
        assertSame(low, firstRemoved.get(0));
        assertSame(right, firstRemoved.get(1));
        assertSame(left, firstRemoved.get(2));
        assertEquals(originalReferences.length, repeated.size());
        EntityListWrapper absent = EntityListWrapper.withRemoved(repeated, player);
        assertNotSame(repeated, absent);
        assertEquals(originalReferences.length, absent.size());
        for (int position = 0; position < originalReferences.length; position++) {
            assertSame(originalReferences[position], repeated.get(position));
            assertSame(originalReferences[position], absent.get(position));
        }
        SpellDocument selection = graph(null);
        selection.put(1, 0, piece("operator_random_entity", "target", 4));
        SpellExecutionContext picked = compile(selection).execute(cast, ignored -> {});
        EntityListWrapper singleton = (EntityListWrapper) picked.result(2, 0);
        assertEquals(1, singleton.size());
        assertSame(player, singleton.get(0));
        assertSame(player, picked.result(1, 0));
        selection.put(1, 0, piece("operator_list_remove", "target", 2, "list", 4));
        selection.put(1, 1, piece("selector_caster"));
        SpellExecutionContext removed = compile(selection).execute(cast, ignored -> {});
        EntityListWrapper original = (EntityListWrapper) removed.result(2, 0);
        EntityListWrapper empty = (EntityListWrapper) removed.result(1, 0);
        assertNotSame(original, empty);
        assertEquals(0, empty.size());
        assertEquals(1, original.size());
        assertSame(player, original.get(0));
        selection.put(1, 0, piece("operator_random_entity", "target", 4));
        selection.put(2, 0, piece("operator_list_remove", "target", 2, "list", 4));
        selection.put(3, 0, piece("operator_list_add", "target", 4, "list", 0));
        selection.put(4, 0, piece("selector_caster"));
        selection.put(2, 1, piece("selector_caster"));
        fails(SpellRuntimeException.NULL_TARGET, compile(selection), cast);
    }

    private static Object result(CompiledSpell spell, SpellCastContext cast) {
        return spell.execute(cast, ignored -> {})
            .result(1, 0);
    }

    private static void fails(String key, CompiledSpell spell, SpellCastContext cast) {
        assertEquals(
            key,
            assertThrows(SpellRuntimeException.class, () -> spell.execute(cast, ignored -> {})).getMessage());
    }

    private static PieceBehavior.Execution execution(Function<String, Object> read) {
        return new PieceBehavior.Execution() {

            public Object parameter(String name) {
                return read.apply(name);
            }

            public void debug(String message) {}

            public void stop() {}
        };
    }

    private static SpellDocument graph(String value) {
        SpellDocument doc = new SpellDocument("lists", new UUID(0, 97));
        doc.put(0, 0, piece("trick_debug", "target", 4));
        doc.put(
            1,
            0,
            value == null ? piece("operator_list_size", "list", 4)
                : piece("operator_list_index", "list", 4, "number", 2));
        doc.put(2, 0, piece("operator_list_add", "target", 4, "list", 0));
        doc.put(3, 0, piece("selector_caster"));
        if (value != null) doc.put(1, 1, number(value));
        return doc;
    }

    private static PieceDocument number(String value) {
        NBTTagCompound data = piece("constant_number").data();
        data.setString("constantValue", value);
        return new PieceDocument(data);
    }

    private static PieceDocument piece(String id, Object... parameters) {
        NBTTagCompound data = new NBTTagCompound();
        data.setString("key", "psi:" + id);
        NBTTagCompound params = new NBTTagCompound();
        for (int i = 0; i < parameters.length; i += 2)
            params.setInteger("psi.spellparam." + parameters[i], (Integer) parameters[i + 1]);
        data.setTag("params", params);
        return new PieceDocument(data);
    }

    private static CompiledSpell compile(SpellDocument doc) {
        return new SpellCompiler(BasicSpellPieces.registry())
            .compile(SpellDocumentCodec.read(SpellDocumentCodec.write(doc)));
    }
}
