package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests der gammakorrekten Mipmap-Erzeugung ({@code #5649}). */
class MipmapGeneratorTest {

    private static final int SIZE = 256;

    /** Sprite mit harten Kanten: dünne Halme (1–2 Pixel) und kleine Blätter. */
    private static byte[] foliage(long seed) {
        Random random = new Random(seed);
        byte[] rgba = new byte[SIZE * SIZE * 4];
        for (int n = 0; n < 260; n++) {
            double x = random.nextDouble() * SIZE;
            double y = random.nextDouble() * SIZE;
            double angle = random.nextDouble() * Math.PI;
            int length = 10 + random.nextInt(40);
            int width = 1 + random.nextInt(2);
            for (int t = 0; t < length; t++) {
                for (int w = 0; w < width; w++) {
                    int px = (int) (x + Math.cos(angle) * t) + w;
                    int py = (int) (y + Math.sin(angle) * t);
                    if (px >= 0 && px < SIZE && py >= 0 && py < SIZE) {
                        int i = (py * SIZE + px) * 4;
                        rgba[i] = 40;
                        rgba[i + 1] = (byte) 160;
                        rgba[i + 2] = 30;
                        rgba[i + 3] = (byte) 255;
                    }
                }
            }
        }
        return rgba;
    }

    @Test
    void alphaCoverageOfLevelThreeStaysWithinFivePercent() {
        for (long seed = 1; seed <= 5; seed++) {
            byte[] sprite = foliage(seed);
            double base = MipmapGenerator.coverage(sprite);
            double kept = MipmapGenerator.coverage(
                    MipmapGenerator.generate(SIZE, SIZE, sprite, true).get(3).rgba());
            double naive = MipmapGenerator.coverage(
                    MipmapGenerator.generate(SIZE, SIZE, sprite, false).get(3).rgba());
            System.out.printf("Coverage seed=%d level0=%.4f level3=%.4f ohne Erhalt=%.4f%n", seed, base, kept,
                    naive);
            assertTrue(Math.abs(kept - base) / base < 0.05, "relativ " + Math.abs(kept - base) / base);
            assertTrue(Math.abs(naive - base) / base > 0.05, "Kontrolle muss ohne Erhalt abweichen");
        }
    }

    @Test
    void filtersInLinearSpace() {
        byte[] checker = new byte[16 * 16 * 4];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int i = (y * 16 + x) * 4;
                byte v = (byte) (((x + y) & 1) * 255);
                checker[i] = v;
                checker[i + 1] = v;
                checker[i + 2] = v;
                checker[i + 3] = (byte) 255;
            }
        }
        byte[] level1 = MipmapGenerator.generate(16, 16, checker, true).get(1).rgba();
        int center = level1[(3 * 8 + 3) * 4] & 0xFF;
        // linearer Mittelwert 0,5 entspricht sRGB 188 (naiv wäre 128)
        assertEquals(188, center, 3);
    }

    @Test
    void chainReachesOneByOneAndTransparentTexelsDoNotDarken() {
        byte[] rgba = new byte[12 * 5 * 4];
        for (int i = 0; i < 30; i++) {
            rgba[i * 4] = (byte) 255;
            rgba[i * 4 + 3] = (byte) 255;
        }
        List<MipmapGenerator.Level> levels = MipmapGenerator.generate(12, 5, rgba, true);
        MipmapGenerator.Level last = levels.get(levels.size() - 1);
        assertEquals(4, levels.size());
        assertEquals(1, last.width());
        assertEquals(1, last.height());
        assertEquals(255, last.rgba()[0] & 0xFF);
    }
}
