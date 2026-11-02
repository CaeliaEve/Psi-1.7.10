package vazkii.psi.common.spell;

import java.util.List;

import vazkii.psi.common.legacy.spell.PieceDocument;

public interface PieceBehavior {

    enum Kind {
        SELECTOR,
        OPERATOR,
        CONSTANT,
        CONNECTOR,
        MODIFIER,
        TRICK,
        ERROR_HANDLER
    }

    Kind kind();

    Class<?> evaluationType();

    List<SpellParameter> parameters();

    void addToMetadata(PieceDocument piece, SpellMetadata metadata);

    Object execute(PieceDocument piece, Execution execution);

    interface Execution {

        default SpellCastContext castContext() {
            return SpellCastContext.EMPTY;
        }

        Object parameter(String name);

        void debug(String message);

        void stop();
    }
}
