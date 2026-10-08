package vazkii.psi.common.spell;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import net.minecraft.nbt.NBTTagCompound;

import vazkii.psi.common.legacy.spell.PieceDocument;

/** Behavior lookup independent of the lossless NBT document model. */
public final class PieceRegistry {

    private final Map<String, PieceBehavior> behaviors = new HashMap<>();

    public void register(String id, PieceBehavior behavior) {
        String canonical = canonicalId(id);
        Objects.requireNonNull(behavior, "behavior");
        if (behaviors.containsKey(canonical)) {
            throw new IllegalArgumentException("Duplicate spell component: " + canonical);
        }
        behaviors.put(canonical, behavior);
    }

    /** Unknown IDs return null; no component behavior is synthesized. */
    public PieceBehavior resolve(String id) {
        return behaviors.get(canonicalId(id));
    }

    /** Returns the stable compilation identity without changing stored NBT. */
    public static String id(PieceDocument piece) {
        NBTTagCompound data = piece.data();
        return canonicalId(data.getString(data.hasKey("spellKey") ? "spellKey" : "key"));
    }

    public PieceBehavior resolve(PieceDocument piece) {
        return resolve(id(piece));
    }

    /** Only the source-backed leading-underscore Psi alias is recognized. */
    public static String canonicalId(String id) {
        Objects.requireNonNull(id, "id");
        return id.startsWith("_") ? "psi:" + id.substring(1) : id;
    }
}
