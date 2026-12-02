package vazkii.psi.client.gui;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import vazkii.psi.client.gui.EncyclopaediaPages.Page;

/**
 * Small native 1.7.10 guide viewer. Its content is keyed to the existing
 * psi.book.* language entries so translations from the modern book remain
 * reusable without a Patchouli dependency.
 */
public final class GuiEncyclopaedia extends GuiScreen {

    private static final ResourceLocation BOOK = new ResourceLocation("psi:textures/gui/book.png");
    static final int TEXTURE_WIDTH = 512;
    static final int TEXTURE_HEIGHT = 256;
    private static final int CLOSE = 0;
    private static final int PREVIOUS = 1;
    private static final int NEXT = 2;
    private final List<Page> pages = EncyclopaediaPages.ALL;
    private Layout layout;
    private int page;
    private int scroll;

    @Override
    public void initGui() {
        layout = new Layout(width, height);
        buttonList.clear();
        buttonList.add(new GuiButton(CLOSE, layout.doneX(), layout.doneY(), Layout.DONE_WIDTH, Layout.BUTTON_HEIGHT,
            I18n.format("gui.done")));
        buttonList.add(new GuiButton(PREVIOUS, layout.previousX(), layout.navigationY(), Layout.NAVIGATION_WIDTH,
            Layout.BUTTON_HEIGHT, "<"));
        buttonList.add(new GuiButton(NEXT, layout.nextX(), layout.navigationY(), Layout.NAVIGATION_WIDTH,
            Layout.BUTTON_HEIGHT, ">"));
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
        mc.getTextureManager().bindTexture(BOOK);
        GL11.glColor4f(1F, 1F, 1F, 1F);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        func_146110_a(layout.left, layout.top, 0F, 0F, Layout.BOOK_WIDTH, Layout.BOOK_HEIGHT, TEXTURE_WIDTH,
            TEXTURE_HEIGHT);
        Page current = pages.get(page);
        String title = EncyclopaediaMarkup.format(I18n.format(current.title), I18n::format);
        fontRendererObj.drawStringWithShadow(fontRendererObj.trimStringToWidth(title, Layout.TEXT_WIDTH - 1),
            layout.textX(), layout.titleY(), 0x3b2417);
        List<String> lines = new ArrayList<>();
        for (String key : current.body) {
            String text = EncyclopaediaMarkup.format(I18n.format(key), I18n::format);
            String formatting = "";
            for (String line : text.split("\n", -1)) {
                String formattedLine = formatting + line;
                if (line.isEmpty()) lines.add("");
                else lines.addAll(fontRendererObj.listFormattedStringToWidth(formattedLine, Layout.TEXT_WIDTH));
                formatting = EncyclopaediaMarkup.activeFormatting(formattedLine);
            }
            lines.add("");
        }
        int fontHeight = fontRendererObj.FONT_HEIGHT;
        int visibleLines = Layout.visibleLines(fontHeight);
        scroll = Layout.clampScroll(scroll, lines.size(), visibleLines);
        for (int row = 0; row < visibleLines && scroll + row < lines.size(); row++) {
            fontRendererObj.drawString(lines.get(scroll + row), layout.textX(), layout.bodyY(row, fontHeight),
                0x35291f);
        }
        String indicator = (page + 1) + " / " + pages.size();
        fontRendererObj.drawString(indicator, layout.centerX() - fontRendererObj.getStringWidth(indicator) / 2,
            layout.navigationY() + (Layout.BUTTON_HEIGHT - fontHeight) / 2, 0x5a4637);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    static final class Layout {

        static final int BOOK_WIDTH = 272;
        static final int BOOK_HEIGHT = 180;
        static final int INSET = 18;
        static final int TEXT_WIDTH = BOOK_WIDTH - 2 * INSET;
        static final int BUTTON_HEIGHT = 20;
        static final int NAVIGATION_WIDTH = 44;
        static final int DONE_WIDTH = 72;
        private static final int TITLE_TOP = 14;
        private static final int BODY_TOP = 31;
        private static final int NAVIGATION_TOP = 142;
        private static final int BODY_BOTTOM = NAVIGATION_TOP - 5;
        final int left;
        final int top;

        Layout(int width, int height) {
            left = (width - BOOK_WIDTH) / 2;
            top = (height - BOOK_HEIGHT) / 2 - 8;
        }

        int centerX() { return left + BOOK_WIDTH / 2; }
        int textX() { return left + INSET; }
        int titleY() { return top + TITLE_TOP; }
        int bodyY(int row, int fontHeight) { return top + BODY_TOP + row * (fontHeight + 1); }
        int navigationY() { return top + NAVIGATION_TOP; }
        int previousX() { return textX(); }
        int nextX() { return textX() + TEXT_WIDTH - NAVIGATION_WIDTH; }
        int doneX() { return centerX() - DONE_WIDTH / 2; }
        int doneY() { return top + BOOK_HEIGHT + 7; }

        static int visibleLines(int fontHeight) {
            return (BODY_BOTTOM - BODY_TOP + 1) / (fontHeight + 1);
        }

        static int clampScroll(int scroll, int lineCount, int visibleLines) {
            return Math.max(0, Math.min(scroll, lineCount - visibleLines));
        }
    }
}
