package vazkii.psi.common.entity;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class EntitySpellProjectileTest {

    @Test
    void spawnDataRoundTripsBulletAndColorizerSnapshots() {
        EntitySpellProjectile original = new EntitySpellProjectile(null)
            .setInfo(null, null, null);
        ByteBuf encoded = Unpooled.buffer();
        ByteBuf roundTrip = Unpooled.buffer();
        try {
            original.writeSpawnData(encoded);
            EntitySpellProjectile restored = new EntitySpellProjectile(null);
            restored.readSpawnData(encoded.duplicate());
            restored.writeSpawnData(roundTrip);
            assertEquals(encoded.readableBytes(), roundTrip.readableBytes());
            byte[] expected = new byte[encoded.readableBytes()];
            byte[] actual = new byte[roundTrip.readableBytes()];
            encoded.getBytes(encoded.readerIndex(), expected);
            roundTrip.getBytes(roundTrip.readerIndex(), actual);
            assertArrayEquals(expected, actual);
        } finally {
            encoded.release();
            roundTrip.release();
        }
    }

}
