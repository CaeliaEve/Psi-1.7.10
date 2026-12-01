package vazkii.psi.client.gui;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.input.Mouse;

import vazkii.psi.client.gui.EncyclopaediaPages.Page;

/**
 * Small native 1.7.10 guide viewer. Its content is keyed to the existing
 * psi.book.* language entries so translations from the modern book remain
 * reusable without a Patchouli dependency.
 */
public final class GuiEncyclopaedia extends GuiScreen {

    private static final ResourceLocation BOOK = new ResourceLocation("psi:textures/gui/book.png");
    private static final int CLOSE = 0;
    private static final int PREVIOUS = 1;
    private static final int NEXT = 2;
    private final List<Page> pages = EncyclopaediaPages.ALL;
    private int page;
    private int scroll;

    @Override
    public void initGui() {
        buttonList.clear();
        buttonList.add(new GuiButton(CLOSE, width / 2 - 100, height / 2 + 88, 60, 20, I18n.format("gui.done")));
        buttonList.add(new GuiButton(PREVIOUS, width / 2 - 98, height / 2 + 64, 80, 20, "<"));
        buttonList.add(new GuiButton(NEXT, width / 2 + 18, height / 2 + 64, 80, 20, ">"));
        updateButtons();
    }

    private void updateButtons() {
        if (buttonList.size() < 3) return;
        buttonList.get(PREVIOUS).enabled = page > 0;
        buttonList.get(NEXT).enabled = page + 1 < pages.size();
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == CLOSE) {
            mc.displayGuiScreen(null);
        } else if (button.id == PREVIOUS && page > 0) {
            page--;
            scroll = 0;
        } else if (button.id == NEXT && page + 1 < pages.size()) {
            page++;
            scroll = 0;
        }
        updateButtons();
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) scroll = Math.max(0, scroll - (wheel > 0 ? 1 : -1));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        int left = (width - 256) / 2;
        int top = (height - 180) / 2 - 8;
        mc.getTextureManager().bindTexture(BOOK);
        drawTexturedModalRect(left, top, 0, 0, 256, 180);
        Page current = pages.get(page);
        String title = EncyclopaediaMarkup.format(I18n.format(current.title), I18n::format);
        fontRendererObj.drawStringWithShadow(title, left + 18, top + 12, 0x3b2417);
        List<String> lines = new ArrayList<String>();
        for (String key : current.body) {
            String text = EncyclopaediaMarkup.format(I18n.format(key), I18n::format);
            String formatting = "";
            for (String line : text.split("\n", -1)) {
                String formattedLine = formatting + line;
                if (line.isEmpty()) lines.add("");
                else lines.addAll(fontRendererObj.listFormattedStringToWidth(formattedLine, 212));
                formatting = EncyclopaediaMarkup.activeFormatting(formattedLine);
            }
            lines.add("");
        }
        int lineHeight = fontRendererObj.FONT_HEIGHT + 1;
        int visibleLines = (157 - 30) / lineHeight + 1;
        scroll = Math.min(scroll, Math.max(0, lines.size() - visibleLines));
        int y = top + 30 - scroll * lineHeight;
        for (String line : lines) {
            if (y >= top + 25 && y <= top + 157) fontRendererObj.drawString(line, left + 18, y, 0x35291f);
            y += lineHeight;
        }
        fontRendererObj.drawString((page + 1) + " / " + pages.size(), left + 112, top + 164, 0x5a4637);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
