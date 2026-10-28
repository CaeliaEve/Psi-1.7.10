package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Collections;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import vazkii.psi.common.legacy.spell.PieceDocument;

class PieceRegistryTest {

    @Test
    void aliasesResolveToTheRegisteredBehavior() {
        PieceRegistry registry = new PieceRegistry();
        PieceBehavior constant = behavior(PieceBehavior.Kind.CONSTANT, Double.class);
        registry.register("psi:constant_number", constant);
        assertSame(constant, registry.resolve("_constant_number"));
        assertNull(registry.resolve("foreign:missing"));
    }

    @Test
    void duplicateRegistrationCannotReplaceBehavior() {
        PieceRegistry registry = new PieceRegistry();
        PieceBehavior constant = behavior(PieceBehavior.Kind.CONSTANT, Double.class);
        registry.register("psi:constant_number", constant);
        assertThrows(
            IllegalArgumentException.class,
            () -> registry.register("psi:constant_number", behavior(PieceBehavior.Kind.OPERATOR, Double.class)));
        assertSame(constant, registry.resolve("psi:constant_number"));
    }

    @Test
    void numberAcceptsDoubleAndRejectsString() {
        SpellParameter parameter = new SpellParameter("psi.spellparam.number1", Number.class, false, false);
        assertTrue(parameter.canAccept(behavior(PieceBehavior.Kind.OPERATOR, Double.class)));
        assertFalse(parameter.canAccept(behavior(PieceBehavior.Kind.CONSTANT, String.class)));
    }

    @Test
    void constantRequirementRejectsOperatorWithMatchingType() {
        SpellParameter parameter = new SpellParameter("psi.spellparam.number1", Double.class, false, true);
        assertFalse(parameter.canAccept(behavior(PieceBehavior.Kind.OPERATOR, Double.class)));
        assertTrue(parameter.canAccept(behavior(PieceBehavior.Kind.CONSTANT, Double.class)));
    }

    @Test
    void anyAcceptsActualSourceTypes() {
        SpellParameter parameter = new SpellParameter("psi.spellparam.target", SpellParameter.Any.class, true, false);
        assertTrue(parameter.canAccept(behavior(PieceBehavior.Kind.SELECTOR, String.class)));
        assertTrue(parameter.canAccept(behavior(PieceBehavior.Kind.CONSTANT, Double.class)));
    }

    @Test
    void abbreviatedParameterFallsBackWithoutMutatingDocument() {
        NBTTagCompound params = new NBTTagCompound();
        params.setInteger("_number1", 4);
        NBTTagCompound data = new NBTTagCompound();
        data.setTag("params", params);
        PieceDocument piece = new PieceDocument(data);
        SpellParameter parameter = new SpellParameter("psi.spellparam.number1", Number.class, false, false);
        assertEquals(SpellParameter.Side.RIGHT, parameter.side(piece));
        assertEquals(data, piece.data());
    }

    @Test
    void fullParameterNameWinsOverAbbreviation() {
        NBTTagCompound params = new NBTTagCompound();
        params.setInteger("_number1", 4);
        params.setInteger("psi.spellparam.number1", 1);
        NBTTagCompound data = new NBTTagCompound();
        data.setTag("params", params);
        assertEquals(
            SpellParameter.Side.TOP,
            new SpellParameter("psi.spellparam.number1", Number.class, false, false).side(new PieceDocument(data)));
    }

    @Test
    void documentIdUsesLegacyPriorityWithoutRewritingTags() throws Exception {
        NBTTagCompound data = new NBTTagCompound();
        data.setString("spellKey", "_constant_number");
        data.setString("key", "foreign:other");
        PieceDocument piece = new PieceDocument(data);
        assertEquals("psi:constant_number", PieceRegistry.id(piece));
        assertEquals(data, piece.data());
    }

    @Test
    void absentParameterDefaultsToOff() {
        assertEquals(
            SpellParameter.Side.OFF,
            new SpellParameter("psi.spellparam.target", SpellParameter.Any.class, true, false)
                .side(new PieceDocument(new NBTTagCompound())));
    }

    @Test
    void abbreviatedRegistrationAlsoRejectsCanonicalDuplicates() {
        PieceRegistry registry = new PieceRegistry();
        PieceBehavior constant = behavior(PieceBehavior.Kind.CONSTANT, Double.class);
        registry.register("_constant_number", constant);
        assertSame(constant, registry.resolve("psi:constant_number"));
        assertThrows(IllegalArgumentException.class, () -> registry.register("psi:constant_number", constant));
    }

    @Test
    void modernDocumentIdResolvesRegisteredThirdPartyBehavior() {
        PieceRegistry registry = new PieceRegistry();
        PieceBehavior behavior = behavior(PieceBehavior.Kind.SELECTOR, String.class);
        registry.register("foreign:selector", behavior);
        NBTTagCompound data = new NBTTagCompound();
        data.setString("key", "foreign:selector");
        PieceDocument piece = new PieceDocument(data);
        assertEquals("foreign:selector", PieceRegistry.id(piece));
        assertSame(behavior, registry.resolve(piece));
        assertEquals(data, piece.data());
    }

    @Test
    void emptyLegacyKeyStillTakesPriorityOverModernKey() {
        PieceRegistry registry = new PieceRegistry();
        registry.register("psi:constant_number", behavior(PieceBehavior.Kind.CONSTANT, Double.class));
        NBTTagCompound data = new NBTTagCompound();
        data.setString("spellKey", "");
        data.setString("key", "psi:constant_number");
        assertEquals("", PieceRegistry.id(new PieceDocument(data)));
        assertNull(registry.resolve(new PieceDocument(data)));
    }

    static PieceBehavior behavior(final PieceBehavior.Kind kind, final Class<?> type) {
        return new PieceBehavior() {

            public Kind kind() {
                return kind;
            }

            public Class<?> evaluationType() {
                return type;
            }

            public List<SpellParameter> parameters() {
                return Collections.emptyList();
            }

            public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {}

            public Object execute(PieceDocument piece, Execution execution) {
                return null;
            }
        };
    }
}
