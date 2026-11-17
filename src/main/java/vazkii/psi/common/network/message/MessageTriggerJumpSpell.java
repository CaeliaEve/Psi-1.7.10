package vazkii.psi.common.network.message;

import net.minecraft.entity.player.EntityPlayer;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;
import vazkii.psi.api.exosuit.PsiArmorEvent;

/** Serverbound empty trigger for the jump armor event. */
public final class MessageTriggerJumpSpell implements IMessage {

    @Override
    public void fromBytes(ByteBuf buffer) {}

    @Override
    public void toBytes(ByteBuf buffer) {}

    public void apply(EntityPlayer player) {
        if (player != null) PsiArmorEvent.postJump(player);
    }
}
