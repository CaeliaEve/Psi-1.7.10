package vazkii.psi.common.spell;

import net.minecraft.nbt.NBTTagCompound;

import vazkii.psi.common.legacy.spell.PieceDocument;

/** Input type and NBT direction contract for a component parameter. */
public final class SpellParameter {

    /** Marker type accepting every source evaluation type. */
    public static final class Any {

        private Any() {}
    }

    /** Ordinals are the persisted Psi directions, with y increasing downward. */
    public enum Side {

        OFF(0, 0),
        TOP(0, -1),
        BOTTOM(0, 1),
        LEFT(-1, 0),
        RIGHT(1, 0);

        public final int offx;
        public final int offy;

        Side(int x, int y) {
            offx = x;
            offy = y;
        }
    }

    private final String name;
    private final Class<?> requiredType;
    private final boolean canDisable;
    private final boolean requiresConstant;

    public SpellParameter(String name, Class<?> requiredType, boolean canDisable, boolean requiresConstant) {
        this.name = name;
        this.requiredType = requiredType;
        this.canDisable = canDisable;
        this.requiresConstant = requiresConstant;
    }

    public String name() {
        return name;
    }

    public Class<?> requiredType() {
        return requiredType;
    }

    public boolean canDisable() {
        return canDisable;
    }

    public boolean requiresConstant() {
        return requiresConstant;
    }

    public boolean canAccept(PieceBehavior behavior) {
        return (requiredType == Any.class || requiredType.isAssignableFrom(behavior.evaluationType()))
            && (!requiresConstant || behavior.kind() == PieceBehavior.Kind.CONSTANT);
    }

    /** Full parameter names win; absent parameters use OFF as in the source. */
    public Side side(PieceDocument piece) {
        NBTTagCompound params = piece.data()
            .getCompoundTag("params");
        String key = name;
        if (!params.hasKey(key) && key.startsWith("psi.spellparam.")) {
            key = "_" + key.substring("psi.spellparam.".length());
        }
        return Side.values()[params.getInteger(key)];
    }
}
