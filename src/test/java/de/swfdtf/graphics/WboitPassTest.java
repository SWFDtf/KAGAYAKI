package de.swfdtf.graphics;

import de.swfdtf.graphics.WboitPass.Accumulator;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1450} (CPU-Referenz): Die umgekehrte Render-Reihenfolge zweier geschichteter Partikelwolken
 * verändert das Endbild um höchstens ±1 LSB.
 */
class WboitPassTest {

    private static final int W = 96;
    private static final int H = 64;

    /** Ein halbtransparentes Partikel als achsenparalleles Rechteck. */
    private record Particle(int x0, int y0, int size, float depth, float r, float g, float b, float a) {
    }

    private static List<Particle> cloud(long seed, int count, float depthMin, float depthMax) {
        Random random = new Random(seed);
        List<Particle> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            list.add(new Particle(random.nextInt(W - 12), random.nextInt(H - 12), 4 + random.nextInt(9),
                    depthMin + random.nextFloat() * (depthMax - depthMin), random.nextFloat(), random.nextFloat(),
                    random.nextFloat(), 0.05f + random.nextFloat() * 0.55f));
        }
        return list;
    }

    private static byte[] render(List<Particle> order) {
        Accumulator acc = new Accumulator(W, H);
        for (Particle p : order) {
            for (int y = p.y0(); y < p.y0() + p.size(); y++) {
                for (int x = p.x0(); x < p.x0() + p.size(); x++) {
                    acc.add(x, y, p.r(), p.g(), p.b(), p.a(), p.depth());
                }
            }
        }
        float[] bg = new float[W * H * 4];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                int i = (y * W + x) * 4;
                bg[i] = x / (float) (W - 1);
                bg[i + 1] = y / (float) (H - 1);
                bg[i + 2] = 0.25f;
                bg[i + 3] = 1.0f;
            }
        }
        float[] res = acc.resolve(bg);
        byte[] out = new byte[res.length];
        for (int i = 0; i < res.length; i++) {
            out[i] = (byte) Math.round(Math.min(1.0f, Math.max(0.0f, res[i])) * 255.0f);
        }
        return out;
    }

    private static int maxDiff(byte[] a, byte[] b) {
        int max = 0;
        for (int i = 0; i < a.length; i++) {
            max = Math.max(max, Math.abs((a[i] & 0xFF) - (b[i] & 0xFF)));
        }
        return max;
    }

    @Test
    void reversedRenderOrderOfTwoLayeredCloudsChangesTheImageByAtMostOneLsb() {
        List<Particle> smoke = cloud(1450L, 1500, 8.0f, 24.0f);
        List<Particle> magic = cloud(1451L, 1500, 10.0f, 30.0f);
        List<Particle> forward = new ArrayList<>(smoke);
        forward.addAll(magic);
        List<Particle> reversed = new ArrayList<>(forward);
        Collections.reverse(reversed);
        byte[] a = render(forward);
        byte[] b = render(reversed);
        int diff = maxDiff(a, b);
        System.out.printf("[#1450 CPU] 2 x 1500 Partikel, umgekehrte Reihenfolge: max. Abweichung %d LSB%n", diff);
        assertTrue(diff <= 1, "max. Abweichung " + diff + " LSB");
        for (long seed = 0; seed < 5; seed++) {
            List<Particle> shuffled = new ArrayList<>(forward);
            Collections.shuffle(shuffled, new Random(seed));
            assertTrue(maxDiff(a, render(shuffled)) <= 1, "zufällige Reihenfolge " + seed);
        }
    }

    @Test
    void singleFragmentEqualsOrdinaryAlphaBlendAndEmptyPixelsKeepTheBackground() {
        Accumulator acc = new Accumulator(2, 1);
        acc.add(0, 0, 1.0f, 0.5f, 0.0f, 0.4f, 12.0f);
        float[] bg = {0.2f, 0.4f, 0.6f, 1.0f, 0.3f, 0.3f, 0.3f, 1.0f};
        float[] out = acc.resolve(bg);
        assertEquals(1.0f * 0.4f + 0.2f * 0.6f, out[0], 1e-6f);
        assertEquals(0.5f * 0.4f + 0.4f * 0.6f, out[1], 1e-6f);
        assertEquals(0.0f * 0.4f + 0.6f * 0.6f, out[2], 1e-6f);
        assertEquals(0.3f, out[4], 0.0f);
        assertEquals(0.3f, out[5], 0.0f);
    }

    @Test
    void weightFavoursNearFragmentsAndIsClamped() {
        assertTrue(WboitPass.weight(2.0f, 0.5f) > WboitPass.weight(20.0f, 0.5f));
        assertTrue(WboitPass.weight(20.0f, 0.5f) > WboitPass.weight(100.0f, 0.5f));
        assertEquals(0.5f * 3.0e3f, WboitPass.weight(0.01f, 0.5f), 1e-3f);
        assertEquals(0.5f * 1.0e-2f, WboitPass.weight(1.0e5f, 0.5f), 1e-9f);
    }
}
