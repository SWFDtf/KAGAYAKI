package de.swfdtf.gpu;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.graphics.TextStylePreset;
import de.swfdtf.graphics.TextTagParser;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/** {@code #2781}: Einblende-Effekte laufen im vorhandenen Glyph-Batch ohne zusätzliche Draw-Calls. */
class Chapter9RevealGpuTest {

    private static final int W = 320;
    private static final int H = 120;

    private record Result(int calls, long pixels) {
    }

    private static Result draw(RenderPipeline2D pipeline, StyledTextLayout layout) {
        pipeline.beginFrame(W, H);
        pipeline.batch(() -> layout.render(pipeline, null, 40, 40, 0.0));
        int calls = pipeline.batchDrawCalls();
        ByteBuffer buffer = MemoryUtil.memAlloc(W * H * 4);
        try {
            GL11.glReadPixels(0, 0, W, H, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buffer);
            long hash = 0;
            for (int i = 0; i < buffer.capacity(); i++) {
                hash = hash * 31 + buffer.get(i);
            }
            return new Result(calls, hash);
        } finally {
            MemoryUtil.memFree(buffer);
            pipeline.endFrame();
        }
    }

    @Test
    void revealEffectsAddNoDrawCalls() {
        try (GlTestContext gl = GlTestContext.create(W, H);
                FontManager fonts = new FontManager()) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(W, H);
            StyledTextLayout layout = StyledTextLayout.layout(TextTagParser.parse("Tinte und Funken"), fonts, 300.0f,
                    28.0f, 1.2f, "#ffffff", true);
            Result plain = draw(pipeline, layout);
            for (StyledTextLayout.RevealEffect effect : StyledTextLayout.RevealEffect.values()) {
                if (effect != StyledTextLayout.RevealEffect.NONE) {
                    Result revealing = draw(pipeline, layout.setReveal(effect, index -> 0.4));
                    assertEquals(plain.calls(), revealing.calls(), effect.name());
                    assertNotEquals(plain.pixels(), revealing.pixels(), effect.name());
                }
            }
            pipeline.dispose();
        }
    }

    @Test
    void aTextStyleWithInnerGlowChangesThePixelsWithoutNewShaders() {
        try (GlTestContext gl = GlTestContext.create(W, H);
                FontManager fonts = new FontManager()) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(W, H);
            StyledTextLayout layout = StyledTextLayout.layout(TextTagParser.parse("Glanz"), fonts, 300.0f, 48.0f, 1.2f,
                    "#ffffff", true);
            Result plain = draw(pipeline, layout);
            TextStylePreset style = TextStylePreset.fromConfig(Map.of("textstyle.a.glow", "3 #ff0000"), "a")
                    .orElseThrow();
            assertNotEquals(plain.pixels(), draw(pipeline, layout.setStylePreset(style)).pixels());
            assertEquals(GL11.GL_NO_ERROR, GL11.glGetError());
            pipeline.dispose();
        }
    }

    /** Deckung je Bildzeile mit Tinte, Median: die Dicke eines senkrechten Strichs. */
    private static float stem(RenderPipeline2D pipeline, FontManager fonts, String text) {
        StyledTextLayout layout = StyledTextLayout.layout(TextTagParser.parse(text), fonts, 300.0f, 64.0f, 1.2f,
                "#ffffff", true);
        layout.setDropShadow(0.0f, 0.0f, null);
        pipeline.beginFrame(W, H);
        pipeline.batch(() -> layout.render(pipeline, null, 40, 20, 0.0));
        ByteBuffer buffer = MemoryUtil.memAlloc(W * H * 4);
        try {
            GL11.glReadPixels(0, 0, W, H, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buffer);
            int background = buffer.get(0) & 0xFF;
            List<Float> rows = new ArrayList<>();
            for (int y = 0; y < H; y++) {
                float sum = 0.0f;
                for (int x = 0; x < W; x++) {
                    sum += Math.max(0, (buffer.get((y * W + x) * 4) & 0xFF) - background) / (255.0f - background);
                }
                if (sum > 1.0f) {
                    rows.add(sum);
                }
            }
            Collections.sort(rows);
            return rows.get(rows.size() / 2);
        } finally {
            MemoryUtil.memFree(buffer);
            pipeline.endFrame();
        }
    }

    @Test
    void syntheticSmallCapsKeepTheStrokeWidthOfCapitals() {
        try (GlTestContext gl = GlTestContext.create(W, H);
                FontManager fonts = new FontManager()) {
            fonts.setDefaultFontPath(Path.of("src/test/resources/fonts/arabic/Cairo.ttf").toAbsolutePath().toString());
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(W, H);
            float capital = stem(pipeline, fonts, "I");
            float small = stem(pipeline, fonts, "{sc}i{/sc}");
            assertEquals(capital, small, capital * 0.07f, "Strichdicke " + capital + " / " + small);
            pipeline.dispose();
        }
    }
}
