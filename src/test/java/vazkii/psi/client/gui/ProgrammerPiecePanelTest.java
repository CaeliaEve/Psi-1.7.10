package vazkii.psi.client.gui;

import static org.junit.jupiter.api.Assertions.*;
import static vazkii.psi.common.spell.SpellParameter.Side.TOP;

import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import vazkii.psi.client.programmer.ProgrammerPieceCatalog;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;

class ProgrammerPiecePanelTest {

    @Test
    void visiblePageSelectionAndSearchKeepFreshNumericChoices() {
        ProgrammerPieceCatalog catalog = ProgrammerPieceCatalog.create();
        ProgrammerPiecePanel panel = new ProgrammerPiecePanel(catalog, key -> key);
        assertNotNull(panel.visible());
        assertEquals(
            25,
            panel.visible()
                .size()); // stub RED: expected 25, actual 0
        assertEquals(2, panel.pageCount());
        assertEquals(
            Arrays.asList(
                "psi:connector",
                "psi:connector",
                "psi:connector",
                "psi:connector",
                "psi:constant_number",
                "psi:cross_connector"),
            panel.visible()
                .subList(0, 6)
                .stream()
                .map(
                    c -> c.entry()
                        .id())
                .collect(Collectors.toList()));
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
            8,
            panel.visible()
                .size());
        assertEquals(
            "psi:selector_caster",
            panel.selected()
                .entry()
                .id());
        assertEquals(
            "psi:trick_debug",
            panel.selectVisible(7)
                .entry()
                .id());
        assertEquals(
            "psi:trick_debug",
            panel.selected()
                .entry()
                .id());
        panel.moveCursor(1);
        assertEquals(
            "psi:selector_caster",
            panel.selected()
                .entry()
                .id());
        panel.moveCursor(-1);
        assertEquals(
            "psi:trick_debug",
            panel.selected()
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
                .get(4)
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
