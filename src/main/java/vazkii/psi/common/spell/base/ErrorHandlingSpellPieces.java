package vazkii.psi.common.spell.base;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceErrorCatcher;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;

/** Source error catcher with compile-bound target and raw replacement. */
public final class ErrorHandlingSpellPieces {

    private static final String TARGET = "psi.spellparam.target";
    private static final String FALLBACK = "psi.spellparam.fallback";

    private ErrorHandlingSpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:error_catch", new ErrorCatch());
    }

    private static final class ErrorCatch implements PieceErrorCatcher {

        private final List<SpellParameter> parameters = Collections.unmodifiableList(
            Arrays.asList(
                new SpellParameter(TARGET, SpellParameter.Any.class, false, false),
                new SpellParameter(FALLBACK, SpellParameter.Any.class, false, false)));

        public Kind kind() {
            return Kind.ERROR_HANDLER;
        }

        public Class<?> evaluationType() {
            return Void.class;
        }

        public List<SpellParameter> parameters() {
            return parameters;
        }

        public String handledParameter() {
            return TARGET;
        }

        public String replacementParameter() {
            return FALLBACK;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            return null;
        }
    }
}
