package vazkii.psi.client.gui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.ItemStack;

import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.common.item.ItemExosuitController;

/** Socket and sector calculations independent of the screen and input devices. */
final class SocketSelectLayout {

    static final double TURN = 2D * Math.PI;

    private SocketSelectLayout() {}

    static ISocketable magazine(ItemStack held, ItemStack[] armor, int controlSlot) {
        ItemStack source = held != null && held.getItem() instanceof ItemExosuitController
            ? ItemExosuitController.controlledArmor(armor, controlSlot) : held;
        return ISocketable.isSocketable(source) ? ISocketable.socketable(source) : null;
    }

    static List<Integer> availableSlots(ISocketable magazine) {
        if (magazine == null) return Collections.emptyList();
        List<Integer> slots = new ArrayList<>();
        int last = magazine.getLastSlot();
        for (int slot = 0; slot <= last; slot++) {
            if (magazine.isSocketSlotAvailable(slot)) slots.add(slot);
        }
        return slots;
    }

    /** The first sector is centered at twelve o'clock. Indices increase clockwise in screen coordinates. */
    static int sectorIndex(double dx, double dy, double innerRadius, double outerRadius, int count) {
        double distance = dx * dx + dy * dy;
        if (count <= 0 || distance < innerRadius * innerRadius || distance > outerRadius * outerRadius) return -1;
        double step = TURN / count;
        int sector = (int) Math.floor((Math.atan2(dx, -dy) + step / 2D) / step);
        return Math.floorMod(sector, count);
    }
}
