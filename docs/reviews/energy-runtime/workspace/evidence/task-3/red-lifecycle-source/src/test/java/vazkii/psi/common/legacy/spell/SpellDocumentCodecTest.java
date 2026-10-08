package vazkii.psi.common.legacy.spell;

import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;

import org.junit.jupiter.api.Test;

class SpellDocumentCodecTest {

    private static final UUID ID = UUID.fromString("b01f49f1-f14f-4d93-aed7-823532a17204");

    @Test
    void roundTripPreservesUnknownPieceAndNestedData() {
        NBTTagCompound original = fixture();
        SpellDocument restored = SpellDocumentCodec.read(SpellDocumentCodec.write(SpellDocumentCodec.read(original)));
        NBTTagCompound encoded = SpellDocumentCodec.write(restored);

        assertEquals("向量测试", restored.name());
        assertEquals(ID, restored.uuid());
        assertEquals(1, encoded.getInteger("psiLegacyFormat"));
        assertEquals(
            "foreign:future_piece",
            restored.get(2, 7)
                .data()
                .getString("key"));
        assertEquals(
            2.5,
            restored.get(2, 7)
                .data()
                .getDouble("constantValue"));
        assertEquals(
            "参数与未知数据必须保留",
            restored.get(2, 7)
                .data()
                .getString("comment"));
        assertEquals(
            4,
            restored.get(2, 7)
                .data()
                .getCompoundTag("params")
                .getInteger("_target"));
        assertEquals(
            "nested",
            restored.get(2, 7)
                .data()
                .getCompoundTag("extension")
                .getString("value"));
        assertEquals(
            2,
            restored.get(2, 7)
                .data()
                .getTagList("extras", 8)
                .tagCount());
        assertEquals(
            "other",
            encoded.getCompoundTag("externalRoot")
                .getString("field"));
        assertEquals("future", firstEntry(encoded).getString("entryExtension"));
        assertEquals("alpha", firstMod(encoded).getString("modName"));
        assertEquals("3.2", firstMod(encoded).getString("modVersion"));
        assertEquals("extra", firstMod(encoded).getString("modExtension"));
    }

    @Test
    void legacyCoordinatesDataAndKeySurviveInCurrentShape() {
        NBTTagCompound root = fixture();
        NBTTagCompound entry = firstEntry(root);
        entry.removeTag("x");
        entry.removeTag("y");
        entry.removeTag("data");
        entry.setInteger("spellPosX", 8);
        entry.setInteger("spellPosY", 0);
        NBTTagCompound legacyData = piece();
        legacyData.removeTag("key");
        legacyData.setString("spellKey", "_constant_number");
        entry.setTag("spellData", legacyData);
        root.removeTag("uuidMost");
        root.removeTag("uuidLeast");

        SpellDocument restored = SpellDocumentCodec.read(root);
        NBTTagCompound encoded = SpellDocumentCodec.write(restored);
        NBTTagCompound current = firstEntry(encoded);
        assertNotNull(restored.uuid());
        assertNotNull(restored.get(8, 0));
        assertEquals(
            "_constant_number",
            current.getCompoundTag("data")
                .getString("spellKey"));
        assertTrue(current.hasKey("x"));
        assertTrue(current.hasKey("y"));
        assertFalse(current.hasKey("spellPosX"));
        assertFalse(current.hasKey("spellPosY"));
        assertFalse(current.hasKey("spellData"));
        assertEquals(
            restored.uuid(),
            SpellDocumentCodec.read(encoded)
                .uuid());
    }

    @Test
    void invalidOrAbsentValidityReturnsNull() {
        NBTTagCompound root = fixture();
        root.setBoolean("validSpell", false);
        assertNull(SpellDocumentCodec.read(root));
        root.removeTag("validSpell");
        assertNull(SpellDocumentCodec.read(root));
    }

    @Test
    void malformedRootFieldsAreRejectedWithFieldNames() {
        NBTTagCompound root = fixture();
        root.setString("psiLegacyFormat", "one");
        rejects(root, "psiLegacyFormat");
        root = fixture();
        root.setInteger("psiLegacyFormat", 2);
        rejects(root, "psiLegacyFormat");
        root = fixture();
        root.setInteger("spellName", 3);
        rejects(root, "spellName");
        root = fixture();
        root.setString("uuidMost", "bad");
        rejects(root, "uuidMost");
        root = fixture();
        root.removeTag("uuidLeast");
        rejects(root, "uuidLeast");
        root = fixture();
        root.setString("modsRequired", "bad");
        rejects(root, "modsRequired");
        root = fixture();
        root.setString("spellList", "bad");
        rejects(root, "spellList");
        root = fixture();
        firstMod(root).setInteger("modVersion", 3);
        rejects(root, "modVersion");
    }

    @Test
    void modWithoutVersionSurvivesRoundTrip() {
        NBTTagCompound root = fixture();
        firstMod(root).removeTag("modVersion");

        NBTTagCompound encoded = SpellDocumentCodec.write(SpellDocumentCodec.read(root));

        assertEquals("alpha", firstMod(encoded).getString("modName"));
        assertFalse(firstMod(encoded).hasKey("modVersion"));
        assertNotNull(SpellDocumentCodec.read(encoded));
    }

    @Test
    void nonCompoundListElementsAreRejected() {
        NBTTagCompound root = fixture();
        NBTTagList strings = new NBTTagList();
        strings.appendTag(new NBTTagString("not an entry"));
        root.setTag("spellList", strings);
        rejects(root, "spellList");
        root = fixture();
        root.setTag("modsRequired", strings);
        rejects(root, "modsRequired");
    }

    @Test
    void malformedEntryFieldsAreRejectedWithFieldNames() {
        NBTTagCompound root = fixture();
        firstEntry(root).setString("x", "2");
        rejects(root, "x");
        root = fixture();
        firstEntry(root).setInteger("y", 9);
        rejects(root, "y");
        root = fixture();
        firstEntry(root).removeTag("data");
        rejects(root, "data");
        root = fixture();
        firstEntry(root).getCompoundTag("data")
            .setInteger("key", 3);
        rejects(root, "key");
        root = fixture();
        firstEntry(root).getCompoundTag("data")
            .setString("params", "bad");
        rejects(root, "params");
        root = fixture();
        firstEntry(root).getCompoundTag("data")
            .setInteger("comment", 3);
        rejects(root, "comment");
    }

    @Test
    void malformedParameterDirectionsAreRejectedOnRead() {
        for (int bad : new int[] { -1, 5 }) {
            NBTTagCompound root = fixture();
            firstEntry(root).getCompoundTag("data")
                .getCompoundTag("params")
                .setInteger("_target", bad);
            rejects(root, "params._target");
        }
        NBTTagCompound root = fixture();
        firstEntry(root).getCompoundTag("data")
            .getCompoundTag("params")
            .setString("_target", "north");
        rejects(root, "params._target");
    }

    @Test
    void writingMalformedPublicPieceDataIsRejectedBeforeOutput() {
        NBTTagCompound invalidKey = piece();
        invalidKey.setInteger("key", 4);
        rejectsWrite(invalidKey, "key");

        NBTTagCompound invalidParams = piece();
        invalidParams.setString("params", "bad");
        rejectsWrite(invalidParams, "params");

        NBTTagCompound invalidDirection = piece();
        invalidDirection.getCompoundTag("params")
            .setInteger("_target", 5);
        rejectsWrite(invalidDirection, "params._target");
    }

    @Test
    void duplicateCoordinatesAndMoreThanEightyOneEntriesAreRejected() {
        NBTTagCompound root = fixture();
        root.getTagList("spellList", 10)
            .appendTag(firstEntry(root).copy());
        rejects(root, "spellList");
        root = fixture();
        NBTTagList entries = new NBTTagList();
        for (int i = 0; i < 82; i++) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setInteger("x", i % 9);
            entry.setInteger("y", i / 9 % 9);
            entry.setTag("data", piece());
            entries.appendTag(entry);
        }
        root.setTag("spellList", entries);
        rejects(root, "spellList");
    }

    @Test
    void allCopyBoundariesIsolateDocumentsAndTags() {
        NBTTagCompound source = fixture();
        SpellDocument document = SpellDocumentCodec.read(source);
        source.getCompoundTag("externalRoot")
            .setString("field", "mutated");
        firstEntry(source).getCompoundTag("data")
            .setString("key", "mutated");
        assertEquals(
            "foreign:future_piece",
            document.get(2, 7)
                .data()
                .getString("key"));

        NBTTagCompound extracted = document.get(2, 7)
            .data();
        extracted.getCompoundTag("extension")
            .setString("value", "mutated");
        assertEquals(
            "nested",
            document.get(2, 7)
                .data()
                .getCompoundTag("extension")
                .getString("value"));

        NBTTagCompound encoded = SpellDocumentCodec.write(document);
        encoded.getCompoundTag("externalRoot")
            .setString("field", "mutated again");
        firstEntry(encoded).getCompoundTag("data")
            .setString("key", "mutated again");
        assertEquals(
            "other",
            SpellDocumentCodec.write(document)
                .getCompoundTag("externalRoot")
                .getString("field"));
        assertEquals(
            "foreign:future_piece",
            document.get(2, 7)
                .data()
                .getString("key"));

        SpellDocument copy = document.copy();
        NBTTagCompound replacement = new NBTTagCompound();
        replacement.setString("key", "replacement");
        copy.put(2, 7, new PieceDocument(replacement));
        assertEquals(
            "foreign:future_piece",
            document.get(2, 7)
                .data()
                .getString("key"));
        assertEquals(
            "replacement",
            copy.get(2, 7)
                .data()
                .getString("key"));
    }

    @Test
    void pieceConstructionAndInsertionCopyTheirInput() {
        NBTTagCompound tag = piece();
        PieceDocument piece = new PieceDocument(tag);
        tag.getCompoundTag("params")
            .setInteger("_target", 0);
        SpellDocument spell = new SpellDocument("copy", ID);
        spell.put(1, 1, piece);
        assertEquals(
            4,
            spell.get(1, 1)
                .data()
                .getCompoundTag("params")
                .getInteger("_target"));
        assertEquals(
            ID,
            SpellDocumentCodec.read(SpellDocumentCodec.write(spell))
                .uuid());
        assertThrows(IllegalArgumentException.class, () -> spell.put(9, 0, piece));
    }

    private static NBTTagCompound fixture() {
        NBTTagCompound root = new NBTTagCompound();
        root.setBoolean("validSpell", true);
        root.setString("spellName", "向量测试");
        root.setLong("uuidMost", ID.getMostSignificantBits());
        root.setLong("uuidLeast", ID.getLeastSignificantBits());
        NBTTagList mods = new NBTTagList();
        NBTTagCompound mod = new NBTTagCompound();
        mod.setString("modName", "alpha");
        mod.setString("modVersion", "3.2");
        mod.setString("modExtension", "extra");
        mods.appendTag(mod);
        root.setTag("modsRequired", mods);
        NBTTagList entries = new NBTTagList();
        NBTTagCompound entry = new NBTTagCompound();
        entry.setInteger("x", 2);
        entry.setInteger("y", 7);
        entry.setTag("data", piece());
        entry.setString("entryExtension", "future");
        entries.appendTag(entry);
        root.setTag("spellList", entries);
        NBTTagCompound extension = new NBTTagCompound();
        extension.setString("field", "other");
        root.setTag("externalRoot", extension);
        return root;
    }

    private static NBTTagCompound piece() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("key", "foreign:future_piece");
        tag.setString("comment", "参数与未知数据必须保留");
        tag.setDouble("constantValue", 2.5);
        NBTTagCompound params = new NBTTagCompound();
        params.setInteger("_target", 4);
        tag.setTag("params", params);
        NBTTagCompound extension = new NBTTagCompound();
        extension.setString("value", "nested");
        tag.setTag("extension", extension);
        NBTTagList extras = new NBTTagList();
        extras.appendTag(new NBTTagString("one"));
        extras.appendTag(new NBTTagString("two"));
        tag.setTag("extras", extras);
        return tag;
    }

    private static NBTTagCompound firstEntry(NBTTagCompound root) {
        return root.getTagList("spellList", 10)
            .getCompoundTagAt(0);
    }

    private static NBTTagCompound firstMod(NBTTagCompound root) {
        return root.getTagList("modsRequired", 10)
            .getCompoundTagAt(0);
    }

    private static void rejects(NBTTagCompound root, String field) {
        IllegalArgumentException failure = assertThrows(
            IllegalArgumentException.class,
            () -> SpellDocumentCodec.read(root));
        assertTrue(
            failure.getMessage()
                .contains(field),
            failure.getMessage());
    }

    private static void rejectsWrite(NBTTagCompound data, String field) {
        SpellDocument spell = new SpellDocument("invalid piece", ID);
        spell.put(1, 1, new PieceDocument(data));
        IllegalArgumentException failure = assertThrows(
            IllegalArgumentException.class,
            () -> SpellDocumentCodec.write(spell));
        assertTrue(
            failure.getMessage()
                .contains(field),
            failure.getMessage());
    }
}
