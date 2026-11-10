package vazkii.psi.common.network.message;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;

/** A validated editor document addressed to one live server tile instance. */
public final class MessageSpellModified implements IMessage {

    private int dimension;
    private int x;
    private int y;
    private int z;
    private UUID editId;
    private SpellDocument payload;

    public MessageSpellModified() {}

    public MessageSpellModified(int dimension, int x, int y, int z, UUID editId, SpellDocument spell) {
        if (editId == null) throw new IllegalArgumentException("Missing Programmer edit identity");
        this.dimension = dimension;
        this.x = x;
        this.y = y;
        this.z = z;
        this.editId = editId;
        payload = validatedCopy(spell);
    }

    public MessageSpellModified snapshot() {
        requirePayload();
        return new MessageSpellModified(dimension, x, y, z, editId, payload);
    }

    public int dimension() {
        requirePayload();
        return dimension;
    }

    public int x() {
        requirePayload();
        return x;
    }

    public int y() {
        requirePayload();
        return y;
    }

    public int z() {
        requirePayload();
        return z;
    }

    public UUID editId() {
        requirePayload();
        return editId;
    }

    public SpellDocument spell() {
        requirePayload();
        return payload.copy();
    }

    public void fromBytes(ByteBuf buffer) {
        payload = null;
        editId = null;
        int nextDimension = buffer.readInt();
        int nextX = buffer.readInt();
        int nextY = buffer.readInt();
        int nextZ = buffer.readInt();
        UUID nextId = new UUID(buffer.readLong(), buffer.readLong());
        NBTTagCompound tag = ByteBufUtils.readTag(buffer);
        SpellDocument next = SpellDocumentCodec.read(tag);
        if (next == null) throw new IllegalArgumentException("Missing Programmer spell document");
        dimension = nextDimension;
        x = nextX;
        y = nextY;
        z = nextZ;
        editId = nextId;
        payload = next;
    }

    public void toBytes(ByteBuf buffer) {
        requirePayload();
        buffer.writeInt(dimension);
        buffer.writeInt(x);
        buffer.writeInt(y);
        buffer.writeInt(z);
        buffer.writeLong(editId.getMostSignificantBits());
        buffer.writeLong(editId.getLeastSignificantBits());
        ByteBufUtils.writeTag(buffer, SpellDocumentCodec.write(payload));
    }

    private static SpellDocument validatedCopy(SpellDocument document) {
        if (document == null) throw new IllegalArgumentException("Missing Programmer spell document");
        return SpellDocumentCodec.read(SpellDocumentCodec.write(document));
    }

    private void requirePayload() {
        if (payload == null || editId == null) throw new IllegalStateException("Programmer edit has not been decoded");
    }
}
