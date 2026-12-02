package vazkii.psi.client.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.InputStream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import vazkii.psi.client.gui.GuiEncyclopaedia.Layout;

class GuiEncyclopaediaLayoutTest {

    @Test
    void tabletDrawsOnlyTheActualFrameOfTheAtlas() throws Exception {
        try (InputStream input = getClass().getResourceAsStream("/assets/psi/textures/gui/book.png")) {
            assertNotNull(input);
            BufferedImage atlas = ImageIO.read(input);
            assertEquals(512, atlas.getWidth());
            assertEquals(256, atlas.getHeight());
            assertEquals(atlas.getWidth(), GuiEncyclopaedia.TEXTURE_WIDTH);
            assertEquals(atlas.getHeight(), GuiEncyclopaedia.TEXTURE_HEIGHT);
            assertEquals(272, Layout.BOOK_WIDTH);
            assertEquals(180, Layout.BOOK_HEIGHT);
            assertEquals(0, atlas.getRGB(0, 0) >>> 24, "Rounded corner");
            assertEquals(255, atlas.getRGB(Layout.BOOK_WIDTH / 2, Layout.BOOK_HEIGHT - 1) >>> 24, "Bottom bezel");

            Layout layout = new Layout(Layout.BOOK_WIDTH, Layout.BOOK_HEIGHT + 16);
            int bottom = layout.navigationY() + Layout.BUTTON_HEIGHT;
            // Verify the entire area used by text and controls against the source pixels.
            for (int y = layout.titleY(); y < bottom; y++) {
                for (int x = layout.textX(); x < layout.textX() + Layout.TEXT_WIDTH; x++) {
                    int pixel = atlas.getRGB(x, y);
                    int red = (pixel >>> 16) & 255;
                    int blue = pixel & 255;
                    assertTrue((pixel >>> 24) == 255 && blue > 165 && blue > red,
                        "Content touches bezel at " + x + "," + y);
                }
            }
        }
    }

    @Test
    void contentAndFooterStayClearAtSmallAndLargeGuiScales() {
        for (int[] size : new int[][] { { 320, 240 }, { 427, 241 }, { 854, 480 }, { 1920, 1080 } }) {
            int width = size[0];
            int height = size[1];
            Layout layout = new Layout(width, height);
            assertEquals(width / 2, layout.centerX());
            assertTrue(layout.left > 0 && layout.left + Layout.BOOK_WIDTH < width);
            assertTrue(layout.top > 0 && layout.titleY() > layout.top);
            assertTrue(layout.textX() > layout.left && layout.textX() + Layout.TEXT_WIDTH < layout.left + Layout.BOOK_WIDTH);
            assertEquals(layout.centerX() * 2, layout.previousX() + Layout.NAVIGATION_WIDTH + layout.nextX());
            assertEquals(layout.centerX(), layout.doneX() + Layout.DONE_WIDTH / 2);
            assertTrue(layout.doneY() > layout.top + Layout.BOOK_HEIGHT);
            assertTrue(layout.doneY() + Layout.BUTTON_HEIGHT <= height);
            assertTrue(layout.navigationY() + Layout.BUTTON_HEIGHT < layout.top + Layout.BOOK_HEIGHT);
            assertTrue(layout.previousX() + Layout.NAVIGATION_WIDTH < layout.centerX() - 30);
            assertTrue(layout.nextX() > layout.centerX() + 30);
            for (int fontHeight : new int[] { 8, 9, 12 }) {
                int lines = Layout.visibleLines(fontHeight);
                assertTrue(lines > 0);
                assertTrue(layout.titleY() + fontHeight + 1 < layout.bodyY(0, fontHeight));
                assertTrue(layout.bodyY(lines - 1, fontHeight) + fontHeight <= layout.navigationY() - 5);
                assertTrue(layout.bodyY(lines, fontHeight) + fontHeight > layout.navigationY() - 5);
            }
        }
    }

    @Test
    void scrollingStopsWithTheLastLineOnScreenAndClampsShortPages() {
        int visible = Layout.visibleLines(9);
        assertEquals(0, Layout.clampScroll(-40, 50, visible));
        assertEquals(0, Layout.clampScroll(40, 0, visible));
        assertEquals(0, Layout.clampScroll(40, visible, visible));
        assertEquals(3, Layout.clampScroll(3, 50, visible));
        assertEquals(49, Layout.clampScroll(100, 50, visible) + visible - 1);
    }
}
