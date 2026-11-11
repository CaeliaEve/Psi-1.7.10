package vazkii.psi.client.gui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;

import vazkii.psi.api.spell.wrapper.EntityListWrapper;
import vazkii.psi.client.programmer.ProgrammerPieceCatalog;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.SpellParameter;

/** Pure search and page state used by both keyboard and mouse selection. */
public final class ProgrammerPiecePanel {

    private static final int PAGE_SIZE = 25;
    private final ProgrammerPieceCatalog catalog;
    private final Function<String, String> translate;
    private final List<Choice> choices;
    private List<Choice> matches;
    private int page;
    private int cursor;

    public ProgrammerPiecePanel(ProgrammerPieceCatalog catalog, Function<String, String> translate) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.translate = Objects.requireNonNull(translate, "translate");
        List<Choice> all = new ArrayList<>();
        for (ProgrammerPieceCatalog.ConnectorPreset preset : catalog.connectorPresets()) {
            all.add(choice(preset.entry(), preset::newPiece));
        }
        for (ProgrammerPieceCatalog.Entry entry : catalog.all()) {
            if (!entry.id()
                .equals("psi:connector")) all.add(choice(entry, entry::newPiece));
        }
        choices = Collections.unmodifiableList(all);
        search("");
    }

    public void search(String query) {
        String token = query.trim()
            .toLowerCase(Locale.ROOT);
        List<Choice> result = new ArrayList<>();
        for (Choice choice : choices) {
            if (token.isEmpty() || ranking(token, choice.entry()) > 0) result.add(choice);
        }
        Comparator<Choice> names = Comparator.comparing(
            c -> c.entry()
                .sortingName(translate));
        if (token.isEmpty()) result.sort(names);
        else result.sort(
            Comparator.<Choice>comparingInt(c -> ranking(token, c.entry()))
                .reversed()
                .thenComparing(names));
        if (!token.isEmpty() && token.length() <= 5) {
            try {
                Double.parseDouble(token);
                ProgrammerPieceCatalog.Entry number = catalog.byId("psi:constant_number");
                result.add(0, choice(number, () -> {
                    PieceDocument piece = number.newPiece();
                    NBTTagCompound data = piece.data();
                    data.setString("constantValue", token);
                    return piece.withData(data);
                }));
            } catch (NumberFormatException ignored) {
                // Ordinary search text.
            }
        }
        matches = Collections.unmodifiableList(result);
        page = cursor = 0;
    }

    public List<Choice> visible() {
        int start = page * PAGE_SIZE;
        return matches.subList(start, Math.min(start + PAGE_SIZE, matches.size()));
    }

    public int page() {
        return page;
    }

    public int pageCount() {
        return (matches.size() + PAGE_SIZE - 1) / PAGE_SIZE;
    }

    public int cursor() {
        return cursor;
    }

    public void turnPage(int delta) {
        int next = Math.max(0, Math.min(Math.max(0, pageCount() - 1), page + delta));
        if (next != page) {
            page = next;
            cursor = 0;
        }
    }

    public void moveCursor(int delta) {
        int count = visible().size();
        cursor = count == 0 ? 0 : Math.floorMod(cursor + delta, count);
    }

    public Choice selectVisible(int index) {
        if (index < 0 || index >= visible().size()) return null;
        cursor = index;
        return selected();
    }

    public Choice selected() {
        return visible().isEmpty() ? null : matches.get(page * PAGE_SIZE + cursor);
    }

    private int ranking(String token, ProgrammerPieceCatalog.Entry entry) {
        String name = text(entry.nameKey());
        String desc = text(entry.descriptionKey());
        int rank = 0;
        for (String word : token.split("\\s+")) {
            int match;
            if (word.startsWith("in:")) {
                String clipped = word.substring(3);
                if (clipped.isEmpty()) continue;
                match = 0;
                for (ProgrammerPieceCatalog.Parameter parameter : entry.parameters()) {
                    match = Math.max(match, rankText(text(inputTypeKey(parameter.semantics())), clipped));
                }
            } else if (word.startsWith("out:")) {
                String clipped = word.substring(4);
                if (clipped.isEmpty()) continue;
                match = rankText(text(entry.evaluationTypeKey()), clipped);
            } else if (word.startsWith("@")) {
                String clipped = word.substring(1);
                if (clipped.isEmpty()) continue;
                match = rankText(
                    entry.id()
                        .substring(
                            0,
                            entry.id()
                                .indexOf(':')),
                    clipped);
            } else {
                int nameRank = rankText(name, word);
                int descRank = rankText(desc, word);
                if (nameRank <= 0 && descRank <= 0) return 0;
                rank += nameRank + descRank / 2;
                continue;
            }
            if (match <= 0) return 0;
            rank += match;
        }
        return rank;
    }

    private String text(String key) {
        return translate.apply(key)
            .toLowerCase(Locale.ROOT);
    }

    static String inputTypeKey(SpellParameter parameter) {
        if (Number.class.isAssignableFrom(parameter.requiredType())) return "psi.datatype.number";
        if (parameter.requiredType() == SpellParameter.Any.class) return "psi.datatype.any";
        if (Entity.class.isAssignableFrom(parameter.requiredType())) return "psi.datatype.entity";
        if (parameter.requiredType() == EntityListWrapper.class) return "psi.datatype.entity_list_wrapper";
        return "psi.datatype.vector3";
    }

    private static int rankText(String text, String token) {
        if (token.isEmpty()) return 0;
        if (token.startsWith("_")) {
            String clipped = token.substring(1);
            if (clipped.isEmpty() || !text.endsWith(clipped)) return 0;
            int before = text.length() - clipped.length() - 1;
            return before < 0 || !Character.isLetterOrDigit(text.charAt(before)) ? clipped.length() * 3 / 2
                : clipped.length();
        }
        if (token.endsWith("_")) {
            String clipped = token.substring(0, token.length() - 1);
            if (clipped.isEmpty() || !text.startsWith(clipped)) return 0;
            int after = clipped.length();
            return after == text.length() || !Character.isLetterOrDigit(text.charAt(after)) ? clipped.length() * 2
                : clipped.length();
        }
        if (token.startsWith("has:")) token = token.substring(4);
        if (token.isEmpty()) return 0;
        int index = text.indexOf(token);
        if (index < 0) return 0;
        int multiplier = 2;
        if (index == 0 || !Character.isLetterOrDigit(text.charAt(index - 1))) multiplier += 2;
        int after = index + token.length();
        if (after >= text.length() || !Character.isLetterOrDigit(text.charAt(after))) multiplier++;
        return token.length() * multiplier / 2;
    }

    private static Choice choice(ProgrammerPieceCatalog.Entry entry, Supplier<PieceDocument> factory) {
        return new Choice() {

            @Override
            public ProgrammerPieceCatalog.Entry entry() {
                return entry;
            }

            @Override
            public PieceDocument newPiece() {
                return factory.get();
            }
        };
    }

    public interface Choice {

        ProgrammerPieceCatalog.Entry entry();

        PieceDocument newPiece();
    }
}
