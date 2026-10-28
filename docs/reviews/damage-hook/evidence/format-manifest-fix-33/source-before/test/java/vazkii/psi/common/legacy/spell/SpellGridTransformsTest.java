package vazkii.psi.common.legacy.spell;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

class SpellGridTransformsTest {

    private static final UUID ID = UUID.fromString("ae228351-a279-474d-aa8a-17a7c41a82bf");

    @Test
    void transformsClassExists() {
        try {
            Class.forName("vazkii.psi.common.legacy.spell.SpellGridTransforms");
        } catch (ClassNotFoundException failure) {
            fail("SpellGridTransforms is not implemented", failure);
        }
    }

    @Test
    void rotateFalseMovesUnknownPieceAndAllDirectionsThenInverseRestores() {
        SpellDocument spell = spell(2, 7, 1);
        rotate(spell, false);
        assertNull(spell.get(2, 7));
        directions(spell.get(7, 6), 3, 0, 2, 1, 4);
        assertEquals("future", extension(spell));
        rotate(spell, true);
        assertNull(spell.get(7, 6));
        directions(spell.get(2, 7), 1, 0, 3, 4, 2);
    }

    @Test
    void invalidRotateDirectionLeavesAllCellsUnchanged() {
        SpellDocument spell = spell(2, 7, 1);
        spell.put(8, 0, new PieceDocument(data(5)));
        NBTTagCompound before = spell.get(2, 7)
            .data();
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> rotate(spell, false));
        assertTrue(
            error.getMessage()
                .contains("params._target"),
            error.getMessage());
        assertEquals(
            before,
            spell.get(2, 7)
                .data());
        assertNotNull(spell.get(8, 0));
        assertNull(spell.get(7, 6));
    }

    @Test
    void mirrorChangesTopBottomAndRestoresOriginalOnSecondApplication() {
        SpellDocument spell = spell(2, 7, 1);
        NBTTagCompound before = SpellDocumentCodec.write(spell);
        mirror(spell);
        assertNull(spell.get(2, 7));
        directions(spell.get(2, 1), 2, 0, 3, 4, 1);
        mirror(spell);
        assertEquals(before, SpellDocumentCodec.write(spell));
    }

    @Test
    void invalidMirrorTypeLeavesAllCellsUnchanged() {
        SpellDocument spell = spell(2, 7, 1);
        NBTTagCompound invalid = data(1);
        invalid.getCompoundTag("params")
            .setString("foreign", "top");
        spell.put(8, 0, new PieceDocument(invalid));
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> mirror(spell));
        assertTrue(
            error.getMessage()
                .contains("params.foreign"),
            error.getMessage());
        assertNotNull(spell.get(2, 7));
        assertNotNull(spell.get(8, 0));
        assertNull(spell.get(2, 1));
    }

    @Test
    void shiftChecksBoundsAndDryRunBeforeApplyingWithoutChangingDirections() {
        SpellDocument spell = spell(8, 2, 1);
        NBTTagCompound before = SpellDocumentCodec.write(spell);
        assertFalse(shift(spell, 1, 0, true));
        assertEquals(before, SpellDocumentCodec.write(spell));
        assertTrue(shift(spell, -1, 2, false));
        assertEquals(before, SpellDocumentCodec.write(spell));
        assertTrue(shift(spell, -1, 2, true));
        assertNull(spell.get(8, 2));
        directions(spell.get(7, 4), 1, 0, 3, 4, 2);
        assertEquals("future", extension(spell));
    }

    @Test
    void shiftRejectsIntOverflowAndPartialMovement() {
        SpellDocument spell = spell(2, 7, 1);
        spell.put(8, 0, new PieceDocument(data(4)));
        NBTTagCompound before = SpellDocumentCodec.write(spell);
        assertFalse(shift(spell, 1, 0, true));
        assertFalse(shift(spell, Integer.MAX_VALUE, 0, true));
        assertFalse(shift(spell, Integer.MIN_VALUE, 0, true));
        assertFalse(shift(spell, 0, Integer.MAX_VALUE, true));
        assertFalse(shift(spell, 0, Integer.MIN_VALUE, true));
        assertEquals(before, SpellDocumentCodec.write(spell));
    }

    @Test
    void invalidShiftParameterLeavesAllCellsUnchanged() {
        SpellDocument spell = spell(2, 2, 1);
        NBTTagCompound invalid = data(1);
        invalid.getCompoundTag("params")
            .setInteger("foreign", -1);
        spell.put(6, 6, new PieceDocument(invalid));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> shift(spell, 1, 0, true));
        assertTrue(
            error.getMessage()
                .contains("params.foreign"),
            error.getMessage());
        assertNotNull(spell.get(2, 2));
        assertNotNull(spell.get(6, 6));
        assertNull(spell.get(3, 2));
    }

    @Test
    void shiftReportsLaterInvalidParameterDespiteEarlierOutOfBoundsPiece() {
        SpellDocument spell = spell(0, 0, 1);
        NBTTagCompound invalid = data(1);
        invalid.getCompoundTag("params")
            .setString("foreign", "left");
        spell.put(8, 0, new PieceDocument(invalid));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> shift(spell, -1, 0, true));
        assertTrue(
            error.getMessage()
                .contains("params.foreign"),
            error.getMessage());
        assertNotNull(spell.get(0, 0));
        assertNotNull(spell.get(8, 0));
        assertNull(spell.get(7, 0));
    }

    @Test
    void emptyShiftIsFalseAndOccupiedZeroShiftIsTrue() {
        SpellDocument empty = new SpellDocument("empty", ID);
        assertFalse(shift(empty, 0, 0, true));
        assertFalse(shift(empty, 1, 0, false));
        SpellDocument occupied = spell(2, 7, 1);
        NBTTagCompound before = SpellDocumentCodec.write(occupied);
        assertTrue(shift(occupied, 0, 0, true));
        assertEquals(before, SpellDocumentCodec.write(occupied));
    }

    private static SpellDocument spell(int x, int y, int target) {
        SpellDocument spell = new SpellDocument("unknown piece", ID);
        NBTTagCompound entry = new NBTTagCompound();
        entry.setString("entryExtension", "future");
        spell.put(x, y, new PieceDocument(data(target), entry));
        return spell;
    }

    private static NBTTagCompound data(int target) {
        NBTTagCompound data = new NBTTagCompound();
        data.setString("key", "foreign:future_piece");
        NBTTagCompound params = new NBTTagCompound();
        params.setInteger("_target", target);
        params.setInteger("off", 0);
        params.setInteger("left", 3);
        params.setInteger("right", 4);
        params.setInteger("bottom", 2);
        data.setTag("params", params);
        return data;
    }

    private static void directions(PieceDocument piece, int target, int off, int left, int right, int bottom) {
        assertNotNull(piece);
        assertEquals(
            "foreign:future_piece",
            piece.data()
                .getString("key"));
        NBTTagCompound params = piece.data()
            .getCompoundTag("params");
        assertEquals(target, params.getInteger("_target"));
        assertEquals(off, params.getInteger("off"));
        assertEquals(left, params.getInteger("left"));
        assertEquals(right, params.getInteger("right"));
        assertEquals(bottom, params.getInteger("bottom"));
    }

    private static String extension(SpellDocument spell) {
        return SpellDocumentCodec.write(spell)
            .getTagList("spellList", 10)
            .getCompoundTagAt(0)
            .getString("entryExtension");
    }

    private static void rotate(SpellDocument spell, boolean ccw) {
        invoke("rotate", new Class<?>[] { SpellDocument.class, boolean.class }, spell, ccw);
    }

    private static void mirror(SpellDocument spell) {
        invoke("mirrorVertical", new Class<?>[] { SpellDocument.class }, spell);
    }

    private static boolean shift(SpellDocument spell, int dx, int dy, boolean apply) {
        return (Boolean) invoke(
            "shift",
            new Class<?>[] { SpellDocument.class, int.class, int.class, boolean.class },
            spell,
            dx,
            dy,
            apply);
    }

    private static Object invoke(String name, Class<?>[] signature, Object... args) {
        try {
            Method method = SpellGridTransforms.class.getMethod(name, signature);
            return method.invoke(null, args);
        } catch (NoSuchMethodException error) {
            return fail("SpellGridTransforms." + name + " is not implemented", error);
        } catch (InvocationTargetException error) {
            Throwable cause = error.getCause();
            if (cause instanceof RuntimeException) {
                throw (RuntimeException) cause;
            }
            throw new AssertionError(cause);
        } catch (IllegalAccessException error) {
            throw new AssertionError(error);
        }
    }
}
