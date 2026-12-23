package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LruGlyphAtlasTest {

    @Test
    void tenThousandGlyphsKeepAtlasMemoryUnderSixteenMegabytes() {
        LruGlyphAtlas atlas = new LruGlyphAtlas(LruGlyphAtlas.DEFAULT_PAGE_SIZE, LruGlyphAtlas.DEFAULT_BYTE_BUDGET);
        int seed = 12345;
        for (int cp = 0x4E00; cp < 0x4E00 + 10_000; cp++) {
            seed = seed * 1103515245 + 12345;
            int w = 64 + Math.floorMod(seed >>> 8, 64);
            int h = 64 + Math.floorMod(seed >>> 16, 64);
            LruGlyphAtlas.Placement p = atlas.request(cp, w, h);
            assertTrue(p.x() + p.width() <= LruGlyphAtlas.DEFAULT_PAGE_SIZE);
            assertTrue(p.y() + p.height() <= LruGlyphAtlas.DEFAULT_PAGE_SIZE);
            assertTrue(atlas.allocatedBytes() <= LruGlyphAtlas.DEFAULT_BYTE_BUDGET);
        }
        assertEquals(LruGlyphAtlas.DEFAULT_BYTE_BUDGET, atlas.allocatedBytes());
        assertTrue(atlas.residentGlyphs() < 10_000);
        assertTrue(atlas.contains(0x4E00 + 9_999));
    }

    @Test
    void evictionRemovesLeastRecentlyUsedPageAndKeepsRecentGlyphs() {
        LruGlyphAtlas atlas = new LruGlyphAtlas(64, 64L * 64L * 2L);
        atlas.request(1, 40, 40);
        atlas.request(2, 40, 40);
        atlas.request(1, 40, 40);
        atlas.request(3, 40, 40);
        assertTrue(atlas.contains(1));
        assertFalse(atlas.contains(2));
        assertTrue(atlas.contains(3));
    }

    @Test
    void oversizedGlyphIsRejected() {
        LruGlyphAtlas atlas = new LruGlyphAtlas(32, 32L * 32L);
        assertThrows(IllegalArgumentException.class, () -> atlas.request(7, 33, 8));
    }
}
