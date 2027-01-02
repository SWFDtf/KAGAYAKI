package de.swfdtf.gpu;

import de.swfdtf.graphics.ColorTextBatch;
import de.swfdtf.graphics.FontCascadeResolver;
import de.swfdtf.graphics.GlyphAtlas;
import de.swfdtf.graphics.GlyphAtlasGlStorage;
import de.swfdtf.graphics.OpenTypeFontFile;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2714}: ein tibetischer Dreifach-Stapel wird ganz innerhalb der Zeile gezeichnet. */
class Chapter9TibetanGpuTest {

    private static final int W = 128;
    private static final int H = 192;
    private static final float SIZE = 48f;

    @Test
    void tripleStackIsDrawnInsideTheLine() throws IOException {
        OpenTypeFontFile font = OpenTypeFontFile.parse(
                Files.readAllBytes(Path.of("src/test/resources/fonts/intl/NotoSerifTibetan.ttf")));
        try (GlTestContext gl = GlTestContext.create(W, H)) {
            // Ohne eigenes Ziel: das Fenster des Testkontexts genügt.
            GL11.glViewport(0, 0, W, H);
            try (GlyphAtlas atlas = new GlyphAtlas(new GlyphAtlasGlStorage(), GlyphAtlas.Format.RGBA8, 512,
                    16L * 1024 * 1024); ColorTextBatch batch = new ColorTextBatch(atlas, 16)) {
                FontCascadeResolver resolver = new FontCascadeResolver(List.of(
                        FontCascadeResolver.FontSlot.of(FontCascadeResolver.Role.PRIMARY, "tibt", font)));
                FontCascadeResolver.Layout layout = resolver.layout("སྒྲ", SIZE);
                float baseline = 64f;
                float top = baseline - Math.abs(layout.ascent());
                float bottom = baseline + Math.abs(layout.descent());
                assertTrue(bottom < H, "Zeile passt ins Ziel: " + bottom);
                GL11.glClearColor(1f, 1f, 1f, 1f);
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                batch.begin();
                batch.addLayout(layout, resolver, 16f, baseline, SIZE, new float[] {0f, 0f, 0f, 1f});
                batch.flush(W, H);
                gl.assertNoGlError();
                ByteBuffer pixels = MemoryUtil.memAlloc(W * H * 4);
                try {
                    GL11.glReadPixels(0, 0, W, H, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
                    int first = H;
                    int last = -1;
                    for (int y = 0; y < H; y++) {
                        for (int x = 0; x < W; x++) {
                            // GL liest von unten nach oben.
                            if ((pixels.get(((H - 1 - y) * W + x) * 4) & 0xFF) < 128) {
                                first = Math.min(first, y);
                                last = y;
                            }
                        }
                    }
                    assertEquals(1, layout.glyphs().size(), "ein Stapel, eine Glyphe");
                    assertTrue(first >= Math.floor(top) && last <= Math.ceil(bottom),
                            first + ".." + last + " in " + top + ".." + bottom);
                    assertTrue(last - first > SIZE * 0.8f, "alle drei Stufen sichtbar: " + (last - first));
                } finally {
                    MemoryUtil.memFree(pixels);
                }
            }
        }
    }
}
