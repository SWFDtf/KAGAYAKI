package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.BiPredicate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziel {@code #1466}. */
class SdfShapeMorphTest {

    private static final int N = 64;

    private static float[] field(BiPredicate<Integer, Integer> inside) {
        float[] out = new float[N * N];
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                boolean in = inside.test(x, y);
                double best = N;
                for (int qy = 0; qy < N; qy++) {
                    for (int qx = 0; qx < N; qx++) {
                        if (inside.test(qx, qy) != in) {
                            best = Math.min(best, Math.hypot(x - qx, y - qy));
                        }
                    }
                }
                out[y * N + x] = (float) (in ? 0.5 - best : best - 0.5);
            }
        }
        return out;
    }

    private static boolean box(int x, int y, int x0, int y0, int x1, int y1) {
        return x >= x0 && x < x1 && y >= y0 && y < y1;
    }

    @Test
    void intermediateShapesStayClosedWithoutNewHoles() {
        float[] openRight = field((x, y) -> box(x, y, 12, 12, 52, 52) && !box(x, y, 22, 22, 52, 42));
        float[] openLeft = field((x, y) -> box(x, y, 12, 12, 52, 52) && !box(x, y, 12, 22, 42, 42));
        float[] discLeft = field((x, y) -> Math.hypot(x - 14, y - 14) < 9);
        float[] barRight = field((x, y) -> box(x, y, 44, 30, 60, 60));
        float[] plus = field((x, y) -> box(x, y, 28, 8, 36, 56) || box(x, y, 8, 28, 56, 36));
        for (List<float[]> pair : List.of(List.of(openRight, openLeft), List.of(discLeft, barRight),
                List.of(plus, openRight))) {
            assertArrayEquals(pair.get(0), SdfShapeMorph.morph(pair.get(0), pair.get(1), N, N, 0));
            assertArrayEquals(pair.get(1), SdfShapeMorph.morph(pair.get(0), pair.get(1), N, N, 1));
            for (int step = 1; step < 40; step++) {
                float[] mid = SdfShapeMorph.morph(pair.get(0), pair.get(1), N, N, step / 40.0);
                assertEquals(1, SdfShapeMorph.components(mid, N, N), "zusammenhängend bei " + step);
                assertEquals(0, SdfShapeMorph.holes(mid, N, N), "ohne Löcher bei " + step);
            }
        }
    }

    @Test
    void holesPresentInBothSourcesSurvive() {
        float[] ring = field((x, y) -> Math.hypot(x - 32, y - 32) < 24 && Math.hypot(x - 32, y - 32) > 10);
        float[] frame = field((x, y) -> box(x, y, 10, 10, 54, 54) && !box(x, y, 22, 22, 42, 42));
        float[] mid = SdfShapeMorph.morph(ring, frame, N, N, 0.5);
        assertEquals(1, SdfShapeMorph.holes(mid, N, N));
        assertTrue(mid[32 * N + 32] >= 0f);
    }
}
