package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;
import static vazkii.psi.common.spell.SpellFixtures.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class SpellConnectorTest {

    @Test
    void ordinaryConnectorMatchesDirectAndDoubleRedirectedOutput() {
        for (int count = 0; count <= 2; count++) {
            SpellDocument spell = spell("connectors");
            spell.put(2, 4, piece("trick_debug", "_target", 4));
            for (int i = 0; i < count; i++) spell.put(3 + i, 4, piece("connector", "_target", 4));
            spell.put(3 + count, 4, number("7"));
            CompiledSpell compiled = compileBasic(spell);
            assertEquals(Collections.singletonList("7.0"), output(compiled));
            assertEquals(
                0,
                compiled.metadata()
                    .complexity());
            assertEquals(2, compiled.actions.size(), "only Number and Debug execute");
        }
    }

    @Test
    void redirectedNumbersFeedRealSumBeforeDebug() {
        SpellDocument spell = spell("redirected sum");
        spell.put(4, 5, piece("trick_debug", "_target", 1));
        spell.put(4, 4, piece("operator_sum", "_number1", 1, "_number2", 4));
        spell.put(4, 3, piece("connector", "_target", 4));
        spell.put(5, 3, number("1.5"));
        spell.put(5, 4, piece("connector", "_target", 4));
        spell.put(6, 4, piece("connector", "_target", 1));
        spell.put(6, 3, number("2.5"));
        CompiledSpell compiled = compileBasic(spell);
        assertEquals(Collections.singletonList("4.0"), output(compiled));
        assertEquals(
            1,
            compiled.metadata()
                .complexity());
        assertEquals(4, compiled.actions.size());
    }

    @Test
    void ordinaryConnectorRedirectsInAllFourDirections() {
        // Debug approaches from below; each target is hand-placed in its declared direction.
        int[][] cases = { { 1, 4, 3 }, { 2, 4, 5 }, { 3, 3, 4 }, { 4, 5, 4 } };
        for (int[] test : cases) {
            SpellDocument spell = spell("directions");
            // For BOTTOM the consumer approaches from above, so it does not occupy the target.
            spell.put(4, test[0] == 2 ? 3 : 5, piece("trick_debug", "_target", test[0] == 2 ? 2 : 1));
            spell.put(4, 4, piece("connector", "_target", test[0]));
            spell.put(test[1], test[2], number("19"));
            assertEquals(Collections.singletonList("19.0"), output(compileBasic(spell)));
        }
    }

    @Test
    void ordinaryConnectorOffFailsAtConnectorBeforeRemapping() {
        SpellDocument spell = debugRight();
        spell.put(5, 4, piece("connector", "_target", 0));
        failure(spell, "unsetparam", 5, 4);
    }

    @Test
    void enabledRedirectToEmptyOrOutsideFailsAtConsumer() {
        SpellDocument spell = debugRight();
        spell.put(5, 4, piece("connector", "_target", 4));
        failure(spell, "nullparam", 4, 4);
        spell = spell("edge");
        spell.put(7, 4, piece("trick_debug", "_target", 4));
        spell.put(8, 4, piece("connector", "_target", 4));
        failure(spell, "nullparam", 7, 4);
    }

    @Test
    void fullOrdinaryParameterNameWinsOverHistoricAlias() {
        SpellDocument spell = debugRight();
        spell.put(5, 4, piece("_connector", "_target", 0, "psi.spellparam.target", 4));
        spell.put(6, 4, number("31"));
        assertEquals(Collections.singletonList("31.0"), output(compileBasic(spell)));
    }

    @Test
    void ordinaryRedirectionCycleFailsWhenSamePieceAndIncomingSideRepeat() {
        SpellDocument spell = debugRight();
        spell.put(5, 4, piece("connector", "_target", 4));
        spell.put(6, 4, piece("connector", "_target", 3));
        failure(spell, "loop", -1, -1);
    }

    @Test
    void crossConnectorRoutesBothChannelsInAllFourOrientationsAndCountsOnceAcrossEntries() {
        // in1/out1/in2/out2; channel constants are 11 and 23, not computed by the remapper.
        int[][] cases = { { 1, 4, 2, 3 }, { 4, 2, 3, 1 }, { 2, 3, 1, 4 }, { 3, 1, 4, 2 } };
        List<List<String>> expected = Arrays.asList(
            Arrays.asList("23.0", "11.0"),
            Arrays.asList("23.0", "11.0"),
            Arrays.asList("11.0", "23.0"),
            Arrays.asList("11.0", "23.0"));
        for (int i = 0; i < cases.length; i++) {
            int[] test = cases[i];
            SpellDocument spell = spell("cross channels");
            spell.put(4, 4, cross(test));
            neighbor(spell, test[0], number("11"));
            neighbor(spell, test[2], number("23"));
            // Opposite directions are literal fixture data: OFF, BOTTOM, TOP, RIGHT, LEFT.
            int[] opposite = { 0, 2, 1, 4, 3 };
            neighbor(spell, test[1], piece("trick_debug", "_target", opposite[test[1]]));
            neighbor(spell, test[3], piece("trick_debug", "_target", opposite[test[3]]));
            CompiledSpell compiled = compileBasic(spell);
            assertEquals(expected.get(i), output(compiled));
            assertEquals(
                1,
                compiled.metadata()
                    .complexity());
            assertEquals(4, compiled.actions.size());
        }
    }

    @Test
    void crossConnectorLegalSecondChannelOnSameWalkIsNotALoopAndCountsOnce() {
        SpellDocument spell = spell("cross revisit");
        spell.put(4, 5, piece("trick_debug", "_target", 1));
        spell.put(4, 4, cross(4, 2, 3, 1));
        spell.put(5, 4, piece("connector", "_target", 1));
        spell.put(5, 3, piece("connector", "_target", 3));
        spell.put(4, 3, piece("connector", "_target", 2));
        spell.put(3, 4, number("17"));
        CompiledSpell compiled = compileBasic(spell);
        List<String> messages = new ArrayList<>();
        SpellExecutionContext context = compiled.execute(messages::add);
        assertEquals(Collections.singletonList("17.0"), messages);
        assertEquals(
            1,
            compiled.metadata()
                .complexity());
        assertEquals(2, compiled.actions.size());
        assertNull(context.result(4, 4));
        assertEquals(17D, context.result(3, 4));
    }

    @Test
    void crossConnectorRepeatedSecondChannelFailsAsRedirectionLoop() {
        SpellDocument spell = spell("cross loop");
        spell.put(4, 5, piece("trick_debug", "_target", 1));
        spell.put(4, 4, cross(4, 2, 3, 1));
        spell.put(5, 4, piece("connector", "_target", 1));
        spell.put(5, 3, piece("connector", "_target", 3));
        spell.put(4, 3, piece("connector", "_target", 2));
        spell.put(3, 4, piece("connector", "_target", 1));
        spell.put(3, 3, piece("connector", "_target", 4));
        failure(spell, "loop", -1, -1);
    }

    @Test
    void crossConnectorCountsOnceAcrossTwoParametersOfOneConsumer() {
        SpellDocument spell = spell("cross parameters");
        spell.put(4, 5, piece("trick_debug", "_target", 1, "_number", 4));
        spell.put(4, 4, cross(1, 2, 3, 4));
        spell.put(4, 3, number("11"));
        spell.put(3, 4, number("23"));
        spell.put(5, 5, piece("connector", "_target", 1));
        spell.put(5, 4, piece("connector", "_target", 3));
        CompiledSpell compiled = compileBasic(spell);
        assertEquals(Collections.singletonList("[23] 11.0"), output(compiled));
        assertEquals(
            1,
            compiled.metadata()
                .complexity());
        assertEquals(3, compiled.actions.size());
    }

    @Test
    void crossConnectorWithoutMatchingOutputChannelFailsAtConsumer() {
        SpellDocument spell = spell("unused input side");
        spell.put(4, 5, piece("trick_debug", "_target", 1));
        spell.put(4, 4, cross(1, 4, 2, 3));
        failure(spell, "nullparam", 4, 5);
    }

    @Test
    void crossConnectorChecksAllRequiredParametersBeforeChannelSelection() {
        for (int disabled = 0; disabled < 4; disabled++) {
            int[] sides = { 1, 4, 2, 3 };
            sides[disabled] = 0;
            SpellDocument spell = spell("required cross parameters");
            spell.put(4, 5, piece("trick_debug", "_target", 1));
            spell.put(4, 4, cross(sides));
            failure(spell, "unsetparam", 4, 4);
        }
    }

    @Test
    void crossConnectorRejectsEveryPairOfDuplicateEnabledSides() {
        for (int first = 0; first < 4; first++) {
            for (int second = first + 1; second < 4; second++) {
                int[] sides = { 1, 4, 2, 3 };
                sides[second] = sides[first];
                SpellDocument spell = spell("duplicate cross parameters");
                spell.put(4, 5, piece("trick_debug", "_target", 1));
                spell.put(4, 4, cross(sides));
                failure(spell, "samesideparams", 4, 4);
            }
        }
    }

    @Test
    void crossFullParameterNamesWinOverAllHistoricAliases() {
        SpellDocument spell = spell("canonical cross parameters");
        spell.put(4, 5, piece("trick_debug", "_target", 1));
        spell.put(
            4,
            4,
            piece(
                "_cross_connector",
                "_from1",
                0,
                "_to1",
                0,
                "_from2",
                0,
                "_to2",
                0,
                "psi.spellparam.from1",
                1,
                "psi.spellparam.to1",
                2,
                "psi.spellparam.from2",
                3,
                "psi.spellparam.to2",
                4));
        spell.put(4, 3, number("29"));
        assertEquals(Collections.singletonList("29.0"), output(compileBasic(spell)));
    }

    @Test
    void redirectedNumberInputStillChecksFinalEvaluationType() {
        SpellDocument spell = debugRight();
        spell.put(4, 4, piece("trick_debug", "_target", 4, "_number", 1));
        spell.put(5, 4, number("7"));
        spell.put(4, 3, piece("connector", "_target", 4));
        spell.put(5, 3, piece("trick_debug", "_target", 2));
        failure(spell, "invalidparam", 4, 4);
    }

    private static SpellDocument debugRight() {
        SpellDocument spell = spell("debug right");
        spell.put(4, 4, piece("trick_debug", "_target", 4));
        return spell;
    }

    private static PieceDocument cross(int... sides) {
        return piece("cross_connector", "_from1", sides[0], "_to1", sides[1], "_from2", sides[2], "_to2", sides[3]);
    }

    private static void neighbor(SpellDocument spell, int direction, PieceDocument piece) {
        SpellParameter.Side side = SpellParameter.Side.values()[direction];
        spell.put(4 + side.offx, 4 + side.offy, piece);
    }

    private static PieceDocument number(String value) {
        NBTTagCompound data = piece("constant_number").data();
        data.setString("constantValue", value);
        return new PieceDocument(data);
    }

    private static CompiledSpell compileBasic(SpellDocument spell) {
        return new SpellCompiler(BasicSpellPieces.registry())
            .compile(SpellDocumentCodec.read(SpellDocumentCodec.write(spell)));
    }

    private static List<String> output(CompiledSpell compiled) {
        List<String> messages = new ArrayList<>();
        compiled.execute(messages::add);
        return messages;
    }

    private static void failure(SpellDocument spell, String suffix, int x, int y) {
        SpellCompilationException error = assertThrows(SpellCompilationException.class, () -> compileBasic(spell));
        assertEquals("psi.spellerror." + suffix, error.getMessage());
        assertEquals(x, error.x());
        assertEquals(y, error.y());
    }
}
