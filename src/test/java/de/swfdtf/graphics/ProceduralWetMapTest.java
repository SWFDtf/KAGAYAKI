package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link ProceduralWetMap} (#1574). */
class ProceduralWetMapTest {

    /** Akzeptanz #1574: Kachelbar auf beiden Achsen mit höchstens 1 LSB Sprung am Rand. */
    @Test
    void normalMapIsTileableWithAtMostOneLsbJumpAtEdgesOnBothAxes() {
        int w = 256;
        int h = 256;
        int[] px = ProceduralWetMap.normalMap(w, h, 42L, 0.1);
        int maxSeam = 0;
        for (int y = 0; y < h; y++) {
            maxSeam = Math.max(maxSeam, channelDelta(px[y * w + w - 1], px[y * w]));
        }
        for (int x = 0; x < w; x++) {
            maxSeam = Math.max(maxSeam, channelDelta(px[(h - 1) * w + x], px[x]));
        }
        assertTrue(maxSeam <= 1, "Randsprung in LSB: " + maxSeam);
    }

    /** Die Kachel ist nicht flach: das Rauschen erzeugt echte Normalenabweichungen. */
    @Test
    void normalMapHasVisibleVariationWhenStrengthIsPositive() {
        int[] px = ProceduralWetMap.normalMap(64, 64, 7L, 0.5);
        int distinct = 0;
        for (int i = 1; i < px.length; i++) {
            if (px[i] != px[0]) {
                distinct++;
            }
        }
        assertTrue(distinct > 0, "Keine Variation im Muster");
    }

    /** Ohne Stärke ist jede Normale (0,0,1), also Farbe 128/128/255. */
    @Test
    void zeroStrengthGivesFlatUpNormals() {
        int[] px = ProceduralWetMap.normalMap(16, 16, 3L, 0.0);
        for (int p : px) {
            assertEquals(0xFF8080FF, p);
        }
    }

    /** Gleicher Seed ergibt identische Karte; andere Seeds ergeben andere Karten. */
    @Test
    void sameSeedIsDeterministicAndOtherSeedDiffers() {
        int[] a = ProceduralWetMap.normalMap(32, 32, 5L, 0.3);
        int[] b = ProceduralWetMap.normalMap(32, 32, 5L, 0.3);
        int[] c = ProceduralWetMap.normalMap(32, 32, 6L, 0.3);
        assertEquals(Arrays.toString(a), Arrays.toString(b));
        assertTrue(!Arrays.equals(a, c));
    }

    /** Ungültige Argumente werden abgelehnt. */
    @Test
    void invalidArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> ProceduralWetMap.normalMap(0, 4, 1L, 0.1));
        assertThrows(IllegalArgumentException.class, () -> ProceduralWetMap.normalMap(4, 4, 1L, -0.1));
    }

    private static int channelDelta(int a, int b) {
        int d = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            d = Math.max(d, Math.abs(((a >> shift) & 0xFF) - ((b >> shift) & 0xFF)));
        }
        return d;
    }
}
