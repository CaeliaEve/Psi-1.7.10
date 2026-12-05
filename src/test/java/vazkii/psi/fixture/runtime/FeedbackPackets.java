package vazkii.psi.fixture.runtime;

import static org.junit.jupiter.api.Assertions.*;

import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import vazkii.psi.common.network.message.MessageSpellError;

public final class FeedbackPackets {

    public static <T extends IMessage> T read(EmbeddedChannel channel, int discriminator, T message) {
        FMLProxyPacket packet = assertInstanceOf(FMLProxyPacket.class, channel.readOutbound());
        ByteBuf payload = packet.payload();
        try {
            assertEquals("psi", packet.channel());
            assertEquals(discriminator, payload.readUnsignedByte());
            message.fromBytes(payload);
            assertEquals(0, payload.readableBytes());
            return message;
        } finally {
            payload.release();
        }
    }

    public static MessageSpellError spellError(EmbeddedChannel channel, String key, int x, int y) {
        MessageSpellError error = read(channel, 11, new MessageSpellError());
        assertEquals(key, error.message());
        assertEquals(x, error.x(), "one-based error column");
        assertEquals(y, error.y(), "one-based error row");
        return error;
    }
}
