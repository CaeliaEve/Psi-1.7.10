package vazkii.psi.client.programmer;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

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
    void wrapperAndDelayExposeActualBehaviorAndSourceResources() throws Exception {
        ProgrammerPieceCatalog catalog = ProgrammerPieceCatalog.create();
        assertNotNull(catalog.byId("psi:constant_wrapper"));
        assertNotNull(catalog.byId("psi:trick_delay"));
        Object[][] entries = {
            { "constant_wrapper", PieceBehavior.Kind.CONSTANT, Double.class, "double",
                new String[] { "target", "constant" }, new boolean[] { false, true }, new int[] { 0xD22A2A, 0x3ED22A },
                "cc4ddfc757cb87ead34d19d65f6f153aa9df7d24727440ba51c519188b646ac3" },
            { "trick_delay", PieceBehavior.Kind.TRICK, Void.class, "void", new String[] { "time" },
                new boolean[] { true }, new int[] { 0x2A55D2 },
                "9484a1f43b8ad12737637d0f6dfd1227b6a5a58bf4576f877c86b126fdfbc5a8" } };
        for (Object[] row : entries) {
            ProgrammerPieceCatalog.Entry entry = catalog.byId("psi:" + row[0]);
            assertEquals(row[1], entry.kind());
            assertEquals(row[2], entry.evaluationType());
            assertEquals("psi.datatype." + row[3], entry.evaluationTypeKey());
            assertFalse(entry.numberInput());
            assertFalse(
                entry.newPiece()
                    .data()
                    .hasKey("constantValue"));
            String[] names = (String[]) row[4];
            boolean[] constants = (boolean[]) row[5];
            int[] colors = (int[]) row[6];
            assertEquals(
                names.length,
                entry.parameters()
                    .size());
            for (int index = 0; index < names.length; index++) {
                ProgrammerPieceCatalog.Parameter parameter = entry.parameters()
                    .get(index);
                assertEquals(
                    "psi.spellparam." + names[index],
                    parameter.semantics()
                        .name());
                assertEquals(
                    Number.class,
                    parameter.semantics()
                        .requiredType());
                assertFalse(
                    parameter.semantics()
                        .canDisable());
                assertEquals(
                    constants[index],
                    parameter.semantics()
                        .requiresConstant());
                assertEquals(
                    SpellParameter.Side.OFF,
                    parameter.semantics()
                        .side(entry.newPiece()));
                assertEquals(colors[index], parameter.color());
                assertEquals(ProgrammerPieceCatalog.Arrow.IN, parameter.arrow());
            }
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream icon = getClass().getResourceAsStream("/assets/psi/textures/spell/" + row[0] + ".png")) {
                assertNotNull(icon, entry.iconPath());
                byte[] buffer = new byte[1024];
                for (int read; (read = icon.read(buffer)) != -1;) {
                    digest.update(buffer, 0, read);
                }
            }
            StringBuilder hash = new StringBuilder();
            for (byte value : digest.digest()) {
                hash.append(String.format("%02x", value & 0xff));
            }
            assertEquals(row[7], hash.toString(), entry.iconPath());
        }
        String[][] text = { { "psi.spellpiece.constant_wrapper", "Constant: Wrapper", "常量:封装" },
            { "psi.spellpiece.constant_wrapper.desc", "A wrapper for a constant for stat calculation",
                "将一个变量封装为常量以用于属性计算" },
            { "psi.spellpiece.trick_delay", "Trick: Sleep", "启动式:休眠" },
            { "psi.spellpiece.trick_delay.desc", "Delays the spell for the amount of ticks passed in", "延迟术式指定tick时间" },
            { "psi.spellparam.constant", "Constant", "常量" }, { "psi.spellparam.time", "Time", "时间" },
            { "psi.spellerror.nonpositiveinteger", "A Number Parameter that needs to be a positive integer isn't",
                "指定的参数必须是一个正整数" } };
        Properties english = language("en_US");
        Properties chinese = language("zh_CN");
        for (String[] row : text) {
            assertEquals(row[1], english.getProperty(row[0]), row[0]);
            assertEquals(row[2], chinese.getProperty(row[0]), row[0]);
        }
    }

    @Test
    void freshSourceDefaultsCompileAfterConnectionAndEditsRespectStoredKeyPriority() throws IOException {
        ProgrammerPieceCatalog catalog = ProgrammerPieceCatalog.create();
        PieceRegistry registry = BasicSpellPieces.registry();
        List<Properties> languages = Arrays.asList(language("en_US"), language("zh_CN"));
        assertNotNull(catalog);
        assertEquals(
            59,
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
            try (InputStream icon = getClass().getResourceAsStream("/assets/psi/textures/spell/" + suffix + ".png")) {
                assertNotNull(icon, entry.iconPath());
            }
            for (Properties language : languages) {
                assertNotNull(language.getProperty(entry.nameKey()), entry.nameKey());
                assertNotNull(language.getProperty(entry.descriptionKey()), entry.descriptionKey());
                assertNotNull(language.getProperty(entry.evaluationTypeKey()), entry.evaluationTypeKey());
            }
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
                for (Properties language : languages) {
                    assertNotNull(language.getProperty(parameter.name()), parameter.name());
                }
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
        // Source ID, parameter order and arrow colors for the 27 additions.
        Object[][] numericEntries = {
            { "operator_subtract", "number1,number2,number3", new int[] { 0xD22A2A, 0x3ED22A, 0x3ED22A } },
            { "operator_multiply", "number1,number2,number3", new int[] { 0x3ED22A, 0x3ED22A, 0x3ED22A } },
            { "operator_divide", "number1,number2,number3", new int[] { 0xD22A2A, 0x3ED22A, 0xD2CC2A } },
            { "operator_integer_divide", "number1,number2,number3", new int[] { 0xD22A2A, 0x3ED22A, 0xD2CC2A } },
            { "operator_modulus", "number1,number2", new int[] { 0xD22A2A, 0x3ED22A } },
            { "operator_min", "number1,number2,number3", new int[] { 0x3ED22A, 0x3ED22A, 0x3ED22A } },
            { "operator_max", "number1,number2,number3", new int[] { 0x3ED22A, 0x3ED22A, 0x3ED22A } },
            { "operator_absolute", "target", new int[] { 0x2A55D2 } },
            { "operator_inverse", "target", new int[] { 0x2A55D2 } },
            { "operator_extract_sign", "target", new int[] { 0x2A55D2 } },
            { "operator_square", "number", new int[] { 0x3ED22A } },
            { "operator_cube", "number", new int[] { 0x3ED22A } },
            { "operator_power", "base,power", new int[] { 0x3ED22A, 0xD22A2A } },
            { "operator_root", "number,root", new int[] { 0x3ED22A, 0xD22A2A } },
            { "operator_square_root", "number", new int[] { 0x3ED22A } },
            { "operator_log", "target,base", new int[] { 0x2A55D2, 0xD22A2A } },
            { "operator_ceiling", "number", new int[] { 0x3ED22A } },
            { "operator_floor", "number", new int[] { 0x3ED22A } },
            { "operator_round", "number", new int[] { 0x3ED22A } },
            { "operator_gamma_function", "number1", new int[] { 0x3ED22A } },
            { "operator_sin", "target", new int[] { 0x2A55D2 } }, { "operator_cos", "target", new int[] { 0x2A55D2 } },
            { "operator_asin", "target", new int[] { 0x2A55D2 } },
            { "operator_acos", "target", new int[] { 0x2A55D2 } }, { "constant_pi", "", new int[0] },
            { "constant_e", "", new int[0] }, { "constant_tau", "", new int[0] } };
        Set<String> numericIds = new HashSet<>();
        for (Object[] row : numericEntries) {
            String id = "psi:" + row[0];
            assertTrue(numericIds.add(id));
            ProgrammerPieceCatalog.Entry entry = catalog.byId(id);
            assertNotNull(entry, id);
            assertEquals("psi.datatype.double", entry.evaluationTypeKey(), id);
            String names = (String) row[1];
            String[] parameters = names.isEmpty() ? new String[0] : names.split(",");
            int[] colors = (int[]) row[2];
            assertEquals(
                parameters.length,
                entry.parameters()
                    .size(),
                id);
            for (int index = 0; index < parameters.length; index++) {
                ProgrammerPieceCatalog.Parameter parameter = entry.parameters()
                    .get(index);
                assertEquals(
                    "psi.spellparam." + parameters[index],
                    parameter.semantics()
                        .name(),
                    id);
                assertEquals(
                    Number.class,
                    parameter.semantics()
                        .requiredType(),
                    id);
                assertEquals(colors[index], parameter.color(), id);
                assertEquals(ProgrammerPieceCatalog.Arrow.IN, parameter.arrow(), id);
            }
        }
        assertEquals(27, numericIds.size());
        assertEquals(
            numericIds,
            catalog.all()
                .subList(30, 57)
                .stream()
                .map(ProgrammerPieceCatalog.Entry::id)
                .collect(Collectors.toSet()));
        for (Properties language : languages) {
            for (String error : Arrays.asList("negativenumber", "nthroot", "nonpositivevalue", "outsidetrigdomain")) {
                assertNotNull(language.getProperty("psi.spellerror." + error), error);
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

    private static Properties language(String locale) throws IOException {
        Properties language = new Properties();
        try (InputStream resource = ProgrammerPieceCatalogTest.class
            .getResourceAsStream("/assets/psi/lang/" + locale + ".lang")) {
            assertNotNull(resource, locale);
            language.load(new InputStreamReader(resource, StandardCharsets.UTF_8));
        }
        return language;
    }
}
