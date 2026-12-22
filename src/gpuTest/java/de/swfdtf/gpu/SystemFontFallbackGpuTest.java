package de.swfdtf.gpu;

import de.swfdtf.core.SystemGlyphSource;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.platform.SystemFontLocator;
import de.swfdtf.ui.TextWidget;
import org.junit.jupiter.api.Test;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** {@code #5503}: CJK-Glyphe in einer Projektschrift ohne CJK wird mit der Systemschrift statt Tofu gezeichnet. */
class SystemFontFallbackGpuTest {

    private static final Path ARIAL = Path.of("/System/Library/Fonts/Supplemental/Arial.ttf");
    private static final int SIZE = 128;

    @Test
    void cjkGlyphIsDrawnFromSystemFontInsteadOfTofu() throws IOException {
        assumeTrue(Files.isRegularFile(ARIAL), "macOS mit Arial nötig");
        try (GlTestContext gl = GlTestContext.create(SIZE, SIZE)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(SIZE, SIZE);
            try {
                SystemGlyphSource.install(null);
                int[] tofu = ink(pipeline, ARIAL);
                SystemFontLocator locator = SystemFontLocator.install();
                int[] fallback = ink(pipeline, ARIAL);
                int[] reference = ink(pipeline, locator.fontFor('漢').orElseThrow());

                assertTrue(fallback.length > 100, "Glyphe sichtbar");
                assertFalse(Arrays.equals(tofu, fallback), "Ergebnis unterscheidet sich von Tofu");
                assertArrayEquals(reference, fallback, "Pixel entsprechen der Glyphe der Systemschrift");
                gl.assertNoGlError();
            } finally {
                SystemGlyphSource.install(null);
                pipeline.dispose();
            }
        }
    }

    /** Zeichnet 漢 und liefert Breite gefolgt von den Rotwerten im Umrissrechteck der gesetzten Pixel. */
    private static int[] ink(RenderPipeline2D pipeline, Path projectFont) throws IOException {
        try (FontManager fonts = new FontManager(null, true)) {
            fonts.registerFont("project.ttf", projectFont);
            fonts.setDefaultFontPath("project.ttf");
            TextWidget text = new TextWidget("漢");
            text.setFontSize(64.0f).setColorHex("#ffffff");
            text.setPreferredWidth(SIZE).setPreferredHeight(SIZE);
            pipeline.beginFrame(SIZE, SIZE);
            text.render(pipeline, fonts, null, 0.0);
            pipeline.endFrame();
            ByteBuffer rgba = BufferUtils.createByteBuffer(SIZE * SIZE * 4);
            GL11.glReadPixels(0, 0, SIZE, SIZE, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, rgba);
            return crop(rgba);
        }
    }

    private static int[] crop(ByteBuffer rgba) {
        int background = rgba.get(0) & 255;
        int minX = SIZE;
        int minY = SIZE;
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if ((rgba.get((y * SIZE + x) * 4) & 255) != background) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < 0) {
            return new int[0];
        }
        int width = maxX - minX + 1;
        int[] out = new int[1 + width * (maxY - minY + 1)];
        out[0] = width;
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                out[1 + (y - minY) * width + x - minX] = rgba.get((y * SIZE + x) * 4) & 255;
            }
        }
        return out;
    }
}
