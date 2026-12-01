package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.network.message.MessageChangeControllerSlot;
import vazkii.psi.common.network.message.MessageEidosSync;
import vazkii.psi.common.network.message.MessageFlashRingSync;
import vazkii.psi.common.network.message.MessageLoopcastSync;
import vazkii.psi.common.network.message.MessageSpamlessChat;
import vazkii.psi.common.network.message.MessageSpellError;
import vazkii.psi.common.network.message.MessageTriggerJumpSpell;
import vazkii.psi.common.network.message.MessageVisualEffect;

/** Narrow wire checks for the eight messages added after the original 0..7 set. */
class PsiAuxiliaryNetworkMessageTest {

    @Test
    void scalarMessagesRoundTrip() {
        MessageEidosSync eidos = roundTrip(new MessageEidosSync(17), new MessageEidosSync());
        assertEquals(17, eidos.reversionTime());

        MessageLoopcastSync loop = roundTrip(new MessageLoopcastSync(42, true, 8), new MessageLoopcastSync());
        assertEquals(42, loop.entityId());
        assertTrue(loop.loopcasting());
        assertEquals(8, loop.hand());

        MessageSpamlessChat chat = roundTrip(new MessageSpamlessChat("hello", 3), new MessageSpamlessChat());
        assertEquals("hello", chat.message());
        assertEquals(696972, chat.magic());

        MessageSpellError error = roundTrip(new MessageSpellError("psi.spellerror.position", 2, 5),
            new MessageSpellError());
        assertEquals("psi.spellerror.position", error.message());
        assertEquals(2, error.x());
        assertEquals(5, error.y());
    }

    @Test
    void visualAndServerboundMessagesRoundTrip() {
        MessageVisualEffect visual = roundTrip(
            new MessageVisualEffect(0x12_34_56, 1, 2, 3, 4, 5, 6, MessageVisualEffect.TYPE_CRAFT),
            new MessageVisualEffect());
        assertEquals(0x12_34_56, visual.color());
        assertEquals(4, visual.width());
        assertEquals(MessageVisualEffect.TYPE_CRAFT, visual.effectType());

        MessageChangeControllerSlot controller = roundTrip(new MessageChangeControllerSlot(4, 9),
            new MessageChangeControllerSlot());
        assertEquals(4, controller.controlSlot());
        assertEquals(9, controller.slot());

        MessageFlashRingSync flash = roundTrip(
            new MessageFlashRingSync(new SpellDocument("wire", new UUID(1, 2))),
            new MessageFlashRingSync());
        assertEquals("wire", flash.spell().name());

        MessageTriggerJumpSpell jump = roundTrip(new MessageTriggerJumpSpell(), new MessageTriggerJumpSpell());
        assertFalse(jump == null);
    }

    private static <T extends cpw.mods.fml.common.network.simpleimpl.IMessage> T roundTrip(T source, T target) {
        ByteBuf wire = Unpooled.buffer();
        source.toBytes(wire);
        target.fromBytes(wire);
        wire.release();
        return target;
    }
}
