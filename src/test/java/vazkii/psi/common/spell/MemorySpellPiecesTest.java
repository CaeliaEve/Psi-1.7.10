package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class MemorySpellPiecesTest {

    @Test
    void sourceMemoryPiecesCompileWithExactParametersAndStats() {
        PieceRegistry registry = BasicSpellPieces.registry();
        assertNotNull(registry.resolve("psi:selector_saved_vector"), "missing source selector_saved_vector");
        assertNotNull(registry.resolve("psi:trick_save_vector"), "missing source trick_save_vector");
        for (boolean writer : new boolean[] { false, true }) {
            String id = writer ? "trick_save_vector" : "selector_saved_vector";
            PieceBehavior behavior = registry.resolve("psi:" + id);
            assertEquals(writer ? PieceBehavior.Kind.TRICK : PieceBehavior.Kind.SELECTOR, behavior.kind());
            assertEquals(writer ? Void.class : Vector3.class, behavior.evaluationType());
            assertEquals(
                writer ? 2 : 1,
                behavior.parameters()
                    .size());
            SpellParameter slot = behavior.parameters()
                .get(0);
            assertEquals("psi.spellparam.number", slot.name());
            assertEquals(Number.class, slot.requiredType());
            assertFalse(slot.canDisable());
            assertTrue(slot.requiresConstant());
            assertFalse(slot.canAccept(registry.resolve("psi:operator_absolute")));
            if (writer) {
                SpellParameter target = behavior.parameters()
                    .get(1);
                assertEquals("psi.spellparam.target", target.name());
                assertEquals(Vector3.class, target.requiredType());
                assertFalse(target.canDisable());
                assertFalse(target.requiresConstant());
            }
            SpellMetadata direct = new SpellMetadata();
            behavior.addToMetadata(piece(id), direct);
            assertEquals(1, direct.complexity());
            assertEquals(0, direct.potency());
            assertEquals(0, direct.cost());
            assertEquals(0, direct.projection());
            SpellDocument doc = document();
            if (writer) {
                doc.put(1, 1, piece(id, "number", 1, "target", 3));
                doc.put(0, 1, piece("operator_vector_construct", "x", 0, "y", 0, "z", 0));
            } else {
                doc.put(0, 1, piece("trick_debug", "target", 4));
                doc.put(1, 1, piece(id, "number", 1));
            }
            for (int number : new int[] { 1, 2 }) {
                doc.put(1, 0, number(Integer.toString(number)));
                SpellMetadata metadata = compile(doc).metadata();
                assertEquals(writer ? 2 : 1, metadata.complexity());
                assertEquals(number * (writer ? 8 : 6), metadata.potency());
                assertEquals(0, metadata.cost());
                assertEquals(0, metadata.projection());
            }
            for (String invalid : new String[] { "0", "1.5" }) {
                doc.put(1, 0, number(invalid));
                SpellCompilationException error = assertThrows(SpellCompilationException.class, () -> compile(doc));
                assertEquals("psi.spellerror.nonpositiveinteger", error.getMessage());
                assertEquals(1, error.x());
                assertEquals(1, error.y());
            }
        }
    }

    @Test
    void actualSessionsKeepOnlyTheirOwnMemoryLocksAcrossDelay() {
        SpellDocument doc = document();
        doc.put(0, 0, piece("trick_delay", "time", 4));
        doc.put(1, 0, number("1"));
        doc.put(0, 2, piece("trick_debug", "target", 4));
        doc.put(1, 2, number("9"));
        CompiledSpell compiled = compile(doc);
        SpellCastContext input = SpellCastContext.EMPTY;
        List<String> output = new ArrayList<>();
        SpellExecutionContext first = compiled.begin(input, output::add);
        assertFalse(first.isMemorySlotLocked(0));
        assertFalse(first.isMemorySlotLocked(1));
        first.lockMemorySlot(0);
        assertTrue(first.isMemorySlotLocked(0));
        assertFalse(first.isMemorySlotLocked(1));
        compiled.resume(first);
        assertEquals(1, first.delayTicks);
        assertTrue(first.isMemorySlotLocked(0));
        assertTrue(output.isEmpty());
        first.delayTicks = 0;
        compiled.resume(first);
        assertEquals(Collections.singletonList("9.0"), output);
        assertTrue(first.isMemorySlotLocked(0));
        List<String> secondOutput = new ArrayList<>();
        SpellExecutionContext second = compiled.begin(input, secondOutput::add);
        assertNotSame(first, second);
        assertFalse(second.isMemorySlotLocked(0));
        assertFalse(second.isMemorySlotLocked(1));
        compiled.resume(second);
        assertEquals(1, second.delayTicks);
        second.delayTicks = 0;
        compiled.resume(second);
        assertEquals(Collections.singletonList("9.0"), secondOutput);
        assertFalse(second.isMemorySlotLocked(0));
        assertFalse(second.isMemorySlotLocked(1));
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

    private static PieceDocument number(String value) {
        NBTTagCompound data = piece("constant_number").data();
        data.setString("constantValue", value);
        return new PieceDocument(data);
    }

    private static SpellDocument document() {
        return new SpellDocument("memory", new UUID(0, 94));
    }

    private static CompiledSpell compile(SpellDocument doc) {
        return new SpellCompiler(BasicSpellPieces.registry())
            .compile(SpellDocumentCodec.read(SpellDocumentCodec.write(doc)));
    }
}
