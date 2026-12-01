package vazkii.psi.client.gui;

import java.util.Locale;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Converts Patchouli's inline tags to text supported by the native book. */
public final class EncyclopaediaMarkup {

    private static final Pattern TAG = Pattern.compile("\\$\\([^)]*\\)");
    private static final char FORMAT = '\u00a7';

    private EncyclopaediaMarkup() {}

    public static String format(String text) {
        return format(text, Function.identity());
    }

    static String format(String text, Function<String, String> translate) {
        Matcher matcher = TAG.matcher(text);
        StringBuffer formatted = new StringBuffer(text.length());
        while (matcher.find()) {
            String tag = matcher.group();
            String replacement = replacement(tag.substring(2, tag.length() - 1), translate);
            matcher.appendReplacement(formatted, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(formatted);
        return formatted.toString();
    }

    private static String replacement(String tag, Function<String, String> translate) {
        switch (tag) {
            case "p":
            case "br2": return "\n\n";
            case "br": return "\n";
            case "thing": return "\u00a73";
            case "item": return "\u00a71";
            case "o": return "\u00a7o";
            case "l": return "\u00a7l";
            case "0":
            case "":
            case "/l": return "\u00a7r";
            default:
                if (tag.startsWith("l:")) return "\u00a71\u00a7n";
                if (tag.startsWith("k:")) return keyLabel(tag.substring(2), translate);
                return "";
        }
    }

    private static String keyLabel(String key, Function<String, String> translate) {
        if ("use".equals(key) || "key.use".equals(key)) return "[Right Click]";
        if (key.isEmpty()) return "";
        String translation = translate.apply(key);
        if (!translation.equals(key)) return "[" + translation + "]";
        if ("psimisc.keybind".equals(key)) return "[Psi Master Keybind]";
        String[] words = key.replaceFirst("^key\\.", "").split("[\\s._:-]+");
        StringBuilder label = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) continue;
            if (label.length() != 0) label.append(' ');
            label.append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
        }
        return label.length() == 0 ? "" : "[" + label + "]";
    }

    /** Carry vanilla colors and styles over explicit line breaks before wrapping each line. */
    static String activeFormatting(String text) {
        StringBuilder active = new StringBuilder();
        for (int i = 0; i + 1 < text.length(); i++) {
            if (text.charAt(i) != FORMAT) continue;
            char code = Character.toLowerCase(text.charAt(++i));
            if (code == 'r') {
                active.setLength(0);
            } else if ("0123456789abcdef".indexOf(code) >= 0) {
                active.setLength(0);
                active.append(FORMAT).append(code);
            } else if ("klmno".indexOf(code) >= 0 && active.indexOf(String.valueOf(code)) < 0) {
                active.append(FORMAT).append(code);
            }
        }
        return active.toString();
    }
}
