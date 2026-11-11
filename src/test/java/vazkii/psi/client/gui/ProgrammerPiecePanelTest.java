package vazkii.psi.client.gui;

import static org.junit.jupiter.api.Assertions.*;
import static vazkii.psi.common.spell.SpellParameter.Side.TOP;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import vazkii.psi.api.spell.wrapper.EntityListWrapper;
import vazkii.psi.client.programmer.ProgrammerPieceCatalog;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;
import vazkii.psi.common.spell.SpellParameter;

class ProgrammerPiecePanelTest {

    @Test
    void numericInputTypesDriveActualNumberSearch() {
        ProgrammerPieceCatalog catalog = ProgrammerPieceCatalog.create();
        assertEquals(
            "psi.datatype.number",
            ProgrammerPiecePanel.inputTypeKey(
                catalog.byId("psi:operator_sum")
                    .parameters()
                    .get(0)
                    .semantics()));
        assertEquals(
            "psi.datatype.vector3",
            ProgrammerPiecePanel.inputTypeKey(
                catalog.byId("psi:operator_vector_sum")
                    .parameters()
                    .get(0)
                    .semantics()));
        assertEquals(
            "psi.datatype.any",
            ProgrammerPiecePanel.inputTypeKey(
                catalog.byId("psi:connector")
                    .parameters()
                    .get(0)
                    .semantics()));
        ProgrammerPiecePanel panel = new ProgrammerPiecePanel(catalog, key -> {
            if (key.equals("psi.datatype.number")) return "number";
            if (key.equals("psi.datatype.any")) return "any";
            if (key.equals("psi.datatype.vector3")) return "vector";
            if (key.equals("psi.datatype.entity")) return "entity";
            if (key.equals("psi.datatype.entity_list_wrapper")) return "entity list";
            return key;
        });
        panel.search("in:number");
        boolean sumFound = false;
        for (int page = 0; page < panel.pageCount(); page++) {
            sumFound |= panel.visible()
                .stream()
                .anyMatch(
                    choice -> choice.entry()
                        .id()
                        .equals("psi:operator_sum"));
            assertTrue(
                panel.visible()
                    .stream()
                    .allMatch(
                        choice -> choice.entry()
                            .parameters()
                            .stream()
                            .anyMatch(
                                parameter -> Number.class.isAssignableFrom(
                                    parameter.semantics()
                                        .requiredType()))));
            assertFalse(
                panel.visible()
                    .stream()
                    .anyMatch(
                        choice -> choice.entry()
                            .id()
                            .equals("psi:operator_vector_sum")));
            panel.turnPage(1);
        }
        assertTrue(sumFound);
        assertEquals(
            "psi.datatype.entity",
            ProgrammerPiecePanel.inputTypeKey(
                catalog.byId("psi:operator_entity_position")
                    .parameters()
                    .get(0)
                    .semantics()));
        panel.search("in:entity");
        List<String> entityInputs = new ArrayList<>();
        for (int page = 0; page < panel.pageCount(); page++) {
            entityInputs.addAll(
                panel.visible()
                    .stream()
                    .map(
                        choice -> choice.entry()
                            .id())
                    .collect(Collectors.toList()));
            panel.turnPage(1);
        }
        assertEquals(
            Arrays.asList(
                "psi:operator_closest_to_line",
                "psi:operator_closest_to_point",
                "psi:operator_entity_axial_look",
                "psi:operator_entity_health",
                "psi:operator_entity_height",
                "psi:operator_entity_look",
                "psi:operator_entity_motion",
                "psi:operator_entity_position",
                "psi:operator_list_add",
                "psi:operator_list_exclusion",
                "psi:operator_list_index",
                "psi:operator_list_intersection",
                "psi:operator_list_remove",
                "psi:operator_list_size",
                "psi:operator_list_union",
                "psi:operator_random_entity",
                "psi:trick_add_motion",
                "psi:trick_blink",
                "psi:trick_fire_resistance",
                "psi:trick_haste",
                "psi:trick_ignite",
                "psi:trick_invisibility",
                "psi:trick_jump_boost",
                "psi:trick_mass_add_motion",
                "psi:trick_mass_blink",
                "psi:trick_mass_exodus",
                "psi:trick_night_vision",
                "psi:trick_regeneration",
                "psi:trick_resistance",
                "psi:trick_slowness",
                "psi:trick_smelt_item",
                "psi:trick_speed",
                "psi:trick_strength",
                "psi:trick_water_breathing",
                "psi:trick_weakness",
                "psi:trick_wither"),
            entityInputs);
        Class<?> wrapper = EntityListWrapper.class;
        ProgrammerPieceCatalog.Entry size = catalog.byId("psi:operator_list_size");
        ProgrammerPieceCatalog.Parameter list = size.parameters()
            .get(0);
        assertEquals("psi.datatype.entity_list_wrapper", ProgrammerPiecePanel.inputTypeKey(list.semantics()));
        panel.search("in:list");
        String[] listInputs = { "psi:operator_closest_to_line", "psi:operator_closest_to_point",
            "psi:operator_list_add", "psi:operator_list_exclusion", "psi:operator_list_index",
            "psi:operator_list_intersection", "psi:operator_list_remove", "psi:operator_list_size",
            "psi:operator_list_union", "psi:operator_random_entity", "psi:trick_mass_add_motion",
            "psi:trick_mass_blink", "psi:trick_mass_exodus" };
        assertEquals(
            listInputs.length,
            panel.visible()
                .size());
        for (int index = 0; index < listInputs.length; index++) {
            ProgrammerPiecePanel.Choice choice = panel.visible()
                .get(index);
            ProgrammerPieceCatalog.Entry entry = choice.entry();
            assertEquals(listInputs[index], entry.id());
            boolean wrapperInput = false;
            for (ProgrammerPieceCatalog.Parameter parameter : entry.parameters()) {
                SpellParameter semantics = parameter.semantics();
                wrapperInput |= wrapper.equals(semantics.requiredType());
            }
            assertTrue(wrapperInput);
        }
        panel.search("out:list");
        String[] listOutputs = { "psi:operator_list_add", "psi:operator_list_exclusion",
            "psi:operator_list_intersection", "psi:operator_list_remove", "psi:operator_list_union",
            "psi:selector_nearby_animals", "psi:selector_nearby_enemies", "psi:selector_nearby_falling_blocks",
            "psi:selector_nearby_items", "psi:selector_nearby_living", "psi:selector_nearby_players",
            "psi:selector_nearby_smeltables", "psi:selector_nearby_vehicles" };
        assertEquals(
            listOutputs.length,
            panel.visible()
                .size());
        for (int index = 0; index < listOutputs.length; index++) {
            ProgrammerPiecePanel.Choice choice = panel.visible()
                .get(index);
            ProgrammerPieceCatalog.Entry entry = choice.entry();
            assertEquals(listOutputs[index], entry.id());
            assertEquals(wrapper, entry.evaluationType());
        }

    }

    @Test
    void visiblePageSelectionAndSearchKeepFreshNumericChoices() {
        ProgrammerPieceCatalog catalog = ProgrammerPieceCatalog.create();
        ProgrammerPiecePanel panel = new ProgrammerPiecePanel(catalog, key -> key);
        assertNotNull(panel.visible());
        assertEquals(
            25,
            panel.visible()
                .size()); // stub RED: expected 25, actual 0
        assertEquals(6, panel.pageCount());
        assertEquals(
            Arrays.asList(
                "psi:connector",
                "psi:connector",
                "psi:connector",
                "psi:connector",
                "psi:cross_connector",
                "psi:error_suppressor"),
            panel.visible()
                .subList(0, 6)
                .stream()
                .map(
                    c -> c.entry()
                        .id())
                .collect(Collectors.toList()));
        assertEquals(
            "psi:operator_closest_to_line",
            panel.visible()
                .get(16)
                .entry()
                .id());
        assertEquals(
            TOP,
            catalog.byId("psi:connector")
                .parameters()
                .get(0)
                .semantics()
                .side(
                    panel.visible()
                        .get(0)
                        .newPiece()));
        panel.turnPage(1);
        assertEquals(1, panel.page());
        assertEquals(
            25,
            panel.visible()
                .size());
        assertEquals(
            "psi:operator_entity_motion",
            panel.selected()
                .entry()
                .id());
        panel.turnPage(1);
        assertEquals(2, panel.page());
        assertEquals(
            25,
            panel.visible()
                .size());
        assertEquals(
            "psi:operator_sin",
            panel.selected()
                .entry()
                .id());
        panel.turnPage(1);
        assertEquals(3, panel.page());
        assertEquals(
            25,
            panel.visible()
                .size());
        assertEquals(
            "psi:selector_item_count",
            panel.selectVisible(3)
                .entry()
                .id());
        assertEquals(
            "psi:selector_item_presence",
            panel.selectVisible(4)
                .entry()
                .id());
        assertEquals(
            "psi:trick_change_slot",
            panel.selectVisible(21)
                .entry()
                .id());
        assertEquals(
            "psi:trick_conjure_block",
            panel.selectVisible(22)
                .entry()
                .id());
        assertEquals(
            "psi:trick_conjure_block",
            panel.selected()
                .entry()
                .id());
        assertEquals(
            "psi:trick_conjure_block_sequence",
            panel.selectVisible(23)
                .entry()
                .id());
        assertEquals(
            "psi:trick_conjure_light",
            panel.selectVisible(24)
                .entry()
                .id());
        panel.turnPage(1);
        assertEquals(4, panel.page());
        assertEquals(
            25,
            panel.visible()
                .size());
        assertEquals(
            "psi:trick_debug",
            panel.selected()
                .entry()
                .id());
        assertEquals(
            "psi:trick_fire_resistance",
            panel.selectVisible(5)
                .entry()
                .id());
        assertEquals(
            "psi:trick_speed",
            panel.selectVisible(24)
                .entry()
                .id());
        panel.moveCursor(1);
        assertEquals(
            "psi:trick_debug",
            panel.selected()
                .entry()
                .id());
        panel.moveCursor(-1);
        assertEquals(
            "psi:trick_speed",
            panel.selected()
                .entry()
                .id());
        panel.turnPage(1);
        assertEquals(5, panel.page());
        assertEquals(
            7,
            panel.visible()
                .size());
        assertEquals(
            "psi:trick_strength",
            panel.selected()
                .entry()
                .id());
        assertEquals(
            "psi:trick_wither",
            panel.selectVisible(6)
                .entry()
                .id());
        String name = "psi.spellpiece.constant_number";
        panel.search(name + "_"); // full-name前缀：不能访问length或length+1
        assertEquals(0, panel.page());
        assertEquals(0, panel.cursor());
        assertEquals(
            1,
            panel.visible()
                .size());
        assertEquals(
            "psi:constant_number",
            panel.selected()
                .entry()
                .id());
        panel.search("_" + name); // full-name后缀：不能charAt(-1)
        assertEquals(
            1,
            panel.visible()
                .size());
        assertEquals(
            "psi:constant_number",
            panel.selected()
                .entry()
                .id());
        panel.search("_"); // 无实际查询词：空结果，不能越界
        assertEquals(Collections.emptyList(), panel.visible());
        assertNull(panel.selected());
        panel.search("2.5");
        ProgrammerPiecePanel.Choice numeric = panel.selected();
        assertNotNull(numeric);
        assertEquals(
            "psi:constant_number",
            numeric.entry()
                .id());
        assertEquals(
            "2.5",
            numeric.newPiece()
                .data()
                .getString("constantValue"));
        SpellDocument spell = new SpellDocument("panel", UUID.fromString("aefb9db0-bc1f-4614-ac59-250a1987f5dc"));
        spell.put(0, 0, numeric.newPiece());
        assertEquals(
            "2.5",
            SpellDocumentCodec.read(SpellDocumentCodec.write(spell))
                .get(0, 0)
                .data()
                .getString("constantValue"));
        assertEquals(
            "0",
            catalog.byId("psi:constant_number")
                .newPiece()
                .data()
                .getString("constantValue"));
        panel.search("");
        assertEquals(
            25,
            panel.visible()
                .size());
        assertEquals(0, panel.page());
        assertEquals(0, panel.cursor());
        assertEquals(
            "0",
            panel.visible()
                .get(7)
                .newPiece()
                .data()
                .getString("constantValue"));
        assertEquals(
            "2.5",
            numeric.newPiece()
                .data()
                .getString("constantValue"));
    }
}
