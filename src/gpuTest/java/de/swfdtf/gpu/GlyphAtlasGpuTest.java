package de.swfdtf.gpu;

import de.swfdtf.graphics.GlyphAtlas;
import de.swfdtf.graphics.GlyphAtlasGlStorage;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #2647} auf echter GPU: 15.000 wechselnde CJK-Zeichen laufen durch einen {@link GlyphAtlas} mit echten
 * {@code GL_TEXTURE_2D}-Seiten (2048×2048, {@code R8} und {@code RGBA8}). Der GPU-Texturspeicher wird nicht aus
 * dem Atlas übernommen, sondern über {@code glGetTexLevelParameteri} je lebender Seite nachgerechnet und muss
 * strikt unter 64 MiB bleiben; zusätzlich wird ein Seiten-Readback mit den abgelegten Glyphen verglichen.
 */
class GlyphAtlasGpuTest {

    private static final long BUDGET = 64L * 1024 * 1024;
    private static final int PAGE = 2048;

    private static byte[] pattern(long key, int bytes) {
        byte[] data = new byte[bytes];
        for (int i = 0; i < bytes; i++) {
            data[i] = (byte) (key * 31 + i * 7);
        }
        return data;
    }

    private static long measuredGpuBytes(Set<Integer> pages) {
        long total = 0;
        for (int tex : pages) {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
            int w = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
            int h = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
            int fmt = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_INTERNAL_FORMAT);
            total += (long) w * h * (fmt == GL30.GL_R8 ? 1 : 4);
        }
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        return total;
    }

    private void run(GlyphAtlas.Format format, int glyphSize) {
        int bpp = format.bytesPerPixel();
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            GlyphAtlasGlStorage storage = new GlyphAtlasGlStorage();
            long peakMeasured = 0;
            Random random = new Random(26470);
            try (GlyphAtlas atlas = new GlyphAtlas(storage, format, PAGE, BUDGET)) {
                int total = 15_000;
                int sceneSize = 700;
                for (int scene = 0; scene * sceneSize < total; scene++) {
                    Set<Integer> pages = new HashSet<>();
                    for (int i = scene * sceneSize; i < Math.min(total, (scene + 1) * sceneSize); i++) {
                        long key = 0x4E00L + i;
                        int w = glyphSize - random.nextInt(4);
                        int h = glyphSize - random.nextInt(4);
                        GlyphAtlas.GlyphRegion r = atlas.get(key);
                        if (r == null) {
                            r = atlas.put(key, w, h, pattern(key, w * h * bpp));
                        }
                        pages.add(r.page());
                    }
                    atlas.compact();
                    pages.clear();
                    for (long key = 0x4E00L; key < 0x4E00L + total; key += 5) {
                        GlyphAtlas.GlyphRegion r = atlas.get(key);
                        if (r != null) {
                            pages.add(r.page());
                        }
                    }
                    assertEquals(atlas.pageCount(), storage.livePages());
                    peakMeasured = Math.max(peakMeasured, measuredGpuBytes(pages));
                    assertTrue(atlas.allocatedBytes() < BUDGET);
                }
                gl.assertNoGlError();
                assertTrue(atlas.evictions() > 0, "Budget muss Druck erzeugen");
                assertTrue(peakMeasured < BUDGET, "gemessener GPU-Speicher " + peakMeasured);

                // Readback der letzten Glyphen aus der echten Textur.
                int verified = 0;
                for (long key = 0x4E00L + total - 1; key >= 0x4E00L && verified < 25; key--) {
                    GlyphAtlas.GlyphRegion r = atlas.get(key);
                    if (r == null) {
                        continue;
                    }
                    ByteBuffer back = MemoryUtil.memAlloc(PAGE * PAGE * bpp);
                    try {
                        GL11.glBindTexture(GL11.GL_TEXTURE_2D, r.page());
                        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
                        GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0,
                                format == GlyphAtlas.Format.R8 ? GL11.GL_RED : GL11.GL_RGBA,
                                GL11.GL_UNSIGNED_BYTE, back);
                        byte[] expected = pattern(key, r.width() * r.height() * bpp);
                        for (int row = 0; row < r.height(); row++) {
                            for (int col = 0; col < r.width() * bpp; col++) {
                                int actual = back.get(((r.y() + row) * PAGE + r.x()) * bpp + col);
                                assertEquals(expected[row * r.width() * bpp + col], (byte) actual,
                                        "Glyphe " + key + " Zeile " + row);
                            }
                        }
                    } finally {
                        MemoryUtil.memFree(back);
                        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
                    }
                    verified++;
                }
                assertEquals(25, verified);
                System.out.printf("#2647 %s: Seiten=%d, gemessen(Peak)=%.1f MiB, Verdrängungen=%d, "
                                + "Peak(Atlas)=%.1f MiB%n", format, atlas.pageCount(), peakMeasured / 1048576.0,
                        atlas.evictions(), atlas.peakAllocatedBytes() / 1048576.0);
            }
            assertEquals(0, storage.livePages(), "close() löscht alle Texturen");
            gl.assertNoGlError();
        }
    }

    @Test
    void fifteenThousandCjkRasterGlyphsOnRealR8TexturesStayBelowBudget() {
        run(GlyphAtlas.Format.R8, 96);
    }

    @Test
    void fifteenThousandCjkMsdfGlyphsOnRealRgba8TexturesStayBelowBudget() {
        run(GlyphAtlas.Format.RGBA8, 48);
    }
}
