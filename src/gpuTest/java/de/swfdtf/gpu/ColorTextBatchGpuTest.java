package de.swfdtf.gpu;

import de.swfdtf.graphics.ColorGlyphDecoder;
import de.swfdtf.graphics.ColorTextBatch;
import de.swfdtf.graphics.FontCascadeResolver;
import de.swfdtf.graphics.GlyphAtlas;
import de.swfdtf.graphics.GlyphAtlasGlStorage;
import de.swfdtf.graphics.OpenTypeFontFile;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #2651} auf echter GPU: Normaltext und farbige Emoji (COLRv0, CBDT, sbix) liegen im selben
 * {@code RGBA8}-Atlas und werden mit <b>einem</b> instanzierten Draw-Call je Atlas-Seite gezeichnet (Kriterium:
 * höchstens 2 Draw-Calls je Dialogbox). Die Pixel werden aus einem echten Framebuffer zurückgelesen; auf weißem
 * und schwarzem Grund (auch bei 1,7-facher bilinearer Vergrößerung) darf kein Rand von der Linie
 * Hintergrund→Glyphenfarbe abweichen (keine Alpha-Halos).
 */
class ColorTextBatchGpuTest {

    private static final int W = 320;
    private static final int H = 96;

    private record Target(int fbo, int texture) {
    }

    private static Target createTarget() {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, W, H, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE,
                (ByteBuffer) null);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        int fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, tex, 0);
        assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE, GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));
        GL11.glViewport(0, 0, W, H);
        return new Target(fbo, tex);
    }

    private static void clear(float v) {
        GL11.glClearColor(v, v, v, 1f);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
    }

    /** Liest das Ziel zeilenweise von oben nach unten als RGBA zurück. */
    private static int[][] readBack() {
        ByteBuffer buf = MemoryUtil.memAlloc(W * H * 4);
        try {
            GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
            GL11.glReadPixels(0, 0, W, H, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buf);
            int[][] rows = new int[H][W * 4];
            for (int y = 0; y < H; y++) {
                for (int x = 0; x < W * 4; x++) {
                    rows[y][x] = buf.get(((H - 1 - y) * W) * 4 + x) & 0xFF;
                }
            }
            return rows;
        } finally {
            MemoryUtil.memFree(buf);
        }
    }

    private static GlyphAtlas newAtlas(GlyphAtlasGlStorage storage) {
        return new GlyphAtlas(storage, GlyphAtlas.Format.RGBA8, 1024, 64L * 1024 * 1024);
    }

    private static FontCascadeResolver chain() {
        OpenTypeFontFile text = ColorFontFixture.textFont();
        return new FontCascadeResolver(List.of(
                FontCascadeResolver.FontSlot.of(FontCascadeResolver.Role.PRIMARY, "text", text),
                FontCascadeResolver.FontSlot.of(FontCascadeResolver.Role.EMOJI, "colr", ColorFontFixture.colrV0Font()),
                FontCascadeResolver.FontSlot.of(FontCascadeResolver.Role.EMOJI, "cbdt", ColorFontFixture.cbdtFont()),
                FontCascadeResolver.FontSlot.of(FontCascadeResolver.Role.EMOJI, "sbix", ColorFontFixture.sbixFont())));
    }

    @Test
    void dialogWithTextAndColorEmojiNeedsAtMostTwoDrawCalls() {
        try (GlTestContext gl = GlTestContext.create(W, H)) {
            Target target = createTarget();
            GlyphAtlasGlStorage storage = new GlyphAtlasGlStorage();
            try (GlyphAtlas atlas = newAtlas(storage); ColorTextBatch batch = new ColorTextBatch(atlas, 256)) {
                FontCascadeResolver resolver = chain();
                String dialog = "Hi H! 🔥😀😁 Hi";
                FontCascadeResolver.Layout layout = resolver.layout(dialog, 40f);
                assertTrue(!layout.hasMissingGlyphs());
                clear(1f);
                batch.begin();
                batch.addLayout(layout, resolver, 8f, 64f, 40f, new float[] {0f, 0f, 0f, 1f});
                int glyphsDrawn = batch.pendingGlyphs();
                int calls = batch.flush(W, H);
                gl.assertNoGlError();
                assertEquals(calls, batch.lastDrawCalls());
                assertTrue(calls >= 1 && calls <= 2, "Draw-Calls: " + calls);
                assertEquals(1, calls, "ein Atlas-Seite -> ein Draw-Call");
                // Leerzeichen erzeugen keine Quads: 2+1+1+1 (Hi H!) + 3 Emoji + 2 (Hi) - Leerzeichen.
                assertEquals(2 + 2 + 3 + 2, glyphsDrawn);
                int[][] img = readBack();
                int dark = 0;
                int red = 0;
                for (int y = 0; y < H; y++) {
                    for (int x = 0; x < W; x++) {
                        int r = img[y][x * 4];
                        int g = img[y][x * 4 + 1];
                        int b = img[y][x * 4 + 2];
                        if (r < 64 && g < 64 && b < 64) {
                            dark++;
                        }
                        if (r > 200 && g < 60 && b < 60) {
                            red++;
                        }
                    }
                }
                assertTrue(dark > 400, "Normaltext gezeichnet: " + dark);
                assertTrue(red > 400, "Farb-Emoji gezeichnet: " + red);
                assertEquals(1, batch.bufferAllocations());
                System.out.printf("#2651 Draw-Calls=%d, Glyphen=%d, Text-Pixel=%d, Emoji-Pixel=%d%n", calls,
                        glyphsDrawn, dark, red);
            } finally {
                GL30.glDeleteFramebuffers(target.fbo());
                GL11.glDeleteTextures(target.texture());
            }
        }
    }

    @Test
    void colorGlyphsShowNoAlphaHalosOnWhiteAndBlackBackgrounds() {
        for (float scale : new float[] {1f, 1.7f}) {
            for (int background = 0; background <= 1; background++) {
                try (GlTestContext gl = GlTestContext.create(W, H)) {
                    Target target = createTarget();
                    GlyphAtlasGlStorage storage = new GlyphAtlasGlStorage();
                    try (GlyphAtlas atlas = newAtlas(storage);
                         ColorTextBatch batch = new ColorTextBatch(atlas, 16)) {
                        FontCascadeResolver resolver = chain();
                        // Nur die rein roten Scheiben (CBDT und sbix); die Flamme hat einen gelben Kern.
                        FontCascadeResolver.Layout layout = resolver.layout("😀😁", 40f);
                        clear(background);
                        batch.begin();
                        float[] white = {1f, 1f, 1f, 1f};
                        // Bilineare Skalierung über die Zielgröße des Quads: Layout-Glyphen einzeln mit Faktor.
                        float pen = 10f;
                        for (FontCascadeResolver.PositionedGlyph g : layout.glyphs()) {
                            FontCascadeResolver.FontSlot slot = resolver.chain().get(g.slotIndex());
                            ColorGlyphDecoder.ColorBitmap bitmap = ColorGlyphDecoder.of(slot.font())
                                    .render(g.glyphId(), 40f);
                            long key = 900L + g.slotIndex();
                            GlyphAtlas.GlyphRegion region = atlas.put(key, bitmap.width(), bitmap.height(),
                                    bitmap.rgba());
                            batch.addColor(region, pen + bitmap.left() * scale, 70f - bitmap.top() * scale,
                                    bitmap.drawWidth() * scale, bitmap.drawHeight() * scale, 1f);
                            pen += 60f * scale;
                        }
                        assertTrue(batch.flush(W, H) <= 2);
                        gl.assertNoGlError();
                        int[][] img = readBack();
                        int edge = 0;
                        int solid = 0;
                        for (int y = 0; y < H; y++) {
                            for (int x = 0; x < W; x++) {
                                int r = img[y][x * 4];
                                int g = img[y][x * 4 + 1];
                                int b = img[y][x * 4 + 2];
                                if (background == 1) {
                                    // Weißer Grund: Pixel liegen auf der Linie Weiß -> Rot (R = 255, G = B).
                                    assertTrue(r >= 253 && Math.abs(g - b) <= 2,
                                            "Halo auf Weiß bei " + x + "," + y + ": " + r + "," + g + "," + b);
                                    if (g > 20 && g < 235) {
                                        edge++;
                                    }
                                    if (g < 20) {
                                        solid++;
                                    }
                                } else {
                                    // Schwarzer Grund: Pixel liegen auf der Linie Schwarz -> Rot (G = B = 0).
                                    assertTrue(g <= 2 && b <= 2,
                                            "Halo auf Schwarz bei " + x + "," + y + ": " + r + "," + g + "," + b);
                                    if (r > 20 && r < 235) {
                                        edge++;
                                    }
                                    if (r > 235) {
                                        solid++;
                                    }
                                }
                            }
                        }
                        assertTrue(edge > 20, "Antialiasing-Randpixel müssen vorkommen: " + edge);
                        assertTrue(solid > 500, "deckende Glyphenpixel: " + solid);
                    } finally {
                        GL30.glDeleteFramebuffers(target.fbo());
                        GL11.glDeleteTextures(target.texture());
                    }
                }
            }
        }
    }
}
