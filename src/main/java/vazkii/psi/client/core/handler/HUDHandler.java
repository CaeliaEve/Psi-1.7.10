package vazkii.psi.client.core.handler;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.CADComponentLookup;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.client.gui.PsiGuiRender;
import vazkii.psi.common.core.handler.PsiConfig;
import vazkii.psi.common.item.ItemExosuitController;
import vazkii.psi.common.item.ItemFlashRing;
import vazkii.psi.common.legacy.player.PlayerPsiState;
import vazkii.psi.common.legacy.player.PsiPlayerEnergyView;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;

/** The in-game Psi meter and selected spell preview. */
public final class HUDHandler {

    private static final int BAR_WIDTH = 12;
    private static final int EDGE_MARGIN = 8;
    private static final int TEXT_COLOR = 0xFFE8EEF8;
    private static final int REVERSAL_COLOR = 0xFFFFB3DE;
    private static final int ANCHOR_COLOR = 0xFFB9AEFF;
    private final RenderItem itemRenderer = new RenderItem();

    @SubscribeEvent
    public void render(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.gameSettings.hideGUI) return;

        PsiPlayerProperties data = PsiPlayerProperties.get(mc.thePlayer);
        PlayerPsiState state = data.state();
        PsiPlayerEnergyView view = data.energyView();
        ItemStack held = mc.thePlayer.getHeldItem();
        int total = data.getTotalPsi();
        boolean activeDeduction = false;
        for (PsiPlayerEnergyView.Deduction deduction : view.deductions()) {
            if (!deduction.invalid) {
                activeDeduction = true;
                break;
            }
        }
        if (!shouldShow(PsiConfig.contextSensitiveBar(), state.availablePsi(), total, state.overflowed(),
            activeDeduction, data.eidosReverting(), state.eidosAnchorTime(), isPsiHeld(held))) return;

        boolean right = PsiConfig.psiBarOnRight();
        int width = event.resolution.getScaledWidth();
        int height = event.resolution.getScaledHeight();
        int x = barX(width, right);
        int barHeight = Math.max(12, Math.min(90, height - 32));
        int y = (height - barHeight) / 2;
        ItemStack cad = PsiAPI.getPlayerCAD(mc.thePlayer);
        ICAD cadItem = cad == null ? null : (ICAD) cad.getItem();
        int capacity = cadItem == null ? 0 : cadItem.getStatValue(cad, EnumCADStat.OVERFLOW);
        int stored = cadItem == null ? 0 : cadItem.getStoredPsi(cad);
        int color = CADComponentLookup.color(cadItem == null ? null : cadItem.getComponentInSlot(cad,
            EnumCADComponent.DYE));
        float partial = event.partialTicks;

        PsiGuiRender.withState(() -> {
            PsiGuiRender.shapes();
            drawMeter(x, y, barHeight, total, data, color, stored, capacity, partial,
                mc.thePlayer.ticksExisted);
            int labelEdge = right ? x - 5 : x + BAR_WIDTH + 5;
            drawLabels(mc, held, data, total, capacity, stored, labelEdge, y, right);
        });
    }

    static boolean shouldShow(boolean contextSensitive, int available, int total, boolean overflowed,
        boolean activeDeduction, boolean reverting, int anchorTicks, boolean holdingPsiItem) {
        return !contextSensitive || available < total || overflowed || activeDeduction || reverting
            || anchorTicks > 0 || holdingPsiItem;
    }

    static boolean isPsiHeld(ItemStack held) {
        if (held == null || held.stackSize <= 0 || held.getItem() == null) return false;
        if (ISocketable.isSocketable(held) || held.getItem() instanceof ItemExosuitController
            || held.getItem() instanceof ItemFlashRing) return true;
        String name = held.getItem().getUnlocalizedName();
        return name != null && (name.startsWith("item.psi.") || name.startsWith("tile.psi."));
    }

    static int barX(int screenWidth, boolean onRight) {
        return onRight ? screenWidth - EDGE_MARGIN - BAR_WIDTH : EDGE_MARGIN;
    }

    static int fillPixels(int last, int current, int capacity, int height, float partialTicks) {
        if (capacity <= 0 || height <= 0) return 0;
        double partial = Math.max(0D, Math.min(1D, partialTicks));
        double interpolated = last + ((double) current - last) * partial;
        return (int) Math.round(Math.max(0D, Math.min(1D, interpolated / capacity)) * height);
    }

    private static void drawMeter(int x, int y, int height, int total, PsiPlayerProperties data, int color,
        int stored, int capacity, float partial, int ticks) {
        PlayerPsiState state = data.state();
        PsiPlayerEnergyView view = data.energyView();
        int innerTop = y + 2;
        int bottom = y + height - 2;
        int innerHeight = bottom - innerTop;
        boolean battery = capacity != 0;
        int fillRight = x + BAR_WIDTH - (battery ? 5 : 2);
        int border = state.overflowed() ? 0xFFE06B77
            : data.eidosReverting() ? REVERSAL_COLOR : state.eidosAnchorTime() > 0 ? ANCHOR_COLOR : 0xFF52627D;
        PsiGuiRender.rect(x, y, x + BAR_WIDTH, y + 1, border);
        PsiGuiRender.rect(x, y + height - 1, x + BAR_WIDTH, y + height, border);
        PsiGuiRender.rect(x, y + 1, x + 1, y + height - 1, border);
        PsiGuiRender.rect(x + BAR_WIDTH - 1, y + 1, x + BAR_WIDTH, y + height - 1, border);
        PsiGuiRender.rect(x + 1, y + 1, x + BAR_WIDTH - 1, y + height - 1, 0xDF0C1220);
        int fill = fillPixels(view.lastAvailablePsi(), state.availablePsi(), total, innerHeight, partial);
        PsiGuiRender.rect(x + 2, bottom - fill, fillRight, bottom, 0xFF000000 | color & 0xFFFFFF);
        if (battery) {
            int stripe = fillRight + 1;
            int charge = capacity < 0 ? innerHeight : fillPixels(stored, stored, capacity, innerHeight, 0F);
            PsiGuiRender.rect(stripe, innerTop, x + BAR_WIDTH - 2, bottom, 0xFF303B52);
            PsiGuiRender.rect(stripe, bottom - charge, x + BAR_WIDTH - 2, bottom, 0xFFD7AD72);
        }

        for (PsiPlayerEnergyView.Deduction deduction : view.deductions()) {
            if (deduction.invalid) continue;
            int top = bottom - fillPixels(deduction.current, deduction.current, total, innerHeight, 0F);
            int after = deduction.current - deduction.deduct;
            int end = bottom - fillPixels(after, after, total, innerHeight, 0F);
            int alpha = Math.round(210 * deduction.getPercentile(partial));
            int flash = deduction.shatter ? 0xFF515D : 0xEAFAFF;
            PsiGuiRender.rect(x + 2, top, fillRight, end, alpha << 24 | flash);
        }
        if (state.overflowed()) {
            int alpha = 64 + (int) (32 * Math.sin((ticks + partial) * 0.45));
            PsiGuiRender.rect(x + 1, y + 1, x + BAR_WIDTH - 1, y + height - 1, alpha << 24 | 0xFF374B);
        }
    }

    private void drawLabels(Minecraft mc, ItemStack held, PsiPlayerProperties data, int total, int capacity,
        int stored, int edge, int y, boolean right) {
        FontRenderer font = mc.fontRenderer;
        PsiGuiRender.text();
        label(font, data.state().availablePsi() + " / " + total, edge, y + 1, TEXT_COLOR, right);
        y += 12;
        if (data.state().overflowed()) {
            label(font, I18n.format("psimisc.hud.overflow"), edge, y, 0xFFFF8893, right);
            y += 12;
        } else if (capacity != 0) {
            String charge = capacity < 0 ? I18n.format("psimisc.hud.unlimited") : stored + " / " + capacity;
            label(font, I18n.format("psimisc.hud.battery", charge), edge, y, 0xFFD7AD72, right);
            y += 12;
        }
        if (data.eidosReverting()) {
            label(font, I18n.format("psimisc.hud.reversal", seconds(data.eidosReversionTime())), edge, y,
                REVERSAL_COLOR, right);
            y += 12;
        }
        int anchor = data.state().eidosAnchorTime();
        if (anchor > 0) {
            label(font, I18n.format("psimisc.hud.anchor", seconds(anchor)), edge, y, ANCHOR_COLOR, right);
            y += 12;
        }

        ItemStack source = held;
        if (held != null && held.getItem() instanceof ItemExosuitController) {
            int control = ItemExosuitController.selectedControlSlot(held);
            source = ItemExosuitController.controlledArmor(mc.thePlayer.inventory.armorInventory, control);
            label(font, PsiGuiRender.controlName(control), edge, y + 1, 0xFFAABAD2, right);
            y += 12;
        } else if (!ISocketable.isSocketable(held)) {
            return;
        }
        ItemStack bullet = ISocketable.isSocketable(source) ? ISocketable.socketable(source).getSelectedBullet() : null;
        if (bullet == null) {
            label(font, I18n.format("psimisc.socket.empty"), edge, y + 3, 0xFFAABAD2, right);
            return;
        }
        PsiGuiRender.icon(mc, itemRenderer, bullet, right ? edge - 16 : edge, y);
        String name = font.trimStringToWidth(bullet.getDisplayName(), 110);
        label(font, name, edge + (right ? -19 : 19), y + 4, TEXT_COLOR, right);
    }

    private static int seconds(int ticks) {
        return (ticks - 1) / 20 + 1;
    }

    private static void label(FontRenderer font, String text, int edge, int y, int color, boolean right) {
        font.drawStringWithShadow(text, right ? edge - font.getStringWidth(text) : edge, y, color);
    }
}
