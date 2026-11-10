package vazkii.psi.client.programmer;

/** Pure string editing matching the source number component's keystrokes. */
public final class ProgrammerNumberInput {

    private ProgrammerNumberInput() {}

    public static String type(String current, char character) {
        if ("FDfd".indexOf(character) >= 0) {
            return current;
        }
        String next = current;
        if ((next.equals("0") || next.equals("-0")) && "+-.".indexOf(character) < 0) {
            next = next.replace("0", "");
        }
        if (character == '+') {
            next = next.replace("-", "");
        } else if (character == '-') {
            if (!next.startsWith("-")) {
                next = "-" + next;
            }
        } else {
            next += character;
        }
        return accept(current, next);
    }

    public static String backspace(String current) {
        String next = current;
        if (next.length() == 2 && next.startsWith("-")) {
            next = "-0";
        } else if (next.equals("-")) {
            next = "0";
        } else if (!next.isEmpty()) {
            next = next.substring(0, next.length() - 1);
        }
        return accept(current, next);
    }

    private static String accept(String current, String next) {
        if (next.isEmpty()) {
            next = "0";
        }
        next = next.trim();
        if (next.length() > 5) {
            return current;
        }
        try {
            Double.parseDouble(next);
        } catch (NumberFormatException ignored) {
            return current;
        }
        return next.equals(current) ? current : next;
    }
}
