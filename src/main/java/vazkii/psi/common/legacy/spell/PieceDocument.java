package vazkii.psi.common.legacy.spell;

import java.util.Objects;

import net.minecraft.nbt.NBTTagCompound;

/**
 * An uninterpreted spell component. IDs and extension tags are kept verbatim.
 * The backing NBT never escapes this document.
 */
public final class PieceDocument {

    private final NBTTagCompound data;
    private final NBTTagCompound entry;

    public PieceDocument(NBTTagCompound data) {
        this(data, new NBTTagCompound());
    }

    PieceDocument(NBTTagCompound data, NBTTagCompound entry) {
        this.data = (NBTTagCompound) Objects.requireNonNull(data, "data")
            .copy();
        this.entry = (NBTTagCompound) Objects.requireNonNull(entry, "entry")
            .copy();
    }

    public NBTTagCompound data() {
        return (NBTTagCompound) data.copy();
    }

    public PieceDocument withData(NBTTagCompound data) {
        return new PieceDocument(data, entry);
    }

    NBTTagCompound entry() {
        return (NBTTagCompound) entry.copy();
    }

    PieceDocument copy() {
        return new PieceDocument(data, entry);
    }
}
