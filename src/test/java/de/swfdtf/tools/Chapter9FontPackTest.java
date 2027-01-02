package de.swfdtf.tools;

import de.swfdtf.graphics.FontAtlas;
import de.swfdtf.graphics.FontManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2721}: Mit vorgebackenem Paket steht die Schrift beim Start in unter 15 ms. */
class Chapter9FontPackTest {

    private static final String FONT = "Amiri-Regular.ttf";
    private static final int[] START_SIZES = {18, 24, 28};

    @Test
    void aBakedPackReplacesRasterisingAtStartup(@TempDir Path dir) throws IOException {
        Path fonts = Files.createDirectories(dir.resolve("assets/fonts"));
        Files.copy(Path.of("src/test/resources/fonts/arabic", FONT), fonts.resolve(FONT),
                StandardCopyOption.REPLACE_EXISTING);
        byte[] rasterised;
        int rasterisedGlyphs;
        try (FontManager manager = new FontManager(dir, false)) {
            FontAtlas atlas = manager.getAtlas(FONT, 24, false);
            rasterised = atlas.getAtlasRgbaCopy();
            rasterisedGlyphs = atlas.glyphRects().size();
        }

        assertEquals(FontPackBaker.SIZES.size(), FontPackBaker.bake(dir));

        long best = Long.MAX_VALUE;
        for (int run = 0; run < 5; run++) {
            long started = System.nanoTime();
            try (FontManager manager = new FontManager(dir, false)) {
                for (int size : START_SIZES) {
                    manager.getAtlas(FONT, size, false);
                }
                best = Math.min(best, System.nanoTime() - started);
            }
        }
        assertTrue(best < 15_000_000L, best / 1_000_000.0 + " ms");
        try (FontManager manager = new FontManager(dir, false)) {
            FontAtlas atlas = manager.getAtlas(FONT, 24, false);
            assertArrayEquals(rasterised, atlas.getAtlasRgbaCopy());
            assertEquals(rasterisedGlyphs, atlas.glyphRects().size());
            assertNotNull(atlas.getGlyph(0x0628), "Zeichen außerhalb des Pakets werden nachgerastert");
        }
    }
}
