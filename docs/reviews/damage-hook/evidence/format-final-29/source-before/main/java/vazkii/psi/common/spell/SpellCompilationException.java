package vazkii.psi.common.spell;

public class SpellCompilationException extends RuntimeException {

    private final int x;
    private final int y;

    public SpellCompilationException(String key) {
        this(key, -1, -1);
    }

    public SpellCompilationException(String key, int x, int y) {
        super(key);
        this.x = x;
        this.y = y;
    }

    public int x() {
        return x;
    }

    public int y() {
        return y;
    }
}
