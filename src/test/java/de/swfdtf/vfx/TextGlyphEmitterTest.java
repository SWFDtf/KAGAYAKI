package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4949}: Partikel bilden lesbaren Text, verifiziert per Rasterabgleich mit der Maske.
 */
class TextGlyphEmitterTest {

    private static boolean[] letterHMask() {
        // 7x7 Bitmap-Glyphe 'H'
        String[] rows = {
            "##...##",
            "##...##",
            "##...##",
            "#######",
            "##...##",
            "##...##",
            "##...##"
        };
        boolean[] mask = new boolean[7 * 7];
        for (int y = 0; y < 7; y++) {
            for (int x = 0; x < 7; x++) {
                mask[y * 7 + x] = rows[y].charAt(x) == '#';
            }
        }
        return mask;
    }

    @Test
    void emittedParticlesMatchGlyphContourMask() {
        boolean[] mask = letterHMask();
        TextGlyphEmitter emitter = new TextGlyphEmitter(7, 7, mask);
        assertTrue(emitter.contourPoints().size() >= 16);

        float scale = 0.1f;
        float[] particles = emitter.emitContourParticles(emitter.contourPoints().size(), scale);
        boolean[] rasterized = emitter.rasterize(particles, scale);

        assertEquals(1.0f, emitter.contourCoverage(rasterized), 1e-6f);
        // Kein Partikel liegt außerhalb der ursprünglichen Glyphenmaske
        for (int i = 0; i < mask.length; i++) {
            if (rasterized[i]) {
                assertTrue(mask[i], "Partikel außerhalb der Glyphe bei Index " + i);
            }
        }
    }
}
