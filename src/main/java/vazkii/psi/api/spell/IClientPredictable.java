package vazkii.psi.api.spell;

import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;

/** Explicit opt-in to the recoverable client form of a spell piece. */
public interface IClientPredictable {

    Object executePrediction(PieceDocument piece, PieceBehavior.Execution execution);
}
