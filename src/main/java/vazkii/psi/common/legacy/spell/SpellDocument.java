package vazkii.psi.common.legacy.spell;

import java.util.Objects;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;

/**
 * A 9 by 9 spell document, independent of component registration and gameplay.
 */
public final class SpellDocument {

    public static final int GRID_SIZE = 9;

    private final String name;
    private final UUID uuid;
    private final PieceDocument[][] grid = new PieceDocument[GRID_SIZE][GRID_SIZE];
    private final NBTTagCompound root;

    public SpellDocument(String name, UUID uuid) {
        this(name, uuid, new NBTTagCompound());
    }

    SpellDocument(String name, UUID uuid, NBTTagCompound root) {
        this.name = Objects.requireNonNull(name, "name");
        this.uuid = Objects.requireNonNull(uuid, "uuid");
        this.root = (NBTTagCompound) Objects.requireNonNull(root, "root")
            .copy();
    }

    public String name() {
        return name;
    }

    public UUID uuid() {
        return uuid;
    }

    public void put(int x, int y, PieceDocument piece) {
        checkPosition(x, y);
        grid[x][y] = piece == null ? null : piece.copy();
    }

    public PieceDocument get(int x, int y) {
        checkPosition(x, y);
        return grid[x][y];
    }

    public SpellDocument copy() {
        return withUuid(uuid);
    }

    public SpellDocument withName(String name) {
        SpellDocument result = new SpellDocument(name, uuid, root);
        for (int x = 0; x < GRID_SIZE; x++) {
            for (int y = 0; y < GRID_SIZE; y++) {
                result.put(x, y, grid[x][y]);
            }
        }
        return result;
    }

    public SpellDocument withUuid(UUID uuid) {
        SpellDocument result = new SpellDocument(name, uuid, root);
        for (int x = 0; x < GRID_SIZE; x++) {
            for (int y = 0; y < GRID_SIZE; y++) {
                result.put(x, y, grid[x][y]);
            }
        }
        return result;
    }

    NBTTagCompound root() {
        return (NBTTagCompound) root.copy();
    }

    private static void checkPosition(int x, int y) {
        if (x < 0 || y < 0 || x >= GRID_SIZE || y >= GRID_SIZE) {
            throw new IllegalArgumentException("spell position x/y out of range: " + x + "," + y);
        }
    }
}
