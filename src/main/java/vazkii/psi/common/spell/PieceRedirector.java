package vazkii.psi.common.spell;

/** Routes a parameter lookup without becoming an executable dependency. */
public interface PieceRedirector extends PieceBehavior {

    SpellParameter.Side remapSide(PieceDocument piece, SpellParameter.Side incomingSide);
}
