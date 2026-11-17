package vazkii.psi.common.spell;

import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class EntitySpellPiecesTest {

    @Test
    void sourceEntityReadersCompileWithExactContracts() {
        PieceRegistry registry = BasicSpellPieces.registry();
        assertNotNull(registry.resolve("psi:operator_entity_position"), "missing source operator_entity_position");
        assertNotNull(registry.resolve("psi:operator_entity_height"), "missing source operator_entity_height");
        assertNotNull(registry.resolve("psi:operator_entity_health"), "missing source operator_entity_health");

        String[] readers = { "operator_entity_position", "operator_entity_height", "operator_entity_health",
            "operator_entity_look", "operator_entity_axial_look" };
        Class<?>[] types = { Vector3.class, Double.class, Double.class, Vector3.class, Vector3.class };
        for (int i = 0; i < readers.length; i++) {
            PieceBehavior behavior = registry.resolve("psi:" + readers[i]);
            assertNotNull(behavior, "missing source " + readers[i]);
            assertEquals(PieceBehavior.Kind.OPERATOR, behavior.kind());
            assertEquals(types[i], behavior.evaluationType());
            assertEquals(
                1,
                behavior.parameters()
                    .size());
            SpellParameter target = behavior.parameters()
                .get(0);
            assertEquals("psi.spellparam.target", target.name());
            assertEquals(Entity.class, target.requiredType());
            assertFalse(target.canDisable());
            assertFalse(target.requiresConstant());
            assertEquals(SpellParameter.Side.OFF, target.side(piece(readers[i])));
            CompiledSpell compiled = compile(graph(readers[i]));
            assertEquals(
                2,
                compiled.metadata()
                    .complexity());
            assertEquals(
                3,
                compiled.metadata()
                    .bandwidth());
            assertEquals(
                0,
                compiled.metadata()
                    .potency());
            assertEquals(
                0,
                compiled.metadata()
                    .cost());
            assertEquals(
                0,
                compiled.metadata()
                    .projection());
        }
        SpellDocument unset = graph("operator_entity_position");
        unset.put(1, 1, piece("operator_entity_position"));
        SpellCompilationException off = assertThrows(SpellCompilationException.class, () -> compile(unset));
        assertEquals("psi.spellerror.unsetparam", off.getMessage());
        assertEquals(1, off.x());
        assertEquals(1, off.y());
        SpellDocument wrong = graph("operator_entity_position");
        wrong.put(2, 1, piece("constant_number"));
        SpellCompilationException invalid = assertThrows(SpellCompilationException.class, () -> compile(wrong));
        assertEquals("psi.spellerror.invalidparam", invalid.getMessage());
        assertEquals(1, invalid.x());
        assertEquals(1, invalid.y());
    }

    @Test
    void entityMotionCompilesWithSourceContract() {
        PieceRegistry registry = BasicSpellPieces.registry();
        assertNotNull(registry.resolve("psi:operator_entity_motion"), "missing source operator_entity_motion");
        PieceBehavior behavior = registry.resolve("psi:operator_entity_motion");
        assertEquals(PieceBehavior.Kind.OPERATOR, behavior.kind());
        assertEquals(Vector3.class, behavior.evaluationType());
        java.util.List<SpellParameter> parameters = behavior.parameters();
        assertEquals(1, parameters.size());
        SpellParameter target = parameters.get(0);
        assertEquals("psi.spellparam.target", target.name());
        assertEquals(Entity.class, target.requiredType());
        assertFalse(target.canDisable());
        assertFalse(target.requiresConstant());
        assertEquals(SpellParameter.Side.OFF, target.side(piece("operator_entity_motion")));
        SpellMetadata own = new SpellMetadata();
        behavior.addToMetadata(piece("operator_entity_motion"), own);
        assertEquals(1, own.complexity());
        SpellMetadata metadata = compile(graph("operator_entity_motion")).metadata();
        assertEquals(2, metadata.complexity());
        assertEquals(3, metadata.bandwidth());
        assertEquals(0, metadata.cost());
        assertEquals(0, metadata.potency());
        assertEquals(0, metadata.projection());
        for (boolean unset : new boolean[] { true, false }) {
            SpellDocument invalid = graph("operator_entity_motion");
            invalid.put(unset ? 1 : 2, 1, piece(unset ? "operator_entity_motion" : "constant_number"));
            SpellCompilationException error = assertThrows(SpellCompilationException.class, () -> compile(invalid));
            assertEquals(unset ? "psi.spellerror.unsetparam" : "psi.spellerror.invalidparam", error.getMessage());
            assertEquals(1, error.x());
            assertEquals(1, error.y());
        }
    }

    @Test
    void attackTargetSelectorUsesTheProjectileHitLivingEntity() {
        PieceBehavior behavior = BasicSpellPieces.registry()
            .resolve("psi:selector_attack_target");
        assertNotNull(behavior);
        assertEquals(PieceBehavior.Kind.SELECTOR, behavior.kind());
        assertEquals(net.minecraft.entity.EntityLivingBase.class, behavior.evaluationType());
        assertTrue(behavior.parameters().isEmpty());
        SpellMetadata metadata = new SpellMetadata();
        behavior.addToMetadata(piece("selector_attack_target"), metadata);
        assertEquals(1, metadata.complexity());
    }

    private static PieceDocument piece(String suffix, Object... parameters) {
        NBTTagCompound data = new NBTTagCompound();
        data.setString("key", "psi:" + suffix);
        NBTTagCompound params = new NBTTagCompound();
        for (int i = 0; i < parameters.length; i += 2)
            params.setInteger("psi.spellparam." + parameters[i], (Integer) parameters[i + 1]);
        data.setTag("params", params);
        return new PieceDocument(data);
    }

    private static SpellDocument graph(String reader) {
        SpellDocument doc = new SpellDocument("entity readers", new UUID(0, 95));
        doc.put(0, 1, piece("trick_debug", "target", 4));
        doc.put(1, 1, piece(reader, "target", 4));
        doc.put(2, 1, piece("selector_focal_point"));
        return doc;
    }

    private static CompiledSpell compile(SpellDocument doc) {
        return new SpellCompiler(BasicSpellPieces.registry())
            .compile(SpellDocumentCodec.read(SpellDocumentCodec.write(doc)));
    }
}
