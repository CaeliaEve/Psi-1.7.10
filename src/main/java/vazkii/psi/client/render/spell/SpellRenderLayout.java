package vazkii.psi.client.render.spell;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import vazkii.psi.client.programmer.ProgrammerPieceCatalog;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellParameter.Side;

final class SpellRenderLayout {

    private SpellRenderLayout() {}

    static Cell cell(SpellDocument document, ProgrammerPieceCatalog catalog, int x, int y, boolean inGrid) {
        PieceDocument piece = document.get(x, y);
        ProgrammerPieceCatalog.Entry entry = entry(catalog, piece);
        if (entry == null) {
            return new Cell(Collections.emptyList(), Collections.emptyList());
        }
        List<Arrow> arrows = new ArrayList<>();
        List<Line> lines = new ArrayList<>();
        if (entry.id()
            .equals("psi:connector")) {
            addLine(
                lines,
                entry.parameters()
                    .get(0)
                    .semantics()
                    .side(piece),
                0xFFFFFF);
            if (inGrid) {
                for (Side side : Side.values()) {
                    if (side == Side.OFF) continue;
                    PieceDocument neighbour = neighbour(document, x, y, side);
                    ProgrammerPieceCatalog.Entry adjacent = entry(catalog, neighbour);
                    if (adjacent == null) continue;
                    for (ProgrammerPieceCatalog.Parameter parameter : adjacent.parameters()) {
                        if (parameter.semantics()
                            .side(neighbour) == opposite(side)) {
                            addLine(lines, side, 0xFFFFFF);
                            break;
                        }
                    }
                }
            }
        } else if (entry.id()
            .equals("psi:cross_connector")) {
                for (ProgrammerPieceCatalog.Parameter parameter : entry.parameters()) {
                    addLine(
                        lines,
                        parameter.semantics()
                            .side(piece),
                        parameter.color());
                }
            }
        if (inGrid) {
            for (int i = 0; i < entry.parameters()
                .size(); i++) {
                ProgrammerPieceCatalog.Parameter parameter = entry.parameters()
                    .get(i);
                Side side = parameter.semantics()
                    .side(piece);
                if (side == Side.OFF || parameter.arrow() == ProgrammerPieceCatalog.Arrow.NONE) continue;
                int index = arrowCount(entry, piece, side, i);
                int count = arrowCount(
                    entry,
                    piece,
                    side,
                    entry.parameters()
                        .size());
                PieceDocument neighbour = neighbour(document, x, y, side);
                ProgrammerPieceCatalog.Entry adjacent = entry(catalog, neighbour);
                Side opposite = opposite(side);
                if (adjacent != null) {
                    int adjacentCount = arrowCount(
                        adjacent,
                        neighbour,
                        opposite,
                        adjacent.parameters()
                            .size());
                    if (side.ordinal() > opposite.ordinal()) index += adjacentCount;
                    count += adjacentCount;
                }
                float percent = count > 1 ? (float) index / (count - 1) : 0.5F;
                float offset = 4 * percent - 4 * (1 - percent);
                float minX = side.offx == 0 ? 4 + offset : 4 + 9 * side.offx;
                float minY = side.offy == 0 ? 4 + offset : 4 + 9 * side.offy;
                arrows.add(new Arrow(side, parameter.color(), minX, minY));
            }
        }
        return new Cell(arrows, lines);
    }

    private static ProgrammerPieceCatalog.Entry entry(ProgrammerPieceCatalog catalog, PieceDocument piece) {
        return piece == null ? null : catalog.byId(PieceRegistry.id(piece));
    }

    private static PieceDocument neighbour(SpellDocument document, int x, int y, Side side) {
        int nx = x + side.offx;
        int ny = y + side.offy;
        return nx < 0 || ny < 0 || nx >= SpellDocument.GRID_SIZE || ny >= SpellDocument.GRID_SIZE ? null
            : document.get(nx, ny);
    }

    private static Side opposite(Side side) {
        for (Side candidate : Side.values()) {
            if (candidate.offx == -side.offx && candidate.offy == -side.offy) return candidate;
        }
        throw new IllegalArgumentException("No opposite side: " + side);
    }

    private static int arrowCount(ProgrammerPieceCatalog.Entry entry, PieceDocument piece, Side side, int end) {
        int count = 0;
        for (int i = 0; i < end; i++) {
            ProgrammerPieceCatalog.Parameter parameter = entry.parameters()
                .get(i);
            if (parameter.arrow() != ProgrammerPieceCatalog.Arrow.NONE && parameter.semantics()
                .side(piece) == side) {
                count++;
            }
        }
        return count;
    }

    private static void addLine(List<Line> lines, Side side, int color) {
        if (side != Side.OFF) lines.add(new Line(side, color));
    }

    static final class Cell {

        private final List<Arrow> arrows;
        private final List<Line> lines;

        Cell(List<Arrow> arrows, List<Line> lines) {
            this.arrows = Collections.unmodifiableList(new ArrayList<>(arrows));
            this.lines = Collections.unmodifiableList(new ArrayList<>(lines));
        }

        List<Arrow> arrows() {
            return arrows;
        }

        List<Line> lines() {
            return lines;
        }
    }

    static final class Arrow {

        private final Side side;
        private final int color;
        private final float x;
        private final float y;

        Arrow(Side side, int color, float x, float y) {
            this.side = side;
            this.color = color;
            this.x = x;
            this.y = y;
        }

        Side side() {
            return side;
        }

        int color() {
            return color;
        }

        float x() {
            return x;
        }

        float y() {
            return y;
        }
    }

    static final class Line {

        private final Side side;
        private final int color;

        Line(Side side, int color) {
            this.side = side;
            this.color = color;
        }

        Side side() {
            return side;
        }

        int color() {
            return color;
        }
    }
}
