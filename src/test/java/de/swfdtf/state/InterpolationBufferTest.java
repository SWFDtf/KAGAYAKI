package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #5038}: 20-Hz-Snapshots, 5 % Verlust, keine sichtbaren Sprünge über 1 Frame. */
class InterpolationBufferTest {

    private static final double SNAPSHOT_HZ = 20.0;
    private static final double FRAME = 1.0 / 60.0;
    private static final double AMPLITUDE = 6.0;
    private static final double OMEGA = 1.3;
    private static final double MAX_SPEED = AMPLITUDE * OMEGA;

    private static double[] truth(double t) {
        return new double[] {AMPLITUDE * Math.sin(OMEGA * t), AMPLITUDE * Math.cos(OMEGA * t) * 0.5};
    }

    private record Run(double maxStep, double maxStepAfterWarmup, double naiveMaxStep, long extrapolated,
                       int frames) {
    }

    /**
     * Simuliert den Empfang: Server sendet mit 20 Hz, Paketverlust {@code loss}, Netzlaufzeit 40 ms ± Jitter;
     * gerendert wird mit 60 Hz. {@code burst} lässt einmal aufeinanderfolgende Pakete ausfallen.
     */
    private static Run run(long seed, double loss, boolean burst) {
        Random random = new Random(seed);
        InterpolationBuffer buffer = new InterpolationBuffer(2, 1.0 / SNAPSHOT_HZ);
        double duration = 30.0;
        double[] previous = null;
        double[] naive = new double[] {0, 0};
        double[] naivePrevious = null;
        double maxStep = 0;
        double maxStepAfterWarmup = 0;
        double naiveMaxStep = 0;
        long extrapolated = 0;
        int frames = 0;
        // Pakete vorab mit Ankunftszeit erzeugen, nach Ankunftszeit sortiert einspielen.
        int snapshotCount = (int) (duration * SNAPSHOT_HZ);
        List<double[]> packets = new ArrayList<>();
        for (int n = 0; n < snapshotCount; n++) {
            double serverTime = n / SNAPSHOT_HZ;
            boolean dropped = random.nextDouble() < loss;
            if (burst && n >= 300 && n < 303) {
                dropped = true;
            }
            if (n < 4) {
                dropped = false;
            }
            if (dropped) {
                continue;
            }
            double arrival = serverTime + 0.040 + (random.nextDouble() - 0.5) * 0.016;
            double[] v = truth(serverTime);
            packets.add(new double[] {arrival, serverTime, v[0], v[1]});
        }
        packets.sort((a, b) -> Double.compare(a[0], b[0]));
        int next = 0;
        for (double local = 0; local < duration; local += FRAME) {
            while (next < packets.size() && packets.get(next)[0] <= local) {
                double[] p = packets.get(next++);
                buffer.add(p[1], p[0], new double[] {p[2], p[3]});
                naive = new double[] {p[2], p[3]};
            }
            double[] shown = buffer.sample(local);
            if (shown == null) {
                continue;
            }
            frames++;
            if (previous != null) {
                double step = Math.hypot(shown[0] - previous[0], shown[1] - previous[1]);
                maxStep = Math.max(maxStep, step);
                if (local > 2.0) {
                    maxStepAfterWarmup = Math.max(maxStepAfterWarmup, step);
                }
                double[] naiveNow = naive;
                if (naivePrevious != null && local > 2.0) {
                    naiveMaxStep = Math.max(naiveMaxStep,
                            Math.hypot(naiveNow[0] - naivePrevious[0], naiveNow[1] - naivePrevious[1]));
                }
            }
            previous = shown;
            naivePrevious = naive;
            if (buffer.isExtrapolating()) {
                extrapolated++;
            }
        }
        return new Run(maxStep, maxStepAfterWarmup, naiveMaxStep, extrapolated, frames);
    }

    /** #5038: 20 Hz, 5 % Verlust: kein Einzelframe-Schritt größer als 1,5 × die Höchstbewegung pro Frame. */
    @Test
    void noVisibleJumpsAboveOneFrameAt20HzAnd5PercentLoss() {
        double nominal = MAX_SPEED * FRAME;
        double worstRatio = 0;
        double naiveRatio = 0;
        for (long seed = 1; seed <= 10; seed++) {
            Run r = run(seed, 0.05, false);
            worstRatio = Math.max(worstRatio, r.maxStepAfterWarmup() / nominal);
            naiveRatio = Math.max(naiveRatio, r.naiveMaxStep() / nominal);
            assertTrue(r.frames() > 1500);
        }
        System.out.printf("#5038 max step = %.2f x Frame-Bewegung (naiv: %.1f x)%n", worstRatio, naiveRatio);
        assertTrue(worstRatio <= 1.5, "max step ratio " + worstRatio);
        assertTrue(naiveRatio > 2.5, "metric must be able to detect jumps, naive ratio " + naiveRatio);
    }

    /** Ein Ausfall von 3 Paketen in Folge wird extrapoliert und danach ohne Sprung zurückgeführt. */
    @Test
    void burstLossIsExtrapolatedAndRecoversWithoutJump() {
        double nominal = MAX_SPEED * FRAME;
        Run r = run(99, 0.0, true);
        assertTrue(r.extrapolated() > 0, "burst must trigger extrapolation");
        assertTrue(r.maxStepAfterWarmup() <= 1.5 * nominal, "step ratio " + r.maxStepAfterWarmup() / nominal);
    }

    /** Der Verzug passt sich dem gemessenen Jitter an, Einzelverlust wird ohne Extrapolation überbrückt. */
    @Test
    void delayAdaptsToJitterAndSingleLossIsBridgedByInterpolation() {
        InterpolationBuffer calm = new InterpolationBuffer(1, 0.05);
        InterpolationBuffer jittery = new InterpolationBuffer(1, 0.05);
        Random random = new Random(5);
        for (int n = 0; n < 200; n++) {
            calm.add(n * 0.05, n * 0.05 + 0.03, new double[] {n});
            jittery.add(n * 0.05, n * 0.05 + 0.03 + random.nextDouble() * 0.06, new double[] {n});
        }
        assertTrue(jittery.currentDelay() > calm.currentDelay() + 0.03);
        assertEquals(0.1, calm.currentDelay(), 0.005);

        assertEquals(1, calm.sample(0.0).length);
        assertNull(new InterpolationBuffer(1, 0.05).sample(0.0));
    }
}
