package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link SyncMarkerTrack} ({@code #4829}). */
@Timeout(60)
class SyncMarkerTrackTest {

    private static final int F = PoseBuffer.FLOATS_PER_BONE;

    private final SkeletonAsset skeleton = new SkeletonAsset("feet", new String[] {"hips", "footL", "footR"},
            new int[] {-1, 0, 0}, bind(), null);
    // Walk und Run: andere Dauer, ungleichmäßige Markerabstände, beim Run andere Reihenfolge (R zuerst)
    private final SyncMarkerTrack walkTrack = new SyncMarkerTrack(1.1f,
            List.of(new SyncMarkerTrack.Marker("L", 0.1f), new SyncMarkerTrack.Marker("R", 0.72f)));
    private final SyncMarkerTrack runTrack = new SyncMarkerTrack(0.65f,
            List.of(new SyncMarkerTrack.Marker("R", 0.05f), new SyncMarkerTrack.Marker("L", 0.33f)));
    private final ClipAsset walk = clip(1.1f, 0.1, 0.72, 0.1f);
    private final ClipAsset run = clip(0.65f, 0.33, 0.05, 0.3f);

    private static float[] bind() {
        float[] b = new float[3 * F];
        for (int i = 0; i < 3; i++) {
            b[i * F + 6] = 1f;
            b[i * F + 7] = 1f;
            b[i * F + 8] = 1f;
            b[i * F + 9] = 1f;
        }
        return b;
    }

    /** Fuß steht eine halbe Periode ab dem eigenen Kontakt am Boden (Höhe 0), danach Schwungphase. */
    private static ClipAsset clip(float duration, double contactL, double contactR, float lift) {
        int frames = 1301;
        float[] s = new float[frames * 3 * F];
        for (int f = 0; f < frames; f++) {
            double t = duration * f / (frames - 1);
            for (int b = 0; b < 3; b++) {
                System.arraycopy(bind(), 0, s, (f * 3 + b) * F, F);
            }
            s[(f * 3 + 1) * F + 1] = (float) (lift * height(t, contactL, contactR, duration));
            s[(f * 3 + 2) * F + 1] = (float) (lift * height(t, contactR, contactL, duration));
        }
        return new ClipAsset("c" + duration, 3, frames, (frames - 1) / duration, s);
    }

    private static double height(double t, double own, double other, double d) {
        double since = ((t - own) % d + d) % d;
        double half = ((other - own) % d + d) % d;
        double u = since < half ? 0.5 * since / half : 0.5 + 0.5 * (since - half) / (d - half);
        double swing = Math.sin(2 * Math.PI * Math.max(0, u - 0.5));
        return swing * swing;
    }

    /**
     * Aufsetzpunkte aus den Fußhöhen: jedes Tief, vor und nach dem sich der Fuß um mehr als 1 mm hebt (auch
     * Zwischentiefs oberhalb des Bodens zählen als Schritt).
     */
    private static final class Contacts {
        private static final float PROMINENCE = 0.001f;
        private final StringBuilder order = new StringBuilder();
        private final List<Double> times = new ArrayList<>();
        private final boolean[] falling = new boolean[2];
        private final float[] extreme = {Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY};
        private final double[] lowAt = new double[2];

        void add(float left, float right, double cycle) {
            float[] now = {left, right};
            for (int foot = 0; foot < 2; foot++) {
                float h = now[foot];
                if (!falling[foot]) {
                    if (h > extreme[foot]) {
                        extreme[foot] = h;
                    } else if (h < extreme[foot] - PROMINENCE) {
                        falling[foot] = true;
                        extreme[foot] = h;
                        lowAt[foot] = cycle;
                    }
                } else if (h < extreme[foot]) {
                    extreme[foot] = h;
                    lowAt[foot] = cycle;
                } else if (h > extreme[foot] + PROMINENCE) {
                    order.append(foot == 0 ? 'L' : 'R');
                    times.add(lowAt[foot]);
                    falling[foot] = false;
                    extreme[foot] = h;
                }
            }
        }
    }

    private static void assertAlternating(String steps) {
        for (int i = 1; i < steps.length(); i++) {
            assertTrue(steps.charAt(i) != steps.charAt(i - 1), "Doppelschritt bei " + i + ": " + steps);
        }
    }

    @Test
    void walkRunBlendHasNoDoubleStepsAndPhaseErrorBelowTwoPercent() {
        SyncMarkerTrack.Group group = new SyncMarkerTrack.Group(List.of(walkTrack, runTrack));
        PoseBuffer pose = new PoseBuffer(skeleton, 3);
        Contacts blended = new Contacts();
        Contacts walkOnly = new Contacts();
        Contacts runOnly = new Contacts();
        SplittableRandom r = new SplittableRandom(3);
        double now = 0;
        double cycles = 0;
        double lastPhase = 0;
        int leaderSwitches = 0;
        int leader = 0;
        for (int i = 0; i < 100_000 && now < 20.0; i++) {
            double dt = 0.001 + 0.002 * r.nextDouble();
            float w = (float) Math.max(0, Math.min(1, (now - 5) / 10));
            group.advance(dt, new float[] {1 - w, w});
            now += dt;
            cycles += ((group.phase() - lastPhase + 2) % 2) / 2;
            lastPhase = group.phase();
            if (group.leader() != leader) {
                leader = group.leader();
                leaderSwitches++;
            }
            walk.sample((float) group.time(0), pose, 0);
            run.sample((float) group.time(1), pose, 1);
            pose.blend(pose, 0, pose, 1, w, 2);
            blended.add(pose.get(1, 2, 1), pose.get(1, 2, 2), cycles);
            walkOnly.add(pose.get(1, 0, 1), pose.get(1, 0, 2), cycles);
            runOnly.add(pose.get(1, 1, 1), pose.get(1, 1, 2), cycles);
            // je Frame: Markerphasen beider Clips (Run um einen Marker versetzt)
            double a = walkTrack.phaseAt(group.time(0)) / 2;
            double b = (runTrack.phaseAt(group.time(1)) + 1) / 2;
            assertEquals(0.0, Math.IEEEremainder(a - b, 1.0), 0.02);
        }
        String steps = blended.order.toString();
        assertAlternating(steps);
        assertEquals(2 * cycles, steps.length(), 2.0, "genau zwei Schritte je Zyklus");
        assertEquals(1, leaderSwitches);
        assertEquals(walkOnly.order.toString(), runOnly.order.toString());
        // Phasenabweichung aus den in den Posen gemessenen Aufsetzpunkten (Anteil eines Zyklus)
        double worst = 0;
        for (int i = 0; i < walkOnly.times.size(); i++) {
            worst = Math.max(worst, Math.abs(walkOnly.times.get(i) - runOnly.times.get(i)));
        }
        System.out.printf("#4829: %d Schritte, größte Kontakt-Phasenabweichung %.3f %%%n", steps.length(),
                worst * 100);
        assertTrue(worst < 0.02, "Phasenabweichung " + worst);
    }

    @Test
    void unsynchronizedBlendWouldDoubleStep() {
        PoseBuffer pose = new PoseBuffer(skeleton, 3);
        Contacts blended = new Contacts();
        for (int i = 0; i < 5000; i++) {
            double t = i * 0.002;
            walk.sample((float) (t % walk.duration()), pose, 0);
            run.sample((float) (t % run.duration()), pose, 1);
            pose.blend(pose, 0, pose, 1, 0.5f, 2);
            blended.add(pose.get(1, 2, 1), pose.get(1, 2, 2), t);
        }
        assertThrows(AssertionError.class, () -> assertAlternating(blended.order.toString()));
    }

    @Test
    void phaseAndTimeAreInverseAndIncompatibleTracksAreRejected() {
        for (double t = 0; t < 0.65; t += 0.001) {
            assertEquals(t, runTrack.timeAt(runTrack.phaseAt(t)), 1e-6);
        }
        SyncMarkerTrack other = new SyncMarkerTrack(1f,
                List.of(new SyncMarkerTrack.Marker("L", 0f), new SyncMarkerTrack.Marker("L", 0.5f)));
        assertThrows(IllegalArgumentException.class, () -> new SyncMarkerTrack.Group(List.of(walkTrack, other)));
    }
}
