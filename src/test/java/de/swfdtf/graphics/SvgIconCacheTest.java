package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Ziel {@code #1885}: Rasterung in Zielauflösung, Füllregel, Cache und Pfadgrenzen. */
class SvgIconCacheTest {

    /** Quadrat 0..10 mit gegenläufigem Loch 3..7 (relatives {@code m}). */
    private static final String RING =
            "<svg viewBox='0 0 10 10'><path d='M0 0 L10 0 L10 10 L0 10 Z m3 3 l0 4 l4 0 l0 -4 z'/></svg>";

    private static int alpha(byte[] rgba, int size, int x, int y) {
        return rgba[(y * size + x) * 4 + 3] & 255;
    }

    @Test
    void fillsNonZeroAtTargetResolutionWithExactEdges() {
        byte[] icon = SvgIconCache.rasterize(RING, 25, 0x3366FF);
        assertEquals(255, alpha(icon, 25, 1, 12));
        assertEquals(0, alpha(icon, 25, 12, 12), "Loch");
        assertEquals(128, alpha(icon, 25, 7, 12), 1, "Kante bei x = 7,5 Pixel ist halb gedeckt");
        assertEquals(255, alpha(icon, 25, 6, 12));
        assertEquals(0, alpha(icon, 25, 8, 12));
        assertEquals(0x33, icon[0]);
    }

    @Test
    void cachesPerPixelSizeAndStaysInsideProject(@TempDir Path project) throws IOException {
        Files.writeString(project.resolve("ring.svg"), RING);
        try (SvgIconCache cache = new SvgIconCache(project)) {
            DynamicTextureAtlas.AtlasRegion small = cache.region("ring.svg", 32, 1.0f, 0xFFFFFF);
            DynamicTextureAtlas.AtlasRegion zoomed = cache.region("ring.svg", 32, 2.5f, 0xFFFFFF);
            assertEquals(32, small.width());
            assertEquals(80, zoomed.width());
            assertSame(zoomed, cache.region("ring.svg", 32, 2.5f, 0xFFFFFF));
            assertThrows(IllegalArgumentException.class, () -> cache.region("../x.svg", 8, 1, 0));
        }
        assertThrows(IllegalArgumentException.class,
                () -> SvgIconCache.rasterize("<svg viewBox='0 0 1 1'></svg>", 8, 0));
        assertThrows(IllegalArgumentException.class,
                () -> SvgIconCache.rasterize("<svg viewBox='0 0 1 1'><path d='M0 0 H1'/></svg>", 8, 0));
    }
}
