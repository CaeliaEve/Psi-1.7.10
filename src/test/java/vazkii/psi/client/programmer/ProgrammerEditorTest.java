package vazkii.psi.client.programmer;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import org.junit.jupiter.api.Test;

import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;
import vazkii.psi.common.legacy.spell.SpellGridTransforms;
import vazkii.psi.common.spell.SpellCompiler;
import vazkii.psi.common.spell.base.BasicSpellPieces;

/** Exercises real document edits and compiler execution without a client or GL. */
class ProgrammerEditorTest {

    private static final UUID ID = UUID.fromString("b01f49f1-f14f-4d93-aed7-823532a17204");

    // Catches dropped addons, aliasing, non-atomic validation, duplicate history, cap/redo bugs.
    @Test
    void draftEditsAndHistoryPreserveNativeExtensionsAndIsolation() {
        ProgrammerEditor empty = new ProgrammerEditor(null);
        assertEquals(
            0,
            encoded(empty).getTagList("spellList", 10)
                .tagCount());
        assertNotNull(SpellDocumentCodec.read(encoded(empty)));

        SpellDocument initial = SpellDocumentCodec.read(fixture("original", "old comment", 4));
        ProgrammerEditor editor = new ProgrammerEditor(initial);
        initial.put(2, 7, null);
        assertEquals(fixture("original", "old comment", 4), encoded(editor));

        SpellDocument detached = snapshot(editor);
        SpellDocument renamed = detached.withName("renamed");
        detached.put(2, 7, null);
        NBTTagCompound data = renamed.get(2, 7)
            .data();
        data.setString("comment", "new comment");
        data.getCompoundTag("params")
            .setInteger("_target", 2);
        renamed.put(
            2,
            7,
            renamed.get(2, 7)
                .withData(data));
        data.getCompoundTag("pieceAddon")
            .setString("value", "mutated input");
        assertTrue(editor.replace(renamed));
        renamed.put(2, 7, null);
        snapshot(editor).put(2, 7, null);
        assertEquals(fixture("renamed", "new comment", 2), encoded(editor));

        assertTrue(editor.undo());
        assertEquals(fixture("original", "old comment", 4), encoded(editor));
        SpellDocument invalid = snapshot(editor);
        data = invalid.get(2, 7)
            .data();
        data.getCompoundTag("params")
            .setInteger("_target", 6);
        invalid.put(
            2,
            7,
            invalid.get(2, 7)
                .withData(data));
        assertThrows(IllegalArgumentException.class, () -> editor.replace(invalid));
        assertThrows(IllegalArgumentException.class, () -> editor.replace(null));
        assertEquals(fixture("original", "old comment", 4), encoded(editor));
        assertTrue(editor.redo());
        assertEquals(fixture("renamed", "new comment", 2), encoded(editor));
        assertFalse(editor.redo());

        for (int i = 1; i <= 26; i++) {
            assertTrue(editor.replace(snapshot(editor).withName("history " + i)));
            assertFalse(editor.replace(snapshot(editor)));
        }
        for (int i = 25; i >= 1; i--) {
            assertTrue(editor.undo());
            assertEquals("history " + i, snapshot(editor).name());
            assertEquals(ID, snapshot(editor).uuid());
        }
        assertFalse(editor.undo(), "only 25 undo steps survive");
        assertTrue(editor.redo());
        assertEquals("history 2", snapshot(editor).name());
        assertTrue(editor.replace(snapshot(editor).withName("branch")));
        assertFalse(editor.redo(), "a committed edit clears redo");
        assertEquals(ID, snapshot(editor).uuid());
    }

    // Catches source-incompatible keys and snapshots lost across actual grid edits/execution.
    @Test
    void numberKeystrokesAndGridCommandsRemainUndoableAndCompilable() {
        assertAll(
            () -> assertEquals("7", ProgrammerNumberInput.type("0", '7')),
            () -> assertEquals("-7", ProgrammerNumberInput.type("-0", '7')),
            () -> assertEquals("4", ProgrammerNumberInput.type("-4", '+')),
            () -> assertEquals("-4", ProgrammerNumberInput.type("4", '-')),
            () -> assertEquals("-4", ProgrammerNumberInput.type("-4", '-')),
            () -> assertEquals("0.", ProgrammerNumberInput.type("0", '.')),
            () -> assertEquals("0.7", ProgrammerNumberInput.type("0.", '7')),
            () -> assertEquals("12", ProgrammerNumberInput.type("12", ' ')),
            () -> assertEquals("1", ProgrammerNumberInput.type("1", 'e')),
            () -> assertEquals("1E23", ProgrammerNumberInput.type("1E2", '3')),
            () -> assertEquals("12345", ProgrammerNumberInput.type("1234", '5')),
            () -> assertEquals("12.34", ProgrammerNumberInput.type("12.3", '4')),
            () -> assertEquals("12.34", ProgrammerNumberInput.type("12.34", '5')),
            () -> assertEquals("-0", ProgrammerNumberInput.backspace("-7")),
            () -> assertEquals("-0", ProgrammerNumberInput.backspace("-0")),
            () -> assertEquals("0", ProgrammerNumberInput.backspace("7")),
            () -> assertEquals("1", ProgrammerNumberInput.backspace("1.")),
            () -> assertEquals("1E2", ProgrammerNumberInput.backspace("1E2")));
        for (char forbidden : new char[] { 'F', 'D', 'f', 'd', 'x' }) {
            assertEquals("1", ProgrammerNumberInput.type("1", forbidden));
        }

        SpellDocument initial = new SpellDocument("debug", ID);
        NBTTagCompound debug = new NBTTagCompound();
        debug.setString("key", "psi:trick_debug");
        NBTTagCompound params = new NBTTagCompound();
        params.setInteger("_target", 4);
        params.setInteger("_number", 0);
        debug.setTag("params", params);
        initial.put(4, 4, new PieceDocument(debug));
        NBTTagCompound number = new NBTTagCompound();
        number.setString("key", "psi:constant_number");
        number.setString("constantValue", "4");
        initial.put(5, 4, new PieceDocument(number));
        ProgrammerEditor editor = new ProgrammerEditor(initial);
        assertEquals(Collections.singletonList("4.0"), output(editor));

        SpellDocument edit = snapshot(editor);
        number = edit.get(5, 4)
            .data();
        number.setString(
            "constantValue",
            ProgrammerNumberInput.type(ProgrammerNumberInput.backspace(number.getString("constantValue")), '7'));
        edit.put(
            5,
            4,
            edit.get(5, 4)
                .withData(number));
        assertTrue(editor.replace(edit));
        edit.put(5, 4, null);
        assertEquals(Collections.singletonList("7.0"), output(editor));
        assertTrue(editor.undo());
        assertEquals(Collections.singletonList("4.0"), output(editor));
        assertTrue(editor.redo());
        assertEquals(Collections.singletonList("7.0"), output(editor));

        NBTTagCompound beforePaste = encoded(editor);
        edit = snapshot(editor);
        edit.put(6, 4, edit.get(5, 4));
        assertTrue(editor.replace(edit));
        edit.put(6, 4, null);
        assertEquals(
            "7",
            snapshot(editor).get(6, 4)
                .data()
                .getString("constantValue"));
        assertEquals(Collections.singletonList("7.0"), output(editor));
        assertTrue(editor.undo());
        assertEquals(beforePaste, encoded(editor));
        assertTrue(editor.redo());
        assertEquals(
            "7",
            snapshot(editor).get(6, 4)
                .data()
                .getString("constantValue"));

        NBTTagCompound beforeShift = encoded(editor);
        edit = snapshot(editor);
        assertTrue(SpellGridTransforms.shift(edit, 1, 1, true));
        assertTrue(editor.replace(edit));
        assertEquals(Collections.singletonList("7.0"), output(editor));
        assertTrue(editor.undo());
        assertEquals(beforeShift, encoded(editor));
        assertTrue(editor.redo());

        NBTTagCompound beforeRotate = encoded(editor);
        edit = snapshot(editor);
        SpellGridTransforms.rotate(edit, false);
        assertTrue(editor.replace(edit));
        assertEquals(Collections.singletonList("7.0"), output(editor));
        assertTrue(editor.undo());
        assertEquals(beforeRotate, encoded(editor));
        assertTrue(editor.redo());

        NBTTagCompound beforeMirror = encoded(editor);
        edit = snapshot(editor);
        SpellGridTransforms.mirrorVertical(edit);
        assertTrue(editor.replace(edit));
        assertEquals(Collections.singletonList("7.0"), output(editor));
        assertTrue(editor.undo());
        assertEquals(beforeMirror, encoded(editor));
        assertTrue(editor.redo());
        assertEquals(Collections.singletonList("7.0"), output(editor));
        assertEquals(ID, snapshot(editor).uuid());
    }

    private static SpellDocument snapshot(ProgrammerEditor editor) {
        SpellDocument document = editor.document();
        assertNotNull(document, "editor must expose a detached document");
        return document;
    }

    private static NBTTagCompound encoded(ProgrammerEditor editor) {
        return SpellDocumentCodec.write(snapshot(editor));
    }

    private static List<String> output(ProgrammerEditor editor) {
        List<String> output = new ArrayList<>();
        new SpellCompiler(BasicSpellPieces.registry()).compile(SpellDocumentCodec.read(encoded(editor)))
            .execute(output::add);
        return output;
    }

    private static NBTTagCompound fixture(String name, String comment, int target) {
        NBTTagCompound root = new NBTTagCompound();
        root.setBoolean("validSpell", true);
        root.setInteger("psiLegacyFormat", 1);
        root.setString("spellName", name);
        root.setLong("uuidMost", ID.getMostSignificantBits());
        root.setLong("uuidLeast", ID.getLeastSignificantBits());
        root.setTag("modsRequired", new NBTTagList());
        NBTTagCompound rootAddon = new NBTTagCompound();
        rootAddon.setString("value", "root extension");
        root.setTag("rootAddon", rootAddon);
        NBTTagCompound entry = new NBTTagCompound();
        entry.setInteger("x", 2);
        entry.setInteger("y", 7);
        entry.setString("entryAddon", "entry extension");
        NBTTagCompound data = new NBTTagCompound();
        data.setString("key", "foreign:future_piece");
        data.setString("comment", comment);
        NBTTagCompound params = new NBTTagCompound();
        params.setInteger("_target", target);
        data.setTag("params", params);
        NBTTagCompound pieceAddon = new NBTTagCompound();
        pieceAddon.setString("value", "piece extension");
        data.setTag("pieceAddon", pieceAddon);
        entry.setTag("data", data);
        NBTTagList entries = new NBTTagList();
        entries.appendTag(entry);
        root.setTag("spellList", entries);
        return root;
    }
}
