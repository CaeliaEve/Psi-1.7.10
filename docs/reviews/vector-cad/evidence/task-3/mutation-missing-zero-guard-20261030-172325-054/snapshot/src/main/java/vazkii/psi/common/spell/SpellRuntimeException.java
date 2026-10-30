package vazkii.psi.common.spell;

public class SpellRuntimeException extends RuntimeException {

    public static final String MEMORY_OUT_OF_BOUNDS = "psi.spellerror.memoryoutofbounds";
    public static final String DIVIDE_BY_ZERO = "psi.spellerror.dividebyzero";

    public SpellRuntimeException(String key) {
        super(key);
    }
}
