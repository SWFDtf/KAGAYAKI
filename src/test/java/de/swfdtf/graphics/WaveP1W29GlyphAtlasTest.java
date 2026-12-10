package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Welle P1-29, Ziel {@code #2647}: LRU-Glyphenatlas mit Seiten-Defragmentierung. Der Dauertest legt 15.000
 * wechselnde CJK-Zeichen ({@code U+4E00…}) in 2048×2048-Seiten ab und prüft nach <em>jedem</em> Einfügen, dass die
 * allokierten Seitenbytes strikt unter dem Budget von 64 MiB liegen. Die GL-Variante mit echten Texturen steht
 * in {@code GlyphAtlasGpuTest} (Source-Set {@code gpuTest}).
 */
class WaveP1W29GlyphAtlasTest {

    private static final long BUDGET = 64L * 1024 * 1024;
    private static final int PAGE = 2048;

    /** Zählt die Seitenbytes unabhängig vom Atlas mit. */
    private static final class CountingStorage implements GlyphAtlas.PageStorage {
        private final Map<Integer, Long> live = new HashMap<>();
        private int next = 1;
        private long uploads;

        long liveBytes() {
            return live.values().stream().mapToLong(Long::longValue).sum();
        }

        @Override
        public int allocatePage(int size, GlyphAtlas.Format format) {
            live.put(next, (long) size * size * format.bytesPerPixel());
            return next++;
        }

        @Override
        public void upload(int page, int x, int y, int width, int height, byte[] pixels) {
            assertTrue(live.containsKey(page), "Upload auf freigegebene Seite");
            uploads++;
        }

        @Override
        public void freePage(int page) {
            assertNotNull(live.remove(page), "Seite doppelt freigegeben");
        }
    }

    private static byte[] pattern(long key, int bytes) {
        byte[] data = new byte[bytes];
        for (int i = 0; i < bytes; i++) {
            data[i] = (byte) (key * 31 + i * 7);
        }
        return data;
    }

    private void endlessCjkRun(GlyphAtlas.Format format, int glyphSize) {
        CountingStorage storage = new CountingStorage();
        int bpp = format.bytesPerPixel();
        try (GlyphAtlas atlas = new GlyphAtlas(storage, format, PAGE, BUDGET)) {
            long evictedSeen = 0;
            Random random = new Random(2647);
            int total = 15_000;
            int sceneSize = 700;
            for (int scene = 0; scene * sceneSize < total + sceneSize; scene++) {
                int from = scene * sceneSize;
                for (int i = from; i < Math.min(total, from + sceneSize); i++) {
                    long key = 0x4E00L + i;
                    int w = glyphSize - random.nextInt(4);
                    int h = glyphSize - random.nextInt(4);
                    if (atlas.get(key) == null) {
                        atlas.put(key, w, h, pattern(key, w * h * bpp));
                    }
                    assertTrue(storage.liveBytes() < BUDGET, "Budget verletzt bei Glyphe " + i);
                    assertEquals(storage.liveBytes(), atlas.allocatedBytes());
                }
                for (int i = from; i < Math.min(total, from + sceneSize); i += 7) {
                    assertNotNull(atlas.get(0x4E00L + i), "aktuelle Szene muss im Atlas liegen");
                }
                atlas.compact();
                assertTrue(storage.liveBytes() < BUDGET);
            }
            assertTrue(atlas.peakAllocatedBytes() < BUDGET, "Peak " + atlas.peakAllocatedBytes());
            assertTrue(atlas.evictions() > 0, "Budget muss tatsächlich Druck erzeugen");
            assertTrue(atlas.misses() >= total);
            evictedSeen = atlas.evictions();
            assertTrue(atlas.pageCount() <= atlas.maxPages());
            assertEquals(storage.liveBytes(), atlas.allocatedBytes());
            // Integrität der noch lebenden Glyphen.
            int checked = 0;
            for (int i = total - 1; i >= 0 && checked < 300; i--) {
                long key = 0x4E00L + i;
                if (atlas.contains(key)) {
                    byte[] pixels = atlas.readPixels(key);
                    assertArrayEquals(pattern(key, pixels.length), pixels, "Glyphe " + i);
                    checked++;
                }
            }
            assertEquals(300, checked);
            assertTrue(evictedSeen > total / 2, "Verdrängungen: " + evictedSeen);
        }
        assertEquals(0, storage.live.size(), "close() gibt alle Seiten frei");
    }

    @Test
    void fifteenThousandCjkMsdfGlyphsStayStrictlyBelowSixtyFourMebibytes() {
        endlessCjkRun(GlyphAtlas.Format.RGBA8, 48);
    }

    @Test
    void fifteenThousandCjkRasterGlyphsStayStrictlyBelowSixtyFourMebibytes() {
        endlessCjkRun(GlyphAtlas.Format.R8, 96);
    }

    @Test
    void budgetIsStrictEvenWhenItIsAnExactMultipleOfThePageSize() {
        GlyphAtlas atlas = new GlyphAtlas(new CountingStorage(), GlyphAtlas.Format.RGBA8, PAGE, BUDGET);
        assertEquals(3, atlas.maxPages(), "4 × 16 MiB wären nicht strikt kleiner als 64 MiB");
        assertThrows(IllegalArgumentException.class,
                () -> new GlyphAtlas(new CountingStorage(), GlyphAtlas.Format.RGBA8, PAGE, 16L * 1024 * 1024));
    }

    @Test
    void leastRecentlyUsedGlyphIsEvictedFirst() {
        CountingStorage storage = new CountingStorage();
        // 64x64-Seiten, R8: 4096 Byte; Budget 8193 -> genau 2 Seiten.
        GlyphAtlas atlas = new GlyphAtlas(storage, GlyphAtlas.Format.R8, 64, 2 * 4096 + 1);
        List<Long> evicted = new ArrayList<>();
        atlas.setEvictionListener(evicted::add);
        for (long key = 1; key <= 18; key++) {
            atlas.put(key, 30, 30, pattern(key, 900));
        }
        // 32x32-Slots: 4 je Seite -> 8 Plätze; Schlüssel 1 wird zuletzt benutzt markiert.
        assertEquals(8, atlas.glyphCount());
        long survivor = 11;
        assertNotNull(atlas.get(survivor));
        for (long key = 100; key < 104; key++) {
            atlas.put(key, 30, 30, pattern(key, 900));
        }
        assertTrue(atlas.contains(survivor), "zuletzt benutzte Glyphe überlebt");
        assertFalse(atlas.contains(12L));
        assertTrue(evicted.contains(12L));
        assertNull(atlas.get(12L));
    }

    @Test
    void compactionDefragmentsPagesAndKeepsGlyphPixelsIntact() {
        CountingStorage storage = new CountingStorage();
        GlyphAtlas atlas = new GlyphAtlas(storage, GlyphAtlas.Format.R8, 256, 64L * 256 * 256);
        Random random = new Random(7);
        Map<Long, int[]> sizes = new HashMap<>();
        for (long key = 0; key < 600; key++) {
            int w = 12 + random.nextInt(20);
            int h = 12 + random.nextInt(20);
            sizes.put(key, new int[] {w, h});
            atlas.put(key, w, h, pattern(key, w * h));
        }
        assertEquals(600, atlas.glyphCount());
        int pagesBefore = atlas.pageCount();
        for (long key = 0; key < 600; key++) {
            if (key % 10 != 0) {
                atlas.remove(key);
            }
        }
        assertEquals(60, atlas.glyphCount());
        assertEquals(pagesBefore, atlas.pageCount(), "Löcher geben noch keine Seite frei");
        long bytesBefore = atlas.allocatedBytes();
        int generation = atlas.generation();
        GlyphAtlas.CompactionResult result = atlas.compact();
        assertEquals(pagesBefore, result.pagesBefore());
        assertTrue(result.pagesAfter() < result.pagesBefore(), result.toString());
        assertEquals(bytesBefore - atlas.allocatedBytes(), result.bytesFreed());
        assertTrue(result.bytesFreed() > 0);
        assertEquals(60, result.glyphsMoved());
        assertEquals(0, result.glyphsLost());
        assertEquals(storage.liveBytes(), atlas.allocatedBytes());
        assertEquals(generation + 1, atlas.generation());
        Map<Integer, boolean[]> occupied = new HashMap<>();
        for (long key = 0; key < 600; key += 10) {
            GlyphAtlas.GlyphRegion r = atlas.get(key);
            assertNotNull(r);
            assertArrayEquals(pattern(key, sizes.get(key)[0] * sizes.get(key)[1]), atlas.readPixels(key));
            boolean[] page = occupied.computeIfAbsent(r.page(), p -> new boolean[256 * 256]);
            for (int y = r.y(); y < r.y() + r.height(); y++) {
                for (int x = r.x(); x < r.x() + r.width(); x++) {
                    assertFalse(page[y * 256 + x], "Überlappung bei Glyphe " + key);
                    page[y * 256 + x] = true;
                }
            }
        }
    }

    @Test
    void oversizedGlyphsAndWrongPixelCountsAreRejected() {
        GlyphAtlas atlas = new GlyphAtlas(new CountingStorage(), GlyphAtlas.Format.R8, 64, 3 * 4096);
        assertThrows(IllegalArgumentException.class, () -> atlas.put(1, 63, 8, new byte[63 * 8]));
        assertThrows(IllegalArgumentException.class, () -> atlas.put(1, 8, 8, new byte[10]));
    }
}
