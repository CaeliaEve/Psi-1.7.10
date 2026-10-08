package vazkii.psi.common.spell;

import vazkii.psi.common.legacy.spell.PieceDocument;

/** Routes a parameter lookup without becoming an executable dependency. */
public interface PieceRedirector extends PieceBehavior {

    SpellParameter.Side remapSide(PieceDocument piece, SpellParameter.Side incomingSide);
}
