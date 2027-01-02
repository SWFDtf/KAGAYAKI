package de.swfdtf.gpu;

import de.swfdtf.graphics.ColorTextBatch;
import de.swfdtf.graphics.FontCascadeResolver;
import de.swfdtf.graphics.GlyphAtlas;
import de.swfdtf.graphics.GlyphAtlasGlStorage;
import de.swfdtf.ui.ThemePalette;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

/** {@code #2778}: der Theme-Wechsel schaltet die {@code CPAL}-Palette im selben Text-Shader um. */
class Chapter9CpalThemeGpuTest {

    private static final int SIZE = 96;

    /** RGB in der Mitte der Scheibe außerhalb des Kerns und in der Mitte des Kerns. */
    private static int[] draw(ColorTextBatch batch, FontCascadeResolver resolver, ThemePalette.ThemeVariant theme) {
        FontCascadeResolver.Layout layout = resolver.layout("🔥", 80f);
        GL11.glClearColor(1f, 1f, 1f, 1f);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        batch.selectPalette(theme.colorFontPalette());
        batch.begin();
        batch.addLayout(layout, resolver, 8f, 80f, 80f, new float[] {0f, 0f, 0f, 1f});
        batch.flush(SIZE, SIZE);
        ByteBuffer pixel = MemoryUtil.memAlloc(4);
        try {
            int[] result = new int[6];
            // Mittelpunkt des Glyphs: 400 von 1000 Einheiten über der Grundlinie, Kernradius 220.
            int[] xs = {48, 48};
            int[] ys = {80 - 32 - 28, 80 - 32};
            for (int i = 0; i < 2; i++) {
                GL11.glReadPixels(xs[i], SIZE - 1 - ys[i], 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixel);
                for (int channel = 0; channel < 3; channel++) {
                    result[i * 3 + channel] = pixel.get(channel) & 0xFF;
                }
            }
            return result;
        } finally {
            MemoryUtil.memFree(pixel);
        }
    }

    @Test
    void themeChangeSwitchesThePalette() {
        try (GlTestContext gl = GlTestContext.create(SIZE, SIZE)) {
            GL11.glViewport(0, 0, SIZE, SIZE);
            try (GlyphAtlas atlas = new GlyphAtlas(new GlyphAtlasGlStorage(), GlyphAtlas.Format.RGBA8, 512,
                    16L * 1024 * 1024); ColorTextBatch batch = new ColorTextBatch(atlas, 16)) {
                FontCascadeResolver resolver = new FontCascadeResolver(List.of(FontCascadeResolver.FontSlot.of(
                        FontCascadeResolver.Role.EMOJI, "themed", ColorFontFixture.themedColorFont())));
                int[] light = draw(batch, resolver, ThemePalette.ThemeVariant.DAYLIGHT);
                int[] dark = draw(batch, resolver, ThemePalette.ThemeVariant.DARK_SLATE);
                int[] again = draw(batch, resolver, ThemePalette.ThemeVariant.DAYLIGHT);
                gl.assertNoGlError();
                assertArrayEquals(new int[] {255, 0, 0, 255, 255, 0}, light);
                assertArrayEquals(new int[] {0, 0, 255, 0, 255, 0}, dark);
                assertArrayEquals(light, again);
            }
        }
    }
}
