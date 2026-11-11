package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;
import static vazkii.psi.common.spell.SpellFixtures.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class PotionSpellPiecesTest {

    @Test
    void allPotionTricksCompileWithSourceContracts() {
        PieceRegistry registry = BasicSpellPieces.registry();
        Object[][] rows = { { "speed", true, 80, 340 }, { "haste", true, 80, 340 }, { "strength", true, 140, 640 },
            { "jump_boost", true, 80, 340 }, { "water_breathing", false, 35, 115 },
            { "fire_resistance", false, 35, 115 }, { "invisibility", false, 35, 115 },
            { "regeneration", true, 140, 640 }, { "resistance", true, 140, 640 }, { "night_vision", false, 35, 115 },
            { "wither", true, 260, 1240 }, { "slowness", true, 80, 340 }, { "weakness", true, 80, 340 } };
        for (Object[] row : rows) {
            String id = "trick_" + row[0];
            boolean power = (Boolean) row[1];
            PieceBehavior behavior = registry.resolve("psi:" + id);
            assertNotNull(behavior, id);
            assertEquals(PieceBehavior.Kind.TRICK, behavior.kind());
            assertEquals(Void.class, behavior.evaluationType());
            assertNull(behavior.evaluate(piece(id), null));
            List<SpellParameter> parameters = behavior.parameters();
            String[] names = power ? new String[] { "target", "power", "time" } : new String[] { "target", "time" };
            assertEquals(names.length, parameters.size());
            for (int i = 0; i < names.length; i++) {
                SpellParameter parameter = parameters.get(i);
                assertEquals("psi.spellparam." + names[i], parameter.name());
                assertEquals(i == 0 ? Entity.class : Number.class, parameter.requiredType());
                assertFalse(parameter.canDisable());
                assertEquals(i > 0, parameter.requiresConstant());
                assertEquals(SpellParameter.Side.OFF, parameter.side(piece(id)));
            }
            SpellDocument document = potion(id, power, "2", "3");
            SpellMetadata metadata = new SpellCompiler(registry)
                .compile(SpellDocumentCodec.read(SpellDocumentCodec.write(document)))
                .metadata();
            assertEquals(2, metadata.complexity());
            assertEquals(1, metadata.projection());
            assertEquals(row[2], metadata.potency());
            assertEquals(row[3], metadata.cost());
            assertEquals(power ? 3 : 2, metadata.bandwidth());
        }
        for (String invalid : new String[] { "0", "-1", "1.5", "NaN", "1e309" }) {
            SpellCompilationException error = assertThrows(
                SpellCompilationException.class,
                () -> new SpellCompiler(registry).compile(potion("trick_speed", true, invalid, "1")));
            assertEquals("psi.spellerror.nonpositiveinteger", error.getMessage());
            assertEquals(4, error.x());
            assertEquals(4, error.y());
            assertEquals(
                "psi.spellerror.nonpositiveinteger",
                assertThrows(
                    SpellCompilationException.class,
                    () -> new SpellCompiler(registry).compile(potion("trick_fire_resistance", false, "1", invalid)))
                        .getMessage());
        }
        SpellDocument dynamic = potion("trick_speed", true, "1", "1");
        dynamic.put(4, 3, piece("selector_time"));
        assertEquals(
            "psi.spellerror.nonpositiveinteger",
            assertThrows(SpellCompilationException.class, () -> new SpellCompiler(registry).compile(dynamic))
                .getMessage());
    }

    @Test
    void metadataRetainsReadOrderAndSourceIntegerArithmetic() {
        PieceRegistry registry = BasicSpellPieces.registry();
        Double[] inputs = { 1D, 1D };
        List<String> reads = new ArrayList<>();
        SpellMetadata[] metadata = { new SpellMetadata() };
        IllegalStateException failure = new IllegalStateException("time evaluation");
        boolean[] failTime = { false };
        PieceBehavior.Evaluation evaluation = new PieceBehavior.Evaluation() {

            public Object parameter(String name) {
                assertEquals(1, metadata[0].complexity());
                assertEquals(1, metadata[0].projection());
                reads.add(name);
                if (name.equals("psi.spellparam.power")) return inputs[0];
                assertEquals("psi.spellparam.time", name);
                if (failTime[0]) throw failure;
                return inputs[1];
            }

            public Object withReentryFallback(Object fallback, java.util.function.Supplier<Object> body) {
                throw new AssertionError();
            }

            public SpellCompilationException error(String key) {
                return new SpellCompilationException(key, 4, 4);
            }
        };
        Object[][] cases = { { "speed", 1D, 200000000D, 1000000020, 705032744 },
            { "wither", 1D, 220000000D, 105032724, 525163560 }, { "strength", 2D, 3D, 140, 640 },
            { "fire_resistance", null, 3D, 35, 115 } };
        for (Object[] row : cases) {
            metadata[0] = new SpellMetadata();
            reads.clear();
            inputs[0] = (Double) row[1];
            inputs[1] = (Double) row[2];
            registry.resolve("psi:trick_" + row[0])
                .addToMetadata(null, metadata[0], evaluation);
            assertEquals(row[3], metadata[0].potency());
            assertEquals(row[4], metadata[0].cost());
            assertEquals(
                row[1] == null ? Arrays.asList("psi.spellparam.time")
                    : Arrays.asList("psi.spellparam.power", "psi.spellparam.time"),
                reads);
        }
        PieceBehavior speed = registry.resolve("psi:trick_speed");
        inputs[0] = null;
        inputs[1] = 1D;
        metadata[0] = new SpellMetadata();
        reads.clear();
        failTime[0] = true;
        assertSame(
            failure,
            assertThrows(IllegalStateException.class, () -> speed.addToMetadata(null, metadata[0], evaluation)));
        assertEquals(Arrays.asList("psi.spellparam.power", "psi.spellparam.time"), reads);
        failTime[0] = false;
        metadata[0] = new SpellMetadata();
        assertEquals(
            "psi.spellerror.nonpositiveinteger",
            assertThrows(SpellCompilationException.class, () -> speed.addToMetadata(null, metadata[0], evaluation))
                .getMessage());
        inputs[0] = 100000D;
        metadata[0] = new SpellMetadata();
        SpellCompilationException overflow = assertThrows(
            SpellCompilationException.class,
            () -> speed.addToMetadata(null, metadata[0], evaluation));
        assertEquals("psi.spellerror.statoverflow", overflow.getMessage());
        assertEquals(-1, overflow.x());
        assertEquals(0, metadata[0].potency());
        assertEquals(0, metadata[0].cost());
    }

    private static SpellDocument potion(String id, boolean power, String level, String duration) {
        SpellDocument document = spell("potion");
        document.put(4, 4, piece(id, "_target", 4, "_power", 1, "_time", 2));
        document.put(5, 4, piece("selector_caster"));
        if (power) document.put(4, 3, number(level));
        document.put(4, 5, number(duration));
        return document;
    }

    private static PieceDocument number(String value) {
        NBTTagCompound data = piece("constant_number").data();
        data.setString("constantValue", value);
        return new PieceDocument(data);
    }
}
