package vazkii.psi.client.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.input.Mouse;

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
    private final List<Page> pages = new ArrayList<Page>();
    private int page;
    private int scroll;

    public GuiEncyclopaedia() {
        add("psi.book.name", "psi.book.landing_text");
        add("psi.book.entry.introduction", "psi.book.page.introduction.0", "psi.book.page.introduction.1");
        add("psi.book.entry.cadAssembler", "psi.book.page.cadAssembler.0", "psi.book.page.cadAssembler.3",
            "psi.book.page.cadAssembler.4");
        add("psi.book.entry.spellProgrammer", "psi.book.page.spellProgrammer.0");
        add("psi.book.entry.vectorPrimer", "psi.book.page.vectorPrimer.0", "psi.book.page.vectorPrimer.1",
            "psi.book.page.vectorPrimer.2", "psi.book.page.vectorPrimer.3");
        add("psi.book.entry.tutorial1", "psi.book.page.tutorial1.0", "psi.book.page.tutorial1.1",
            "psi.book.page.tutorial1.2", "psi.book.page.tutorial1.3");
        add("psi.book.entry.tutorial2", "psi.book.page.tutorial2.0", "psi.book.page.tutorial2.1",
            "psi.book.page.tutorial2.2");
        add("psi.book.entry.tutorial3", "psi.book.page.tutorial3.0", "psi.book.page.tutorial3.1",
            "psi.book.page.tutorial3.2", "psi.book.page.tutorial3.3");
        add("psi.book.category.components", "psi.book.category.components.desc");
        add("psi.book.entry.assembly", "psi.book.page.assembly.0", "psi.book.page.assembly.1");
        add("psi.book.entry.core", "psi.book.page.core.0", "psi.book.page.core.1");
        add("psi.book.entry.socket", "psi.book.page.socket.0", "psi.book.page.socket.1");
        add("psi.book.entry.basicBullet", "psi.book.page.basicBullet.0", "psi.book.page.basicBullet.1");
        add("psi.book.entry.vectorRuler", "psi.book.page.vectorRuler.0", "psi.book.page.vectorRuler.1");
        add("psi.book.entry.tools", "psi.book.page.tools.0", "psi.book.page.tools.1");
        add("psi.book.entry.blockworks", "psi.book.page.blockworks.0", "psi.book.page.blockworks.1");
    }

    private void add(String title, String... body) {
        pages.add(new Page(title, body));
    }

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
        String title = I18n.format(current.title);
        fontRendererObj.drawStringWithShadow(title, left + 18, top + 12, 0x3b2417);
        List<String> lines = new ArrayList<String>();
        for (String key : current.body) {
            String text = I18n.format(key);
            lines.addAll(fontRendererObj.listFormattedStringToWidth(text, 212));
            lines.add("");
        }
        int y = top + 30 - scroll * (fontRendererObj.FONT_HEIGHT + 1);
        for (String line : lines) {
            if (y >= top + 25 && y <= top + 157) fontRendererObj.drawString(line, left + 18, y, 0x35291f);
            y += fontRendererObj.FONT_HEIGHT + 1;
        }
        fontRendererObj.drawString((page + 1) + " / " + pages.size(), left + 112, top + 164, 0x5a4637);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private static final class Page {
        private final String title;
        private final List<String> body;

        private Page(String title, String... body) {
            this.title = title;
            this.body = Arrays.asList(body);
        }
    }
}
