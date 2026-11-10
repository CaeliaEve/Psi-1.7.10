package vazkii.psi.client.programmer;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;

import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;

/** An independent spell draft with bounded local edit history. */
public final class ProgrammerEditor {

    private static final int UNDO_LIMIT = 25;

    private final Deque<SpellDocument> undo = new ArrayDeque<>();
    private final Deque<SpellDocument> redo = new ArrayDeque<>();
    private SpellDocument document;

    public ProgrammerEditor(SpellDocument initial) {
        SpellDocument source = initial == null ? new SpellDocument("", UUID.randomUUID()) : initial;
        document = SpellDocumentCodec.read(SpellDocumentCodec.write(source));
    }

    public SpellDocument document() {
        return document.copy();
    }

    public boolean replace(SpellDocument next) {
        NBTTagCompound encoded = SpellDocumentCodec.write(next);
        SpellDocument validated = SpellDocumentCodec.read(encoded);
        if (encoded.equals(SpellDocumentCodec.write(document))) {
            return false;
        }
        if (undo.size() == UNDO_LIMIT) {
            undo.removeFirst();
        }
        undo.addLast(document.copy());
        document = validated;
        redo.clear();
        return true;
    }

    public boolean undo() {
        if (undo.isEmpty()) {
            return false;
        }
        redo.addLast(document.copy());
        document = undo.removeLast();
        return true;
    }

    public boolean redo() {
        if (redo.isEmpty()) {
            return false;
        }
        undo.addLast(document.copy());
        document = redo.removeLast();
        return true;
    }
}
