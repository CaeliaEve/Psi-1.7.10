package vazkii.psi.common.network.message;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;

/** A decoded energy update, copied before crossing into the game thread. */
public interface EnergyMessage extends IMessage {

    EnergyMessage snapshot();

    void apply(PsiPlayerProperties properties);
}
