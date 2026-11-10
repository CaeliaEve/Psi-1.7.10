package vazkii.psi.client.programmer;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import org.junit.jupiter.api.Test;

import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellCompiler;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class ProgrammerPieceCatalogTest {

    @Test
    void freshSourceDefaultsCompileAfterConnectionAndEditsRespectStoredKeyPriority() {
        ProgrammerPieceCatalog catalog = ProgrammerPieceCatalog.create();
        PieceRegistry registry = BasicSpellPieces.registry();
        assertNotNull(catalog);
        assertEquals(
            30,
            catalog.all()
                .size());
        Set<String> ids = new HashSet<>();
        for (ProgrammerPieceCatalog.Entry entry : catalog.all()) {
            assertTrue(ids.add(entry.id()), "duplicate catalog behavior");
            PieceBehavior actual = registry.resolve(entry.id());
            assertNotNull(actual, entry.id());
            assertEquals(actual.kind(), entry.kind());
            assertEquals(actual.evaluationType(), entry.evaluationType());
            assertEquals(
                actual.parameters()
                    .size(),
                entry.parameters()
                    .size());
            String suffix = entry.id()
                .substring("psi:".length());
            assertEquals("psi.spellpiece." + suffix, entry.nameKey());
            assertEquals(entry.nameKey() + ".desc", entry.descriptionKey());
            assertEquals("psi:textures/spell/" + suffix + ".png", entry.iconPath());
            assertEquals("psi:constant_number".equals(entry.id()), entry.numberInput());
            PieceDocument first = entry.newPiece();
            PieceDocument second = entry.newPiece();
            assertNotSame(first, second);
            NBTTagCompound initial = first.data();
            assertEquals(entry.id(), initial.getString("key"));
            assertEquals(
                !entry.parameters()
                    .isEmpty(),
                initial.hasKey("params"));
            assertEquals(entry.numberInput(), initial.hasKey("constantValue"));
            for (int index = 0; index < actual.parameters()
                .size(); index++) {
                SpellParameter parameter = actual.parameters()
                    .get(index);
                SpellParameter described = entry.parameters()
                    .get(index)
                    .semantics();
                assertEquals(parameter.name(), described.name());
                assertEquals(parameter.requiredType(), described.requiredType());
                assertEquals(parameter.canDisable(), described.canDisable());
                assertEquals(parameter.requiresConstant(), described.requiresConstant());
                String key = "_" + parameter.name()
                    .substring("psi.spellparam.".length());
                assertTrue(
                    initial.getCompoundTag("params")
                        .hasKey(key));
                assertEquals(SpellParameter.Side.OFF, parameter.side(first));
            }
            initial.setString("comment", "detached change");
            assertFalse(
                first.data()
                    .hasKey("comment"));
            if (!actual.parameters()
                .isEmpty()) {
                PieceDocument edited = entry.withParameter(first, 0, SpellParameter.Side.TOP);
                assertEquals(
                    SpellParameter.Side.TOP,
                    actual.parameters()
                        .get(0)
                        .side(edited));
                assertEquals(
                    SpellParameter.Side.OFF,
                    actual.parameters()
                        .get(0)
                        .side(second));
                assertEquals(
                    SpellParameter.Side.OFF,
                    actual.parameters()
                        .get(0)
                        .side(entry.newPiece()));
            }
        }
        assertNull(catalog.byId("foreign:future_piece"));
        assertNull(catalog.byId("psi:trick_explode"));
        assertEquals(
            "psi.datatype.player",
            catalog.byId("psi:selector_caster")
                .evaluationTypeKey());
        assertEquals(
            "psi.datatype.any",
            catalog.byId("psi:connector")
                .evaluationTypeKey());
        assertEquals(
            "psi.datatype.any",
            catalog.byId("psi:cross_connector")
                .evaluationTypeKey());
        assertEquals(
            ProgrammerPieceCatalog.Arrow.IN,
            catalog.byId("psi:cross_connector")
                .parameters()
                .get(0)
                .arrow());
        assertEquals(
            ProgrammerPieceCatalog.Arrow.NONE,
            catalog.byId("psi:cross_connector")
                .parameters()
                .get(1)
                .arrow());
        assertEquals(
            ProgrammerPieceCatalog.Arrow.NONE,
            catalog.byId("psi:cross_connector")
                .parameters()
                .get(3)
                .arrow());
        assertEquals(
            0xA0A0A0,
            catalog.byId("psi:cross_connector")
                .parameters()
                .get(1)
                .color());
        assertEquals(
            0xA040FF,
            catalog.byId("psi:cross_connector")
                .parameters()
                .get(3)
                .color());
        assertEquals(
            0x2AD0D2,
            catalog.byId("psi:operator_vector_rotate")
                .parameters()
                .get(1)
                .color());
        assertEquals(
            4,
            catalog.connectorPresets()
                .size());
        // One representative preset; no complete direction matrix.
        ProgrammerPieceCatalog.ConnectorPreset top = catalog.connectorPresets()
            .get(0);
        assertEquals(SpellParameter.Side.TOP, top.side());
        assertEquals("psi:connector", PieceRegistry.id(top.newPiece()));
        assertEquals(
            1,
            top.newPiece()
                .data()
                .getCompoundTag("params")
                .getInteger("_target"));
        assertEquals(
            0,
            top.entry()
                .newPiece()
                .data()
                .getCompoundTag("params")
                .getInteger("_target"));

        ProgrammerPieceCatalog.Entry debug = catalog.byId("psi:trick_debug");
        ProgrammerPieceCatalog.Entry number = catalog.byId("psi:constant_number");
        assertSame(debug, catalog.byId("_trick_debug"));
        assertThrows(
            UnsupportedOperationException.class,
            () -> catalog.all()
                .clear());
        assertThrows(
            UnsupportedOperationException.class,
            () -> catalog.connectorPresets()
                .clear());
        assertThrows(
            UnsupportedOperationException.class,
            () -> debug.parameters()
                .clear());
        assertThrows(
            IllegalArgumentException.class,
            () -> debug.withParameter(number.newPiece(), 0, SpellParameter.Side.TOP));
        assertThrows(
            IndexOutOfBoundsException.class,
            () -> debug.withParameter(debug.newPiece(), 2, SpellParameter.Side.TOP));
        assertEquals(
            0,
            debug.withParameter(debug.newPiece(), 0, SpellParameter.Side.OFF)
                .data()
                .getCompoundTag("params")
                .getInteger("_target"));
        assertEquals(
            "0",
            number.newPiece()
                .data()
                .getString("constantValue"));
        SpellDocument spell = new SpellDocument("catalog", UUID.fromString("19bc8534-ff55-4e72-9f3a-201601291846"));
        spell.put(4, 4, debug.withParameter(debug.newPiece(), 0, SpellParameter.Side.RIGHT));
        spell.put(5, 4, number.newPiece());
        assertEquals(Collections.singletonList("0.0"), output(spell, registry));

        // A real loaded entry has conflicting full/short keys and extensions at every level.
        NBTTagCompound root = SpellDocumentCodec.write(spell);
        root.setString("rootAddon", "root preserved");
        NBTTagCompound savedEntry = root.getTagList("spellList", 10)
            .getCompoundTagAt(0);
        savedEntry.setString("entryAddon", "entry preserved");
        NBTTagCompound loadedData = savedEntry.getCompoundTag("data");
        loadedData.setString("pieceAddon", "piece preserved");
        loadedData.getCompoundTag("params")
            .setInteger("psi.spellparam.target", 2);
        loadedData.getCompoundTag("params")
            .setInteger("_foreign", 3);
        SpellDocument loaded = SpellDocumentCodec.read(root);
        PieceDocument original = loaded.get(4, 4);
        loaded.put(4, 4, debug.withParameter(original, 0, SpellParameter.Side.TOP));
        loaded.put(5, 4, null);
        loaded.put(4, 3, number.newPiece());
        NBTTagCompound editedData = loaded.get(4, 4)
            .data();
        assertEquals(
            1,
            editedData.getCompoundTag("params")
                .getInteger("psi.spellparam.target"));
        assertEquals(
            4,
            editedData.getCompoundTag("params")
                .getInteger("_target"));
        assertEquals(
            3,
            editedData.getCompoundTag("params")
                .getInteger("_foreign"));
        assertEquals(
            SpellParameter.Side.BOTTOM,
            registry.resolve(original)
                .parameters()
                .get(0)
                .side(original));
        NBTTagCompound encoded = SpellDocumentCodec.write(loaded);
        assertEquals("root preserved", encoded.getString("rootAddon"));
        NBTTagList entries = encoded.getTagList("spellList", 10);
        // Codec writes x then y; number (4,3) precedes debug (4,4).
        assertEquals(
            "entry preserved",
            entries.getCompoundTagAt(1)
                .getString("entryAddon"));
        assertEquals(
            "piece preserved",
            entries.getCompoundTagAt(1)
                .getCompoundTag("data")
                .getString("pieceAddon"));
        assertEquals(Collections.singletonList("0.0"), output(loaded, registry));
    }

    private static List<String> output(SpellDocument spell, PieceRegistry registry) {
        List<String> output = new ArrayList<>();
        new SpellCompiler(registry).compile(SpellDocumentCodec.read(SpellDocumentCodec.write(spell)))
            .execute(output::add);
        return output;
    }
}
