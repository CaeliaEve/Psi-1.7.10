package vazkii.psi.common.spell.base;

import java.util.Collections;
import java.util.List;

import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;

/** Source modifiers that apply to the compiled cast session. */
public final class ModifierSpellPieces {

    private ModifierSpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:error_suppressor", new ErrorSuppressor());
    }

    private static final class ErrorSuppressor implements PieceBehavior {

        public Kind kind() {
            return Kind.MODIFIER;
        }

        public Class<?> evaluationType() {
            return Void.class;
        }

        public List<SpellParameter> parameters() {
            return Collections.emptyList();
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.errorsSuppressed = true;
        }

        public Object execute(PieceDocument piece, Execution execution) {
            return null;
        }
    }
}
