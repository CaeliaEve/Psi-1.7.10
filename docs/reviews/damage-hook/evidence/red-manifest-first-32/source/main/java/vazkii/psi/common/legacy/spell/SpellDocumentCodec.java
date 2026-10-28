package vazkii.psi.common.legacy.spell;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/**
 * Reads historical Psi NBT without looking up pieces in a registry.
 * The current writer uses x/y/data and marks the format as version 1.
 */
public final class SpellDocumentCodec {

    private static final int TAG_BYTE = 1;
    private static final int TAG_INT = 3;
    private static final int TAG_LONG = 4;
    private static final int TAG_STRING = 8;
    private static final int TAG_LIST = 9;
    private static final int TAG_COMPOUND = 10;
    private static final int FORMAT = 1;

    private SpellDocumentCodec() {}

    public static SpellDocument read(NBTTagCompound input) {
        if (input == null || !input.hasKey("validSpell")) {
            return null;
        }
        requireType(input, "validSpell", TAG_BYTE);
        if (!input.getBoolean("validSpell")) {
            return null;
        }
        if (input.hasKey("psiLegacyFormat")) {
            requireType(input, "psiLegacyFormat", TAG_INT);
            if (input.getInteger("psiLegacyFormat") != FORMAT) {
                throw invalid("psiLegacyFormat", "unsupported version");
            }
        }
        if (input.hasKey("spellName")) {
            requireType(input, "spellName", TAG_STRING);
        }
        UUID uuid = readUuid(input);
        validateMods(input);
        NBTTagList list = readCompoundList(input, "spellList");
        if (list.tagCount() > SpellDocument.GRID_SIZE * SpellDocument.GRID_SIZE) {
            throw invalid("spellList", "more than 81 entries");
        }

        SpellDocument spell = new SpellDocument(input.getString("spellName"), uuid, input);
        for (int index = 0; index < list.tagCount(); index++) {
            NBTTagCompound entry = list.getCompoundTagAt(index);
            String prefix = "spellList[" + index + "]";
            boolean legacyPosition = entry.hasKey("spellPosX");
            String xField = legacyPosition ? "spellPosX" : "x";
            String yField = legacyPosition ? "spellPosY" : "y";
            int x = coordinate(entry, xField, prefix);
            int y = coordinate(entry, yField, prefix);
            if (spell.get(x, y) != null) {
                throw invalid(prefix, "duplicate x/y position");
            }
            String dataField = entry.hasKey("spellData") ? "spellData" : "data";
            requireType(entry, dataField, TAG_COMPOUND, prefix);
            NBTTagCompound data = entry.getCompoundTag(dataField);
            validatePiece(data, prefix + "." + dataField);
            spell.put(x, y, new PieceDocument(data, entry));
        }
        return spell;
    }

    public static NBTTagCompound write(SpellDocument spell) {
        if (spell == null) {
            throw new IllegalArgumentException("spell document is null");
        }
        NBTTagCompound root = spell.root();
        root.setBoolean("validSpell", true);
        root.setString("spellName", spell.name());
        root.setLong(
            "uuidMost",
            spell.uuid()
                .getMostSignificantBits());
        root.setLong(
            "uuidLeast",
            spell.uuid()
                .getLeastSignificantBits());
        root.setInteger("psiLegacyFormat", FORMAT);
        if (!root.hasKey("modsRequired")) {
            root.setTag("modsRequired", new NBTTagList());
        }
        NBTTagList list = new NBTTagList();
        for (int x = 0; x < SpellDocument.GRID_SIZE; x++) {
            for (int y = 0; y < SpellDocument.GRID_SIZE; y++) {
                PieceDocument piece = spell.get(x, y);
                if (piece == null) {
                    continue;
                }
                NBTTagCompound entry = piece.entry();
                entry.removeTag("spellPosX");
                entry.removeTag("spellPosY");
                entry.removeTag("spellData");
                NBTTagCompound data = piece.data();
                validatePiece(data, "spellList[" + list.tagCount() + "].data");
                entry.setInteger("x", x);
                entry.setInteger("y", y);
                entry.setTag("data", data);
                list.appendTag(entry);
            }
        }
        root.setTag("spellList", list);
        return root;
    }

    private static UUID readUuid(NBTTagCompound input) {
        boolean hasMost = input.hasKey("uuidMost");
        boolean hasLeast = input.hasKey("uuidLeast");
        if (hasMost != hasLeast) {
            throw invalid(hasMost ? "uuidLeast" : "uuidMost", "missing UUID half");
        }
        if (!hasMost) {
            return UUID.randomUUID();
        }
        requireType(input, "uuidMost", TAG_LONG);
        requireType(input, "uuidLeast", TAG_LONG);
        return new UUID(input.getLong("uuidMost"), input.getLong("uuidLeast"));
    }

    private static void validateMods(NBTTagCompound input) {
        NBTTagList mods = readCompoundList(input, "modsRequired");
        for (int i = 0; i < mods.tagCount(); i++) {
            NBTTagCompound mod = mods.getCompoundTagAt(i);
            requireType(mod, "modName", TAG_STRING, "modsRequired[" + i + "]");
            if (mod.hasKey("modVersion")) {
                requireType(mod, "modVersion", TAG_STRING, "modsRequired[" + i + "]");
            }
        }
    }

    private static void validatePiece(NBTTagCompound data, String prefix) {
        if (data.hasKey("key")) {
            requireType(data, "key", TAG_STRING, prefix);
        }
        if (data.hasKey("spellKey")) {
            requireType(data, "spellKey", TAG_STRING, prefix);
        }
        if (!data.hasKey("key") && !data.hasKey("spellKey")) {
            throw invalid(prefix + ".key", "missing component ID");
        }
        if (data.hasKey("comment")) {
            requireType(data, "comment", TAG_STRING, prefix);
        }
        if (data.hasKey("params")) {
            requireType(data, "params", TAG_COMPOUND, prefix);
            NBTTagCompound params = data.getCompoundTag("params");
            for (String key : params.func_150296_c()) {
                requireType(params, key, TAG_INT, prefix + ".params");
                int direction = params.getInteger(key);
                if (direction < 0 || direction > 4) {
                    throw invalid(prefix + ".params." + key, "direction outside 0..4");
                }
            }
        }
    }

    private static int coordinate(NBTTagCompound entry, String field, String prefix) {
        requireType(entry, field, TAG_INT, prefix);
        int coordinate = entry.getInteger(field);
        if (coordinate < 0 || coordinate >= SpellDocument.GRID_SIZE) {
            throw invalid(prefix + "." + field, "outside 0..8");
        }
        return coordinate;
    }

    private static NBTTagList readCompoundList(NBTTagCompound root, String field) {
        if (!root.hasKey(field)) {
            return new NBTTagList();
        }
        requireType(root, field, TAG_LIST);
        NBTTagList list = (NBTTagList) root.getTag(field);
        if (list.func_150303_d() != 0 && list.func_150303_d() != TAG_COMPOUND) {
            throw invalid(field, "expected compound entries");
        }
        return list;
    }

    private static void requireType(NBTTagCompound compound, String field, int type) {
        requireType(compound, field, type, "");
    }

    private static void requireType(NBTTagCompound compound, String field, int type, String prefix) {
        String path = prefix.isEmpty() ? field : prefix + "." + field;
        if (!compound.hasKey(field) || compound.func_150299_b(field) != type) {
            throw invalid(path, "expected NBT type " + type);
        }
    }

    private static IllegalArgumentException invalid(String field, String detail) {
        return new IllegalArgumentException(field + ": " + detail);
    }
}
