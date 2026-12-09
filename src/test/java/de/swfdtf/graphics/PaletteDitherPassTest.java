package de.swfdtf.graphics;

import de.swfdtf.graphics.PaletteDitherPass.Palette;
import de.swfdtf.graphics.PaletteDitherPass.Threshold;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1440}: Alle gerenderten Pixel des Ausgangsbildes gehören nachweislich exakt zur geladenen
 * Hex-Farbpalette.
 */
class PaletteDitherPassTest {

    private static final int W = 320;
    private static final int H = 180;

    private static final String PICO8 = """
            ; PICO-8
            #000000
            #1D2B53
            #7E2553
            #008751
            #AB5236
            #5F574F
            #C2C3C7
            #FFF1E8
            #FF004D
            #FFA300
            #FFEC27
            #00E436
            #29ADFF
            #83769C
            #FF77A8
            #FFCCAA
            """;

    /** Farbverlauf mit Rauschen: deckt den ganzen RGB-Würfel ab. */
    static int[] testImage() {
        Random random = new Random(1440L);
        int[] px = new int[W * H];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                int r = x * 255 / (W - 1);
                int g = y * 255 / (H - 1);
                int b = (int) (127.5 + 127.5 * Math.sin((x + y) * 0.07)) + random.nextInt(9) - 4;
                px[y * W + x] = 0xFF000000 | (r << 16) | (g << 8) | Math.max(0, Math.min(255, b));
            }
        }
        return px;
    }

    private static Palette cubePalette(int count) {
        int[] rgb = new int[count];
        for (int i = 0; i < count; i++) {
            // Verteilung über den Würfel: Reste einer Halton-artigen Folge, garantiert paarweise verschieden.
            int r = (i * 37 + 11) & 0xFF;
            int g = (i * 91 + 53) & 0xFF;
            int b = (i * 151 + 7) & 0xFF;
            rgb[i] = (r << 16) | (g << 8) | b;
        }
        return Palette.of(rgb);
    }

    @Test
    void everyOutputPixelIsExactlyAPaletteColorForBothThresholdsAndAllPaletteSizes() {
        int[] src = testImage();
        List<Palette> palettes = List.of(Palette.parseHex(PICO8), cubePalette(17), cubePalette(64),
                cubePalette(200), cubePalette(256));
        for (Palette palette : palettes) {
            Set<Integer> allowed = new HashSet<>();
            for (int i = 0; i < palette.size(); i++) {
                allowed.add(palette.color(i));
            }
            for (Threshold t : Threshold.values()) {
                for (float spread : new float[]{0.0f, palette.defaultSpread(), 1.0f}) {
                    int[] out = PaletteDitherPass.apply(src, W, H, palette, t, spread);
                    assertEquals(W * H, out.length);
                    int notInPalette = 0;
                    Set<Integer> used = new HashSet<>();
                    for (int c : out) {
                        used.add(c);
                        if (!allowed.contains(c)) {
                            notInPalette++;
                        }
                    }
                    assertEquals(0, notInPalette, palette.size() + " Farben, " + t + ", Streuung " + spread);
                    assertTrue(used.size() > Math.min(8, palette.size() / 2),
                            "Ausgabe nutzt mehrere Palettenfarben: " + used.size());
                }
            }
        }
    }

    @Test
    void hexLoaderAcceptsCommonFormatsAndRejectsInvalidPalettes() {
        Palette p = Palette.parseHex(PICO8);
        assertEquals(16, p.size());
        assertEquals(0x000000, p.color(0));
        assertEquals(0xFFCCAA, p.color(15));
        assertTrue(p.contains(0x29ADFF));

        StringBuilder lospec = new StringBuilder("// ohne Raute\n\n");
        for (int i = 0; i < 20; i++) {
            lospec.append(String.format("%06x%n", i * 0x0B0D0F));
        }
        assertEquals(20, Palette.parseHex(lospec.toString()).size());
        assertEquals(0x112233, Palette.parseHex("#123\n" + lospec + "0x112233\r\n").color(0), "#RGB wird verdoppelt");
        assertEquals(17, Palette.parseHex(PICO8 + "0xABCDEF\n").size(), "0x-Präfix");
        assertEquals(16, Palette.parseHex(PICO8 + "#000000\n#ffcc aa".replace(" ", "") + "\n").size(),
                "Duplikate werden entfernt");

        assertThrows(IllegalArgumentException.class, () -> Palette.parseHex("#000000\n#FFFFFF\n"), "zu wenige");
        StringBuilder many = new StringBuilder();
        for (int i = 0; i < 257; i++) {
            many.append(String.format("%06x%n", i));
        }
        assertThrows(IllegalArgumentException.class, () -> Palette.parseHex(many.toString()), "zu viele");
        assertThrows(IllegalArgumentException.class, () -> Palette.parseHex(PICO8 + "kein-hex\n"));
        assertThrows(IllegalArgumentException.class, () -> Palette.parseHex(PICO8 + "#12345\n"));
    }

    @Test
    void bayerMatrixIsAPermutationOfSixtyFourRanksWithKnownCorners() {
        float[] bayer = PaletteDitherPass.bayer8x8();
        Set<Integer> ranks = new HashSet<>();
        for (float v : bayer) {
            ranks.add(Math.round(v * 64.0f - 0.5f));
        }
        assertEquals(64, ranks.size());
        assertEquals(0.5f / 64.0f, bayer[0], 1e-6f, "links oben Rang 0");
        assertEquals(32.5f / 64.0f, bayer[1], 1e-6f, "Standardzeile 0: 0 32 8 40 ...");
        assertEquals(48.5f / 64.0f, bayer[8], 1e-6f, "Standardzeile 1: 48 16 56 24 ...");
    }

    @Test
    void blueNoiseIsAPermutationAndHasLessLowFrequencyEnergyThanWhiteNoise() {
        float[] blue = PaletteDitherPass.blueNoise64();
        int n = PaletteDitherPass.NOISE_SIZE * PaletteDitherPass.NOISE_SIZE;
        assertEquals(n, blue.length);
        Set<Integer> ranks = new HashSet<>();
        for (float v : blue) {
            ranks.add(Math.round(v * n - 0.5f));
        }
        assertEquals(n, ranks.size(), "jede Schwelle genau einmal");

        List<Float> shuffled = new ArrayList<>();
        for (float v : blue) {
            shuffled.add(v);
        }
        Collections.shuffle(shuffled, new Random(7L));
        float[] white = new float[n];
        for (int i = 0; i < n; i++) {
            white[i] = shuffled.get(i);
        }
        double blueVar = boxFilteredVariance(blue);
        double whiteVar = boxFilteredVariance(white);
        System.out.printf("[#1440] 5x5-Tiefpass-Varianz: Blue Noise %.5f, weisses Rauschen %.5f%n", blueVar,
                whiteVar);
        assertTrue(blueVar < whiteVar / 3.0, "Blue Noise hat deutlich weniger niederfrequente Energie");
    }

    private static double boxFilteredVariance(float[] map) {
        int s = PaletteDitherPass.NOISE_SIZE;
        double sum = 0.0;
        double sumSq = 0.0;
        for (int y = 0; y < s; y++) {
            for (int x = 0; x < s; x++) {
                double acc = 0.0;
                for (int dy = -2; dy <= 2; dy++) {
                    for (int dx = -2; dx <= 2; dx++) {
                        acc += map[((y + dy + s) % s) * s + (x + dx + s) % s];
                    }
                }
                acc /= 25.0;
                sum += acc;
                sumSq += acc * acc;
            }
        }
        double mean = sum / (s * s);
        return sumSq / (s * s) - mean * mean;
    }

    @Test
    void ditheringPreservesMeanTone() {
        int[] greys = new int[16];
        for (int i = 0; i < 16; i++) {
            greys[i] = i * 0x111111;
        }
        Palette palette = Palette.of(greys);
        int[] src = new int[W * H];
        Arrays.fill(src, 0xFF808080);
        for (Threshold t : Threshold.values()) {
            int[] out = PaletteDitherPass.apply(src, W, H, palette, t, 1.0f / 15.0f);
            double mean = 0.0;
            Set<Integer> levels = new HashSet<>();
            for (int c : out) {
                mean += c & 0xFF;
                levels.add(c);
            }
            mean /= out.length;
            assertEquals(128.0, mean, 1.5, t + ": Mittelwert bleibt erhalten");
            assertTrue(levels.size() >= 2, t + ": zwei Nachbarstufen werden gemischt");
            Set<Integer> flat = new HashSet<>();
            for (int c : PaletteDitherPass.apply(src, W, H, palette, t, 0.0f)) {
                flat.add(c);
            }
            assertEquals(1, flat.size(), "ohne Streuung eine einzige Farbe");
        }
    }
}
