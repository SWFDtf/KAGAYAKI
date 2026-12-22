package de.swfdtf.web.render;

import de.swfdtf.core.RenderCommandBuffer;

/**
 * Testseite zu {@code #5464}: im 16:9-Ausschnitt ein weißes Quadrat (halbe Höhe) und 32 Streifen von je einem
 * Gerätepixel.
 */
public final class CanvasTestPage {

    private CanvasTestPage() {
    }

    /**
     * Legt das Canvas an.
     *
     * @param args unbenutzt
     */
    public static void main(String[] args) {
        new CanvasSurface("stage", CanvasTestPage::paint);
    }

    private static void paint(RenderCommandBuffer commands, int width, int height) {
        int boxWidth = Math.min(width, height * 16 / 9);
        int boxHeight = Math.min(height, width * 9 / 16);
        commands.clear(0, 0, 0, 1);
        commands.viewport((width - boxWidth) / 2, (height - boxHeight) / 2, boxWidth, boxHeight);
        int side = boxHeight / 2;
        rect(commands, boxWidth, boxHeight, boxWidth / 2 - side / 2, boxHeight / 4, side, side);
        for (int i = 0; i < 32; i++) {
            rect(commands, boxWidth, boxHeight, 8 + 2 * i, 8, 1, 16);
        }
    }

    // Weißes Rechteck in Pixeln relativ zum Viewport.
    private static void rect(RenderCommandBuffer commands, int boxWidth, int boxHeight, int x, int y, int width,
                             int height) {
        float left = 2.0f * x / boxWidth - 1;
        float right = 2.0f * (x + width) / boxWidth - 1;
        float bottom = 2.0f * y / boxHeight - 1;
        float top = 2.0f * (y + height) / boxHeight - 1;
        commands.drawTriangles(
                left, bottom, 1, 1, 1, 1, right, bottom, 1, 1, 1, 1, right, top, 1, 1, 1, 1,
                left, bottom, 1, 1, 1, 1, right, top, 1, 1, 1, 1, left, top, 1, 1, 1, 1);
    }
}
