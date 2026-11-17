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

    public SpellRuntimeException(String key) {
        super(key);
    }
}
