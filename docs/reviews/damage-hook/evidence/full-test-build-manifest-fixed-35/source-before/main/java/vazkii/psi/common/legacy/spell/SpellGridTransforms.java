package vazkii.psi.common.legacy.spell;

import java.util.Objects;

import net.minecraft.nbt.NBTTagCompound;

/** Grid editing operations for legacy spell documents. */
public final class SpellGridTransforms {

    private static final int[] CLOCKWISE = { 0, 3, 4, 2, 1 };
    private static final int[] COUNTERCLOCKWISE = { 0, 4, 3, 1, 2 };
    private static final int[] VERTICAL = { 0, 2, 1, 3, 4 };
    private static final int[] IDENTITY = { 0, 1, 2, 3, 4 };

    private SpellGridTransforms() {}

    public static void rotate(SpellDocument spell, boolean ccw) {
        Objects.requireNonNull(spell, "spell");
        PieceDocument[][] next = new PieceDocument[SpellDocument.GRID_SIZE][SpellDocument.GRID_SIZE];
        int[] directions = ccw ? COUNTERCLOCKWISE : CLOCKWISE;
        for (int x = 0; x < SpellDocument.GRID_SIZE; x++) {
            for (int y = 0; y < SpellDocument.GRID_SIZE; y++) {
                PieceDocument piece = spell.get(x, y);
                if (piece != null) {
                    int nextX = ccw ? SpellDocument.GRID_SIZE - y - 1 : y;
                    int nextY = ccw ? x : SpellDocument.GRID_SIZE - x - 1;
                    next[nextX][nextY] = transformDirections(piece, directions);
                }
            }
        }
        replaceGrid(spell, next);
    }

    public static void mirrorVertical(SpellDocument spell) {
        Objects.requireNonNull(spell, "spell");
        PieceDocument[][] next = new PieceDocument[SpellDocument.GRID_SIZE][SpellDocument.GRID_SIZE];
        for (int x = 0; x < SpellDocument.GRID_SIZE; x++) {
            for (int y = 0; y < SpellDocument.GRID_SIZE; y++) {
                PieceDocument piece = spell.get(x, y);
                if (piece != null) {
                    next[x][SpellDocument.GRID_SIZE - y - 1] = transformDirections(piece, VERTICAL);
                }
            }
        }
        replaceGrid(spell, next);
    }

    public static boolean shift(SpellDocument spell, int dx, int dy, boolean apply) {
        Objects.requireNonNull(spell, "spell");
        PieceDocument[][] next = new PieceDocument[SpellDocument.GRID_SIZE][SpellDocument.GRID_SIZE];
        boolean occupied = false;
        boolean outOfBounds = false;
        for (int x = 0; x < SpellDocument.GRID_SIZE; x++) {
            for (int y = 0; y < SpellDocument.GRID_SIZE; y++) {
                PieceDocument piece = spell.get(x, y);
                if (piece != null) {
                    occupied = true;
                    transformDirections(piece, IDENTITY);
                    long nextX = (long) x + dx;
                    long nextY = (long) y + dy;
                    if (nextX < 0 || nextY < 0
                        || nextX >= SpellDocument.GRID_SIZE
                        || nextY >= SpellDocument.GRID_SIZE) {
                        outOfBounds = true;
                    } else {
                        next[(int) nextX][(int) nextY] = piece;
                    }
                }
            }
        }
        if (!occupied || outOfBounds) {
            return false;
        }
        if (apply) {
            replaceGrid(spell, next);
        }
        return true;
    }

    private static PieceDocument transformDirections(PieceDocument piece, int[] directions) {
        NBTTagCompound data = piece.data();
        if (data.hasKey("params")) {
            if (data.func_150299_b("params") != 10) {
                throw new IllegalArgumentException("params: expected NBT compound");
            }
            NBTTagCompound params = data.getCompoundTag("params");
            for (String key : params.func_150296_c()) {
                String path = "params." + key;
                if (params.func_150299_b(key) != 3) {
                    throw new IllegalArgumentException(path + ": expected NBT Int");
                }
                int direction = params.getInteger(key);
                if (direction < 0 || direction >= directions.length) {
                    throw new IllegalArgumentException(path + ": direction outside 0..4");
                }
                params.setInteger(key, directions[direction]);
            }
        }
        return new PieceDocument(data, piece.entry());
    }

    private static void replaceGrid(SpellDocument spell, PieceDocument[][] next) {
        for (int x = 0; x < SpellDocument.GRID_SIZE; x++) {
            for (int y = 0; y < SpellDocument.GRID_SIZE; y++) {
                spell.put(x, y, next[x][y]);
            }
        }
    }
}
