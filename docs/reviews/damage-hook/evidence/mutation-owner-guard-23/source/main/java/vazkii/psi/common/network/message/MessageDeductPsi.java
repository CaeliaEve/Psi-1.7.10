package vazkii.psi.common.network.message;

import io.netty.buffer.ByteBuf;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;

/** Fixed-width signed integers retain the original deduction arithmetic. */
public final class MessageDeductPsi implements EnergyMessage {

    private int previous, current, cooldown;
    private boolean shatter, initialized;

    public MessageDeductPsi() {}

    public MessageDeductPsi(int previous, int current, int cooldown, boolean shatter) {
        this.previous = previous;
        this.current = current;
        this.cooldown = cooldown;
        this.shatter = shatter;
        initialized = true;
    }

    public void fromBytes(ByteBuf buffer) {
        initialized = false;
        int decodedPrevious = buffer.readInt(), decodedCurrent = buffer.readInt(), decodedCooldown = buffer.readInt();
        boolean decodedShatter = buffer.readBoolean();
        previous = decodedPrevious;
        current = decodedCurrent;
        cooldown = decodedCooldown;
        shatter = decodedShatter;
        initialized = true;
    }

    public void toBytes(ByteBuf buffer) {
        requirePayload();
        buffer.writeInt(previous)
            .writeInt(current)
            .writeInt(cooldown)
            .writeBoolean(shatter);
    }

    public EnergyMessage snapshot() {
        requirePayload();
        return new MessageDeductPsi(previous, current, cooldown, shatter);
    }

    public void apply(PsiPlayerProperties properties) {
        requirePayload();
        properties.energyView()
            .capture(
                properties.state()
                    .availablePsi());
        properties.state()
            .availablePsi(current);
        properties.state()
            .regenCooldown(cooldown);
        properties.energyView()
            .deducted(previous, previous - current, shatter);
    }

    private void requirePayload() {
        if (!initialized) throw new IllegalStateException("Deduction has not been decoded");
    }
}
