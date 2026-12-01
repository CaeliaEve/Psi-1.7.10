package vazkii.psi.common.spell;

public class SpellRuntimeException extends RuntimeException {

    public static final String MEMORY_OUT_OF_BOUNDS = "psi.spellerror.memoryoutofbounds";
    public static final String DIVIDE_BY_ZERO = "psi.spellerror.dividebyzero";
    public static final String NO_CAD = "psi.spellerror.nocad";
    public static final String LOCKED_MEMORY = "psi.spellerror.lockedmemory";
    public static final String OUT_OF_BOUNDS = "psi.spellerror.out_of_bounds";
    public static final String NULL_TARGET = "psi.spellerror.nulltarget";
    public static final String ARMOR = "psi.spellerror.armor";
    public static final String IMMUNE_TARGET = "psi.spellerror.immunetarget";
    public static final String OUTSIDE_RADIUS = "psi.spellerror.outsideradius";
    public static final String NULL_VECTOR = "psi.spellerror.nullvector";

    private int x;
    private int y;

    public SpellRuntimeException(String key) {
        super(key);
    }

    /** Adds the one-based position of the action that raised this error. */
    public SpellRuntimeException withPosition(int x, int y) {
        this.x = x;
        this.y = y;
        return this;
    }

    public int x() {
        return x;
    }

    public int y() {
        return y;
    }
}
