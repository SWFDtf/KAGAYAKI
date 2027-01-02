package de.swfdtf.gpu;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.graphics.TextTagParser;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2756}: 2.500 verschiedene Kanji in einem Draw-Call, auch nachdem der Atlas gewachsen ist. */
class Chapter9GlyphBatchGpuTest {

    private static final int W = 1280;
    private static final int H = 720;

    private static byte[] corner(RenderPipeline2D pipeline, StyledTextLayout layout, int[] calls) {
        pipeline.beginFrame(W, H);
        pipeline.batch(() -> layout.render(pipeline, null, 0, 0, 0.0));
        if (calls != null) {
            calls[0] = pipeline.batchDrawCalls();
        }
        ByteBuffer buffer = MemoryUtil.memAlloc(64 * 24 * 4);
        try {
            GL11.glReadPixels(0, H - 24, 64, 24, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buffer);
            byte[] pixels = new byte[buffer.capacity()];
            buffer.get(pixels);
            return pixels;
        } finally {
            MemoryUtil.memFree(buffer);
            pipeline.endFrame();
        }
    }

    @Test
    void aHistoryWithThousandsOfKanjiNeedsOneOrTwoDrawCalls() {
        StringBuilder kanji = new StringBuilder();
        for (int i = 0; i < 2500; i++) {
            kanji.appendCodePoint(0x4E00 + i);
        }
        try (GlTestContext gl = GlTestContext.create(W, H);
                FontManager fonts = new FontManager()) {
            Path japanese = Path.of("/usr/share/fonts/opentype/ipafont-gothic/ipag.ttf");
            if (Files.isRegularFile(japanese)) {
                fonts.setDefaultFontPath(japanese.toString());
            }
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(W, H);
            StyledTextLayout early = StyledTextLayout.layout(TextTagParser.parse("一二"), fonts, 1200.0f, 20.0f, 1.2f,
                    "#ffffff", true);
            byte[] before = corner(pipeline, early, null);

            int[] calls = new int[1];
            StyledTextLayout history = StyledTextLayout.layout(TextTagParser.parse(kanji.toString()), fonts, 1200.0f,
                    20.0f, 1.2f, "#ffffff", true);
            corner(pipeline, history, calls);

            assertTrue(calls[0] >= 1 && calls[0] <= 2, calls[0] + " Draw-Calls");
            // Ein vor dem Wachsen des Atlas gebautes Layout zeigt noch dieselben Zeichen.
            assertArrayEquals(before, corner(pipeline, early, null));
            pipeline.dispose();
        }
    }
}
