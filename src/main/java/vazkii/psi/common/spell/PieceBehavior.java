package vazkii.psi.common.spell;

import java.util.List;
import java.util.function.Supplier;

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

    default void addToMetadata(PieceDocument piece, SpellMetadata metadata, Evaluation evaluation) {
        addToMetadata(piece, metadata);
    }

    default Object evaluate(PieceDocument piece, Evaluation evaluation) {
        return null;
    }

    Object execute(PieceDocument piece, Execution execution);

    interface Evaluation {

        Object parameter(String name);

        Object withReentryFallback(Object fallback, Supplier<Object> body);

        SpellCompilationException error(String fullKey);
    }

    interface Execution {

        default SpellCastContext castContext() {
            return new SpellCastContext(null);
        }

        Object parameter(String name);

        void debug(String message);

        void stop();

        default void breakLoop() {
            stop();
        }

        default void delay(int ticks) {
            throw new UnsupportedOperationException("This execution cannot delay");
        }

        default boolean isMemorySlotLocked(int memorySlot) {
            throw new UnsupportedOperationException("This execution cannot query memory slot locks");
        }

        default void lockMemorySlot(int memorySlot) {
            throw new UnsupportedOperationException("This execution cannot lock memory slots");
        }
    }
}
