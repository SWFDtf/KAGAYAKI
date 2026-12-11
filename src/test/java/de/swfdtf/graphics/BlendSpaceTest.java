package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link BlendSpace2D} und {@link BlendSpace1D} ({@code #4828}). */
@Timeout(60)
class BlendSpaceTest {

    private final SkeletonAsset skeleton = AnimationTestData.humanoid(false);

    private List<BlendSpace2D.Sample> grid() {
        List<BlendSpace2D.Sample> samples = new ArrayList<>();
        long seed = 1;
        for (int x = -1; x <= 1; x++) {
            for (int y = 0; y <= 2; y++) {
                samples.add(new BlendSpace2D.Sample(x, y * 1.7f,
                        AnimationTestData.mocap(skeleton, 30 + (int) seed, 30f, seed++)));
            }
        }
        return samples;
    }

    @Test
    void parameterOnSamplePointYieldsExactlyThatClipsPose() {
        List<BlendSpace2D.Sample> samples = grid();
        BlendSpace2D space = new BlendSpace2D(skeleton, samples);
        PoseBuffer pose = new PoseBuffer(skeleton, 2);
        float[] actual = new float[pose.poseStride()];
        float[] expected = new float[pose.poseStride()];
        for (BlendSpace2D.Sample s : samples) {
            for (float phase : new float[] {0f, 0.317f, 0.9f, 1f}) {
                space.evaluate(s.x(), s.y(), phase, pose, 0);
                s.clip().sample(phase * s.clip().duration(), pose, 1);
                pose.readBlock(0, actual, 0);
                pose.readBlock(1, expected, 0);
                assertArrayEquals(expected, actual, 0f, "(" + s.x() + ", " + s.y() + ")");
            }
        }
    }

    @Test
    void weightsAlwaysSumToOneAndReproduceTheParameter() {
        List<BlendSpace2D.Sample> samples = grid();
        BlendSpace2D space = new BlendSpace2D(skeleton, samples);
        SplittableRandom r = new SplittableRandom(7);
        for (int i = 0; i < 20_000; i++) {
            float x = (float) (r.nextDouble() * 4 - 2);
            float y = (float) (r.nextDouble() * 6 - 1);
            if (i % 4 == 0) {
                x = Math.round(x);
            }
            BlendSpace2D.Weights w = space.weights(x, y);
            assertEquals(1.0, w.wa() + w.wb() + w.wc(), 1e-12);
            assertTrue(w.wa() >= 0 && w.wb() >= 0 && w.wc() >= -1e-12);
            double px = w.wa() * samples.get(w.a()).x() + w.wb() * samples.get(w.b()).x()
                    + w.wc() * samples.get(w.c()).x();
            double py = w.wa() * samples.get(w.a()).y() + w.wb() * samples.get(w.b()).y()
                    + w.wc() * samples.get(w.c()).y();
            // innerhalb der Hülle reproduzieren die Gewichte den Punkt, außerhalb den geklemmten Punkt
            assertEquals(Math.max(-1, Math.min(1, x)), px, 1e-5);
            assertEquals(Math.max(0, Math.min(3.4f, y)), py, 1e-5);
        }
    }

    @Test
    void triangulationIsDelaunayAndCoversTheHull() {
        ClipAsset clip = AnimationTestData.mocap(skeleton, 2, 30f, 3L);
        SplittableRandom r = new SplittableRandom(11);
        for (int run = 0; run < 200; run++) {
            List<float[]> points = new ArrayList<>(List.of(new float[] {0, 0}, new float[] {10, 0},
                    new float[] {10, 10}, new float[] {0, 10}));
            int extra = 1 + r.nextInt(20);
            while (points.size() < 4 + extra) {
                // Ganzzahlgitter erzeugt gezielt kollineare und kozirkulare Konstellationen
                float[] p = {r.nextInt(11), r.nextInt(11)};
                if (points.stream().noneMatch(q -> q[0] == p[0] && q[1] == p[1])) {
                    points.add(p);
                }
            }
            BlendSpace2D space = new BlendSpace2D(skeleton,
                    points.stream().map(p -> new BlendSpace2D.Sample(p[0], p[1], clip)).toList());
            double area = 0;
            for (int t = 0; t < space.triangleCount(); t++) {
                int[] tri = space.triangle(t);
                float[] a = points.get(tri[0]);
                float[] b = points.get(tri[1]);
                float[] c = points.get(tri[2]);
                double twice = (b[0] - a[0]) * (double) (c[1] - a[1]) - (b[1] - a[1]) * (double) (c[0] - a[0]);
                assertTrue(twice > 0, "Orientierung/Entartung");
                area += twice / 2;
                for (float[] d : points) {
                    double ax = a[0] - d[0];
                    double ay = a[1] - d[1];
                    double bx = b[0] - d[0];
                    double by = b[1] - d[1];
                    double cx = c[0] - d[0];
                    double cy = c[1] - d[1];
                    double in = (ax * ax + ay * ay) * (bx * cy - cx * by) - (bx * bx + by * by) * (ax * cy - cx * ay)
                            + (cx * cx + cy * cy) * (ax * by - bx * ay);
                    assertTrue(in <= 1e-6, "Umkreis nicht leer in Lauf " + run);
                }
            }
            assertEquals(100.0, area, 1e-9, "Lauf " + run);
        }
    }

    @Test
    void rejectsDegenerateInput() {
        ClipAsset c = AnimationTestData.mocap(skeleton, 2, 30f, 3L);
        assertThrows(IllegalArgumentException.class, () -> new BlendSpace2D(skeleton, List.of(
                new BlendSpace2D.Sample(0, 0, c), new BlendSpace2D.Sample(1, 1, c), new BlendSpace2D.Sample(2, 2, c))));
        assertThrows(IllegalArgumentException.class, () -> new BlendSpace2D(skeleton, List.of(
                new BlendSpace2D.Sample(0, 0, c), new BlendSpace2D.Sample(1, 0, c), new BlendSpace2D.Sample(0, 0, c))));
    }

    @Test
    void oneDimensionalSpaceIsExactOnSamplesAndSumsToOne() {
        ClipAsset walk = AnimationTestData.mocap(skeleton, 40, 30f, 4L);
        ClipAsset run = AnimationTestData.mocap(skeleton, 24, 30f, 5L);
        BlendSpace1D space = new BlendSpace1D(skeleton,
                List.of(new BlendSpace1D.Sample(4f, run), new BlendSpace1D.Sample(1.5f, walk)));
        PoseBuffer pose = new PoseBuffer(skeleton, 2);
        float[] actual = new float[pose.poseStride()];
        float[] expected = new float[pose.poseStride()];
        space.evaluate(4f, 0.4f, pose, 0);
        run.sample(0.4f * run.duration(), pose, 1);
        pose.readBlock(0, actual, 0);
        pose.readBlock(1, expected, 0);
        assertArrayEquals(expected, actual, 0f);
        for (float x = -1f; x < 6f; x += 0.01f) {
            BlendSpace1D.Weights w = space.weights(x);
            assertEquals(1.0, w.wa() + w.wb(), 1e-12);
        }
        walk.sample(0.4f * walk.duration(), pose, 0);
        run.sample(0.4f * run.duration(), pose, 1);
        float mid = (pose.get(PoseBuffer.TX, 0, 0) + pose.get(PoseBuffer.TX, 1, 0)) / 2f;
        space.evaluate(2.75f, 0.4f, pose, 0);
        assertEquals(mid, pose.get(PoseBuffer.TX, 0, 0), 1e-5f);
    }
}
