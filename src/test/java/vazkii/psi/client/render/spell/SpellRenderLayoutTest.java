package vazkii.psi.client.render.spell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static vazkii.psi.common.spell.SpellParameter.Side.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import vazkii.psi.client.programmer.ProgrammerPieceCatalog;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;
import vazkii.psi.common.spell.SpellParameter;

class SpellRenderLayoutTest {

    @Test
    void sharedEdgesAndNoneChannelsKeepSourceGeometry() {
        ProgrammerPieceCatalog catalog = ProgrammerPieceCatalog.create();
        SpellDocument spell = new SpellDocument("layout", UUID.fromString("a0640c70-66e4-4028-a21a-f291d3a25c7e"));
        put(catalog, spell, "psi:operator_sum", 1, 1, RIGHT, RIGHT, OFF);
        put(catalog, spell, "psi:operator_vector_sum", 2, 1, LEFT, LEFT, LEFT);
        put(catalog, spell, "psi:cross_connector", 4, 3, RIGHT, RIGHT, LEFT, LEFT);
        put(catalog, spell, "psi:operator_sum", 5, 3, LEFT, LEFT, OFF);
        put(catalog, spell, "psi:connector", 7, 6, TOP);
        put(catalog, spell, "psi:cross_connector", 6, 6, TOP, RIGHT, BOTTOM, OFF);
        spell = SpellDocumentCodec.read(SpellDocumentCodec.write(spell));
        NBTTagCompound before = SpellDocumentCodec.write(spell);
        SpellRenderLayout.Cell first = SpellRenderLayout.cell(spell, catalog, 1, 1, true);
        assertNotNull(first);
        assertNotNull(first.arrows());
        assertEquals(
            2,
            first.arrows()
                .size()); // stub RED: expected 2, actual 0
        assertEquals(
            Arrays.asList(Arrays.asList(RIGHT, 0x3ED22A, 13F, 6F), Arrays.asList(RIGHT, 0x3ED22A, 13F, 8F)),
            arrows(first));
        assertEquals(
            Arrays.asList(
                Arrays.asList(LEFT, 0x3ED22A, -5F, 0F),
                Arrays.asList(LEFT, 0x3ED22A, -5F, 2F),
                Arrays.asList(LEFT, 0x3ED22A, -5F, 4F)),
            arrows(SpellRenderLayout.cell(spell, catalog, 2, 1, true)));
        assertEquals(
            Arrays.asList(Arrays.asList(RIGHT, 0xA0A0A0, 13F, 8F), Arrays.asList(LEFT, 0xA040FF, -5F, 4F)),
            arrows(SpellRenderLayout.cell(spell, catalog, 4, 3, true)));
        assertEquals(
            Arrays.asList(Arrays.asList(LEFT, 0x3ED22A, -5F, 0F), Arrays.asList(LEFT, 0x3ED22A, -5F, 4F)),
            arrows(SpellRenderLayout.cell(spell, catalog, 5, 3, true)));
        assertEquals(
            Arrays.asList(Arrays.asList(TOP, 0xFFFFFF), Arrays.asList(LEFT, 0xFFFFFF)),
            lines(SpellRenderLayout.cell(spell, catalog, 7, 6, true)));
        assertEquals(
            Arrays.asList(
                Arrays.asList(RIGHT, 0xA0A0A0),
                Arrays.asList(RIGHT, 0xA0A0A0),
                Arrays.asList(LEFT, 0xA040FF),
                Arrays.asList(LEFT, 0xA040FF)),
            lines(SpellRenderLayout.cell(spell, catalog, 4, 3, true)));
        assertEquals(
            Arrays
                .asList(Arrays.asList(TOP, 0xA0A0A0), Arrays.asList(RIGHT, 0xA0A0A0), Arrays.asList(BOTTOM, 0xA040FF)),
            lines(SpellRenderLayout.cell(spell, catalog, 6, 6, true)));
        SpellRenderLayout.Cell preview = SpellRenderLayout.cell(spell, catalog, 7, 6, false);
        assertEquals(Collections.emptyList(), arrows(preview));
        assertEquals(Collections.singletonList(Arrays.asList(TOP, 0xFFFFFF)), lines(preview));
        assertEquals(before, SpellDocumentCodec.write(spell));
    }

    private static void put(ProgrammerPieceCatalog catalog, SpellDocument spell, String id, int x, int y,
        SpellParameter.Side... sides) {
        ProgrammerPieceCatalog.Entry entry = catalog.byId(id);
        PieceDocument piece = entry.newPiece();
        for (int i = 0; i < sides.length; i++) piece = entry.withParameter(piece, i, sides[i]);
        spell.put(x, y, piece);
    }

    private static List<List<Object>> arrows(SpellRenderLayout.Cell cell) {
        return cell.arrows()
            .stream()
            .map(a -> Arrays.<Object>asList(a.side(), a.color(), a.x(), a.y()))
            .collect(Collectors.toList());
    }

    private static List<List<Object>> lines(SpellRenderLayout.Cell cell) {
        return cell.lines()
            .stream()
            .map(a -> Arrays.<Object>asList(a.side(), a.color()))
            .collect(Collectors.toList());
    }

}
