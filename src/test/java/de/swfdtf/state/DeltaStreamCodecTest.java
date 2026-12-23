package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für die Delta-Kompression von Bewegungsstreams ({@code #1160}).
 */
class DeltaStreamCodecTest {

    private static final int FRAMES = 3_600;
    private static final double RADIUS = 50.0;

    /** NPC-Patrouille im Kreis mit 1 px/Tick und wiederkehrenden Pausen (60 Hz, 60 Sekunden). */
    private static float[] patrol() {
        float[] samples = new float[FRAMES * 2];
        double angle = 0;
        for (int f = 0; f < FRAMES; f++) {
            boolean paused = f % 300 >= 240;
            if (!paused) {
                angle += 1.0 / RADIUS;
            }
            samples[f * 2] = (float) (RADIUS * Math.cos(angle));
            samples[f * 2 + 1] = (float) (RADIUS * Math.sin(angle));
        }
        return samples;
    }

    @Test
    void patrolStreamCompressesAtLeastSixToOneWithSubTenthPixelError() {
        float[] samples = patrol();
        byte[] encoded = DeltaStreamCodec.encode(samples, 2);
        float[] decoded = DeltaStreamCodec.decode(encoded);

        double ratio = (double) (samples.length * Float.BYTES) / encoded.length;
        assertTrue(ratio >= 6.0, "Kompressionsrate " + ratio);
        assertEquals(samples.length, decoded.length);
        double maxError = 0;
        for (int i = 0; i < samples.length; i++) {
            maxError = Math.max(maxError, Math.abs(samples[i] - decoded[i]));
        }
        assertTrue(maxError < 0.1, "maximaler Fehler " + maxError);
    }

    @Test
    void noisyStreamErrorStaysWithinHalfQuantumWithoutDrift() {
        Random random = new Random(3);
        float[] samples = new float[5_000 * 3];
        float[] pos = new float[3];
        for (int i = 0; i < samples.length; i++) {
            pos[i % 3] += (float) (random.nextGaussian() * 0.7);
            samples[i] = pos[i % 3];
        }
        float[] decoded = DeltaStreamCodec.decode(DeltaStreamCodec.encode(samples, 3));
        double maxError = 0;
        for (int i = 0; i < samples.length; i++) {
            maxError = Math.max(maxError, Math.abs(samples[i] - decoded[i]));
        }
        assertTrue(maxError <= DeltaStreamCodec.MAX_ERROR + 1e-4, "maximaler Fehler " + maxError);
    }
}
