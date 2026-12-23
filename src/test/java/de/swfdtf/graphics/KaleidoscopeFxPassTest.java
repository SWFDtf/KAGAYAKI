package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KaleidoscopeFxPassTest {

    @Test
    void sectorBoundariesAreSeamlessForEvenSectorCounts() {
        for (int n : new int[] {4, 6, 8, 12, 16}) {
            KaleidoscopeFxPass pass = new KaleidoscopeFxPass(n);
            double sector = 2 * Math.PI / n;
            for (int k = 0; k < n; k++) {
                double boundary = k * sector;
                double[] before = pass.mapUv(0.5 + 0.3 * Math.cos(boundary - 1e-9),
                        0.5 + 0.3 * Math.sin(boundary - 1e-9));
                double[] after = pass.mapUv(0.5 + 0.3 * Math.cos(boundary + 1e-9),
                        0.5 + 0.3 * Math.sin(boundary + 1e-9));
                assertEquals(after[0], before[0], 1e-6, "n=" + n + " k=" + k);
                assertEquals(after[1], before[1], 1e-6, "n=" + n + " k=" + k);
            }
        }
    }

    @Test
    void foldedAngleStaysInFirstHalfSector() {
        int n = 8;
        double halfSector = Math.PI / n;
        for (int i = 0; i < 360; i++) {
            double theta = i * Math.PI / 180;
            double folded = KaleidoscopeFxPass.foldAngle(theta, n);
            assertTrue(folded >= 0 && folded <= halfSector + 1e-12, "theta=" + theta);
        }
    }

    @Test
    void applyKeepsImageSizeAndOnlyUsesSourceColors() {
        KaleidoscopeFxPass pass = new KaleidoscopeFxPass(6);
        int[] src = new int[16 * 16];
        for (int i = 0; i < src.length; i++) {
            src[i] = 0xFF000000 | (i * 997 & 0xFFFFFF);
        }
        int[] out = pass.apply(src, 16, 16);
        assertEquals(src.length, out.length);
        java.util.Set<Integer> allowed = new java.util.HashSet<>();
        for (int p : src) {
            allowed.add(p);
        }
        for (int p : out) {
            assertTrue(allowed.contains(p));
        }
    }

    @Test
    void oddOrTooFewSectorsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new KaleidoscopeFxPass(5));
        assertThrows(IllegalArgumentException.class, () -> new KaleidoscopeFxPass(2));
    }
}
