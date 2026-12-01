package vazkii.psi.client.gui;

import java.util.List;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;

import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import com.gtnewhorizons.angelica.glsm.GLStateManager;

import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.common.item.ItemExosuitController;
import vazkii.psi.common.network.PsiNetwork;
import vazkii.psi.common.network.message.MessageChangeControllerSlot;
import vazkii.psi.common.network.message.MessageChangeSocketableSlot;

/** Hold the master key to aim at a socket, then release or left-click to select it. */
public final class GuiSocketSelect extends GuiScreen {

    private static final int MUTED = 0xFFB1BDD1;
    private final ItemStack openedWith;
    private final boolean controller;
    private final RenderItem itemRenderer = new RenderItem();
    private int hotbarSlot = -1;
    private int controlSlot;

    public GuiSocketSelect(ItemStack heldStack) {
        openedWith = heldStack;
        controller = heldStack.getItem() instanceof ItemExosuitController;
        if (controller) {
            controlSlot = Math.floorMod(ItemExosuitController.selectedControlSlot(heldStack),
                ItemExosuitController.CONTROL_SLOT_COUNT);
        }
    }

    @Override
    public void initGui() {
        if (hotbarSlot < 0 && mc.thePlayer != null) hotbarSlot = mc.thePlayer.inventory.currentItem;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void updateScreen() {
        if (held() == null) mc.displayGuiScreen(null);
    }

    private ItemStack held() {
        if (mc.thePlayer == null || !mc.thePlayer.isEntityAlive() || mc.thePlayer.inventory.currentItem != hotbarSlot)
            return null;
        ItemStack held = mc.thePlayer.getHeldItem();
        // Vanilla can replace the client stack while synchronizing its NBT, even if the held item has not changed.
        return held != null && held.stackSize > 0 && held.getItem() == openedWith.getItem() ? held : null;
    }

    private int outerRadius() {
        return Math.max(24, Math.min(94, Math.min(width / 2 - 12, height / 2 - 28)));
    }

    private int innerRadius() {
        return outerRadius() / 2;
    }

    private int hovered(int x, int y, int count) {
        return SocketSelectLayout.sectorIndex(x - width / 2, y - height / 2, innerRadius(), outerRadius(), count);
    }

    public void onMasterReleased() {
        int x = Mouse.getX() * width / mc.displayWidth;
        int y = height - Mouse.getY() * height / mc.displayHeight - 1;
        select(x, y, true);
    }

    @Override
    protected void mouseClicked(int x, int y, int button) {
        if (button == 1 && controller) {
            controlSlot = (controlSlot + 1) % ItemExosuitController.CONTROL_SLOT_COUNT;
        } else if (button == 0) {
            select(x, y, false);
        }
    }

    private void select(int x, int y, boolean released) {
        ItemStack held = held();
        if (held != null) {
            ISocketable magazine = SocketSelectLayout.magazine(held, mc.thePlayer.inventory.armorInventory, controlSlot);
            List<Integer> slots = SocketSelectLayout.availableSlots(magazine);
            int hovered = hovered(x, y, slots.size());
            if (hovered >= 0) {
                int slot = slots.get(hovered);
                if (controller) PsiNetwork.channel().sendToServer(new MessageChangeControllerSlot(controlSlot, slot));
                else PsiNetwork.channel().sendToServer(new MessageChangeSocketableSlot(slot));
            } else if (released && controller && controlSlot != ItemExosuitController.selectedControlSlot(held)) {
                // Cycling a piece also works without aiming at a wedge: keep that piece's current socket.
                int slot = magazine == null ? Math.max(0, ItemExosuitController.mappedSlot(held, controlSlot))
                    : magazine.getSelectedSlot();
                if (!slots.isEmpty() && !slots.contains(slot)) slot = slots.get(0);
                PsiNetwork.channel().sendToServer(new MessageChangeControllerSlot(controlSlot, slot));
            }
            if (!released && hovered < 0) return;
        }
        mc.displayGuiScreen(null);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        ItemStack held = held();
        if (held == null) return;
        ISocketable magazine = SocketSelectLayout.magazine(held, mc.thePlayer.inventory.armorInventory, controlSlot);
        List<Integer> slots = SocketSelectLayout.availableSlots(magazine);
        int hover = hovered(mouseX, mouseY, slots.size());
        PsiGuiRender.withState(() -> drawWheel(held, magazine, slots, hover));
    }

    private void drawWheel(ItemStack held, ISocketable magazine, List<Integer> slots, int hover) {
        int x = width / 2;
        int y = height / 2;
        int outer = outerRadius();
        int inner = innerRadius();
        int selectedSlot = magazine == null ? -1 : magazine.getSelectedSlot();
        double step = slots.isEmpty() ? 0D : SocketSelectLayout.TURN / slots.size();

        PsiGuiRender.shapes();
        PsiGuiRender.rect(0, 0, width, height, 0x68090D17);
        arc(x, y, 0, outer + 2, 0, SocketSelectLayout.TURN, 0xE3121B2B);
        for (int i = 0; i < slots.size(); i++) {
            double angle = i * step;
            double half = step / 2D - Math.min(0.025D, step / 10D);
            boolean selected = slots.get(i) == selectedSlot;
            int base = i == hover ? 0xFF496A90 : selected ? 0xFF365471 : 0xFF25344C;
            int rim = selected ? 0xFF76E6E2 : i == hover ? 0xFFB8DAFC : 0xFF4C5F7D;
            arc(x, y, inner, outer, angle - half, angle + half, base);
            arc(x, y, outer - 2, outer, angle - half, angle + half, rim);
            if (selected) arc(x, y, inner, inner + 2, angle - half, angle + half, rim);
        }
        arc(x, y, 0, inner - 2, 0, SocketSelectLayout.TURN, 0xF2121C2D);

        PsiGuiRender.text();
        center(controller ? I18n.format("psimisc.socket.controller") : held.getDisplayName(), x, y - outer - 15,
            0xFFFFFFFF, width - 16);
        int iconRadius = (outer + inner) / 2;
        for (int i = 0; i < slots.size(); i++) {
            int slot = slots.get(i);
            int ix = x + (int) Math.round(Math.sin(i * step) * iconRadius);
            int iy = y - (int) Math.round(Math.cos(i * step) * iconRadius);
            ItemStack bullet = magazine.getBulletInSocket(slot);
            if (bullet == null) {
                center(Integer.toString(slot + 1), ix, iy - 4, MUTED, 20);
            } else {
                PsiGuiRender.icon(mc, itemRenderer, bullet, ix - 8, iy - 8);
            }
        }

        int chosen = hover >= 0 ? slots.get(hover) : selectedSlot;
        ItemStack bullet = magazine == null || chosen < 0 ? null : magazine.getBulletInSocket(chosen);
        String name = bullet != null ? bullet.getDisplayName() : I18n.format(
            slots.isEmpty() ? "psimisc.socket.unavailable" : "psimisc.socket.empty");
        int hubWidth = inner * 2 - 12;
        String title = controller ? PsiGuiRender.controlName(controlSlot)
            : chosen >= 0 ? I18n.format("psimisc.socket.number", chosen + 1) : I18n.format("psimisc.socket.title");
        center(title, x, y - 10, 0xFF76E6E2, hubWidth);
        center(name, x, y + 3, 0xFFFFFFFF, hubWidth);
        center(I18n.format("psimisc.socket.select"), x, y + outer + 7, MUTED, width - 16);
        if (controller) center(I18n.format("psimisc.socket.cycle"), x, y + outer + 18, MUTED, width - 16);
    }

    private void center(String text, int x, int y, int color, int maxWidth) {
        String clipped = fontRendererObj.trimStringToWidth(text, maxWidth);
        fontRendererObj.drawStringWithShadow(clipped, x - fontRendererObj.getStringWidth(clipped) / 2, y, color);
    }

    private static void arc(int x, int y, int inner, int outer, double start, double end, int color) {
        int segments = Math.max(1, (int) Math.ceil((end - start) * 12D));
        PsiGuiRender.color(color);
        GLStateManager.glBegin(GL11.GL_TRIANGLE_STRIP);
        try {
            for (int i = 0; i <= segments; i++) {
                double angle = start + (end - start) * i / segments;
                double sin = Math.sin(angle);
                double cos = Math.cos(angle);
                GLStateManager.glVertex2d(x + sin * inner, y - cos * inner);
                GLStateManager.glVertex2d(x + sin * outer, y - cos * outer);
            }
        } finally {
            GLStateManager.glEnd();
        }
    }
}
