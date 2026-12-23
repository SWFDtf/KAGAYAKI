package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link MortonSpatialHash} (Ziel {@code #1509}). */
class MortonSpatialHashTest {

    @Test
    void bitInterleaveIsExactlyReversibleForAll16BitCoordinates() {
        Random rnd = new Random(1509L);
        for (int k = 0; k < 200_000; k++) {
            int x = rnd.nextInt(MortonSpatialHash.MAX_COORD + 1);
            int y = rnd.nextInt(MortonSpatialHash.MAX_COORD + 1);
            int code = MortonSpatialHash.encode(x, y);
            assertEquals(x, MortonSpatialHash.decodeX(code));
            assertEquals(y, MortonSpatialHash.decodeY(code));
        }
        int[] corners = {0, 1, 0x8000, 0xFFFE, 0xFFFF};
        for (int x : corners) {
            for (int y : corners) {
                int code = MortonSpatialHash.encode(x, y);
                assertEquals(x, MortonSpatialHash.decodeX(code));
                assertEquals(y, MortonSpatialHash.decodeY(code));
            }
        }
    }

    @Test
    void knownSmallCodesMatchZOrder() {
        assertEquals(0, MortonSpatialHash.encode(0, 0));
        assertEquals(1, MortonSpatialHash.encode(1, 0));
        assertEquals(2, MortonSpatialHash.encode(0, 1));
        assertEquals(3, MortonSpatialHash.encode(1, 1));
        assertEquals(12, MortonSpatialHash.encode(2, 2));
    }

    @Test
    void zOrderShortensTravelBetween50kSpritesComparedToRowMajor() {
        Random rnd = new Random(1510L);
        int n = 50_000;
        int[] xs = new int[n];
        int[] ys = new int[n];
        for (int i = 0; i < n; i++) {
            xs[i] = rnd.nextInt(1024);
            ys[i] = rnd.nextInt(1024);
        }
        int[] morton = MortonSpatialHash.sortOrder(xs, ys);
        Integer[] rowMajor = new Integer[n];
        for (int i = 0; i < n; i++) {
            rowMajor[i] = i;
        }
        java.util.Arrays.sort(rowMajor, (a, b) -> ys[a] != ys[b] ? Integer.compare(ys[a], ys[b])
                : Integer.compare(xs[a], xs[b]));
        double mortonPath = pathLength(xs, ys, morton);
        double rowPath = pathLength(xs, ys, toInt(rowMajor));
        assertTrue(mortonPath < rowPath,
                "Morton-Pfad " + mortonPath + " ist nicht kürzer als Zeilenordnung " + rowPath);
    }

    @Test
    void sortOrderIsStableOnTiesAndRejectsMismatch() {
        int[] order = MortonSpatialHash.sortOrder(new int[] {5, 5, 0}, new int[] {5, 5, 0});
        assertEquals(2, order[0]);
        assertEquals(0, order[1]);
        assertEquals(1, order[2]);
        assertThrows(IllegalArgumentException.class, () -> MortonSpatialHash.encode(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> MortonSpatialHash.encode(0, 0x10000));
        assertThrows(IllegalArgumentException.class, () -> MortonSpatialHash.sortOrder(new int[1], new int[2]));
    }

    private static double pathLength(int[] xs, int[] ys, int[] order) {
        double total = 0;
        for (int i = 1; i < order.length; i++) {
            int a = order[i - 1];
            int b = order[i];
            total += Math.hypot(xs[a] - xs[b], ys[a] - ys[b]);
        }
        return total;
    }

    private static int[] toInt(Integer[] values) {
        int[] out = new int[values.length];
        for (int i = 0; i < values.length; i++) {
            out[i] = values[i];
        }
        return out;
    }
}
