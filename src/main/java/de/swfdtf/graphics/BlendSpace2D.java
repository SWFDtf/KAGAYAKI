package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * 2D-Blend-Space mit Delaunay-Triangulierung ({@code #4828}).
 *
 * <p>Jeder Clip liegt an einem Punkt des Parameterraums. Ein Parameterpunkt wird mit den baryzentrischen Gewichten
 * der enthaltenden Delaunay-Zelle gemischt; Punkte außerhalb der konvexen Hülle werden auf den nächsten Hüllpunkt
 * geklemmt. Auf einem Sample-Punkt wird ausschließlich dessen Clip abgetastet (bitgleich). Die Clips werden an
 * derselben normierten Phase abgetastet ({@code phase · duration}). Nicht thread-sicher.</p>
 */
public final class BlendSpace2D {

    /**
     * Clip an einer Parameterposition.
     *
     * @param x erster Parameter
     * @param y zweiter Parameter
     * @param clip Clip
     */
    public record Sample(float x, float y, PoseSource clip) {
    }

    /**
     * Gewichte einer Zelle; die Summe ist 1.
     *
     * @param a erster Sample-Index
     * @param b zweiter Sample-Index
     * @param c dritter Sample-Index
     * @param wa Gewicht von {@code a}
     * @param wb Gewicht von {@code b}
     * @param wc Gewicht von {@code c}
     */
    public record Weights(int a, int b, int c, double wa, double wb, double wc) {
    }

    private final List<Sample> samples;
    private final List<int[]> triangles = new ArrayList<>();
    private final double crossEps;
    private final double circleEps;
    private final Mixer mixer;

    /**
     * Trianguliert die Sample-Punkte.
     *
     * @param skeleton Skelett aller Clips
     * @param samples mindestens drei nicht kollineare Samples mit paarweise verschiedenen Positionen
     * @throws IllegalArgumentException bei zu wenigen, doppelten oder kollinearen Punkten
     */
    public BlendSpace2D(SkeletonAsset skeleton, List<Sample> samples) {
        this.samples = List.copyOf(samples);
        this.mixer = new Mixer(Objects.requireNonNull(skeleton, "skeleton"));
        if (this.samples.size() < 3) {
            throw new IllegalArgumentException("Mindestens drei Samples nötig (sonst BlendSpace1D)");
        }
        double extent = 1e-6;
        for (Sample s : this.samples) {
            mixer.check(s.clip());
            extent = Math.max(extent, Math.max(Math.abs(s.x() - this.samples.get(0).x()),
                    Math.abs(s.y() - this.samples.get(0).y())));
        }
        this.crossEps = 1e-10 * extent * extent;
        this.circleEps = 1e-10 * extent * extent * extent * extent;
        triangulate();
    }

    /**
     * Anzahl der Delaunay-Dreiecke.
     *
     * @return Dreiecke
     */
    public int triangleCount() {
        return triangles.size();
    }

    /**
     * Sample-Indizes eines Dreiecks (gegen den Uhrzeigersinn).
     *
     * @param index Dreieck
     * @return Kopie des Indextripels
     */
    public int[] triangle(int index) {
        return triangles.get(index).clone();
    }

    /**
     * Berechnet die Gewichte für einen Parameterpunkt.
     *
     * @param x erster Parameter
     * @param y zweiter Parameter
     * @return Gewichte (Summe 1, alle ≥ 0 bis auf Rundung)
     */
    public Weights weights(float x, float y) {
        for (int i = 0; i < samples.size(); i++) {
            if (samples.get(i).x() == x && samples.get(i).y() == y) {
                return new Weights(i, i, i, 1.0, 0.0, 0.0);
            }
        }
        for (int[] t : triangles) {
            double area = cross(t[0], t[1], samples.get(t[2]).x(), samples.get(t[2]).y());
            double wa = cross(t[1], t[2], x, y) / area;
            double wb = cross(t[2], t[0], x, y) / area;
            if (wa >= -1e-9 && wb >= -1e-9 && 1.0 - wa - wb >= -1e-9) {
                wa = Math.max(0.0, Math.min(1.0, wa));
                wb = Math.max(0.0, Math.min(1.0 - wa, wb));
                return new Weights(t[0], t[1], t[2], wa, wb, 1.0 - wa - wb);
            }
        }
        // außerhalb: nächster Punkt auf einer Dreieckskante (liegt auf der Hülle)
        double best = Double.POSITIVE_INFINITY;
        Weights result = null;
        for (int[] t : triangles) {
            for (int e = 0; e < 3; e++) {
                Sample p = samples.get(t[e]);
                Sample q = samples.get(t[(e + 1) % 3]);
                double dx = q.x() - p.x();
                double dy = q.y() - p.y();
                double u = Math.max(0.0, Math.min(1.0, ((x - p.x()) * dx + (y - p.y()) * dy) / (dx * dx + dy * dy)));
                double ex = p.x() + u * dx - x;
                double ey = p.y() + u * dy - y;
                if (ex * ex + ey * ey < best) {
                    best = ex * ex + ey * ey;
                    result = new Weights(t[e], t[(e + 1) % 3], t[(e + 2) % 3], 1.0 - u, u, 0.0);
                }
            }
        }
        return result;
    }

    /**
     * Mischt die Pose für einen Parameterpunkt.
     *
     * @param x erster Parameter
     * @param y zweiter Parameter
     * @param phase normierte Zeit {@code 0..1}
     * @param out Zielpuffer
     * @param pose Zielpose
     */
    public void evaluate(float x, float y, float phase, PoseBuffer out, int pose) {
        Weights w = weights(x, y);
        mixer.begin();
        mixer.add(samples.get(w.a()).clip(), w.wa(), phase);
        mixer.add(samples.get(w.b()).clip(), w.wb(), phase);
        mixer.add(samples.get(w.c()).clip(), w.wc(), phase);
        mixer.finish(phase, out, pose);
    }

    private double cross(int a, int b, double px, double py) {
        Sample p = samples.get(a);
        Sample q = samples.get(b);
        return ((double) q.x() - p.x()) * (py - p.y()) - ((double) q.y() - p.y()) * (px - p.x());
    }

    private double cross(int a, int b, int c) {
        return cross(a, b, samples.get(c).x(), samples.get(c).y());
    }

    /** Inkrementelle Triangulierung in lexikografischer Reihenfolge mit anschließenden Lawson-Flips. */
    private void triangulate() {
        Integer[] order = new Integer[samples.size()];
        Arrays.setAll(order, i -> i);
        Comparator<Integer> byPosition = Comparator.<Integer>comparingDouble(i -> samples.get(i).x())
                .thenComparingDouble(i -> samples.get(i).y());
        Arrays.sort(order, byPosition);
        for (int i = 1; i < order.length; i++) {
            if (byPosition.compare(order[i - 1], order[i]) == 0) {
                throw new IllegalArgumentException("Doppelte Sample-Position");
            }
        }
        int k = 2;
        while (k < order.length && Math.abs(cross(order[0], order[1], order[k])) <= crossEps) {
            k++;
        }
        if (k == order.length) {
            throw new IllegalArgumentException("Samples sind kollinear (BlendSpace1D verwenden)");
        }
        // Fächer vom ersten nicht kollinearen Punkt zur kollinearen Anfangskette; Hülle gegen den Uhrzeigersinn
        int apex = order[k];
        boolean left = cross(order[0], order[1], apex) > 0.0;
        List<Integer> hull = new ArrayList<>();
        for (int i = 0; i < k; i++) {
            hull.add(order[left ? i : k - 1 - i]);
        }
        for (int i = 0; i + 1 < hull.size(); i++) {
            triangles.add(new int[] {hull.get(i), hull.get(i + 1), apex});
        }
        hull.add(apex);
        for (int i = k + 1; i < order.length; i++) {
            extendHull(hull, order[i]);
        }
        legalize();
    }

    private void extendHull(List<Integer> hull, int p) {
        int n = hull.size();
        boolean[] visible = new boolean[n];
        for (int e = 0; e < n; e++) {
            visible[e] = cross(hull.get(e), hull.get((e + 1) % n), p) < -crossEps;
        }
        int start = 0;
        while (!(visible[start] && !visible[(start + n - 1) % n])) {
            start++;
        }
        int count = 0;
        while (visible[(start + count) % n]) {
            int u = hull.get((start + count) % n);
            int v = hull.get((start + count + 1) % n);
            triangles.add(new int[] {v, u, p});
            count++;
        }
        List<Integer> next = new ArrayList<>();
        next.add(p);
        for (int i = count; i <= n; i++) {
            next.add(hull.get((start + i) % n));
        }
        hull.clear();
        hull.addAll(next);
    }

    private void legalize() {
        boolean flipped = true;
        for (int pass = 0; flipped && pass < 10_000; pass++) {
            flipped = false;
            for (int i = 0; i < triangles.size(); i++) {
                for (int j = i + 1; j < triangles.size(); j++) {
                    flipped |= flip(i, j);
                }
            }
        }
    }

    private boolean flip(int i, int j) {
        int[] s = triangles.get(i);
        int[] t = triangles.get(j);
        for (int e = 0; e < 3; e++) {
            int u = s[e];
            int v = s[(e + 1) % 3];
            int c = s[(e + 2) % 3];
            for (int f = 0; f < 3; f++) {
                if (t[f] != v || t[(f + 1) % 3] != u) {
                    continue;
                }
                int d = t[(f + 2) % 3];
                if (inCircle(u, v, c, d) > circleEps && cross(c, u, d) > crossEps && cross(d, v, c) > crossEps) {
                    triangles.set(i, new int[] {c, u, d});
                    triangles.set(j, new int[] {d, v, c});
                    return true;
                }
            }
        }
        return false;
    }

    /** Positiv, wenn {@code d} im Umkreis des CCW-Dreiecks {@code a, b, c} liegt. */
    private double inCircle(int a, int b, int c, int d) {
        double ax = (double) samples.get(a).x() - samples.get(d).x();
        double ay = (double) samples.get(a).y() - samples.get(d).y();
        double bx = (double) samples.get(b).x() - samples.get(d).x();
        double by = (double) samples.get(b).y() - samples.get(d).y();
        double cx = (double) samples.get(c).x() - samples.get(d).x();
        double cy = (double) samples.get(c).y() - samples.get(d).y();
        return (ax * ax + ay * ay) * (bx * cy - cx * by) - (bx * bx + by * by) * (ax * cy - cx * ay)
                + (cx * cx + cy * cy) * (ax * by - bx * ay);
    }

    /** Gewichtetes Mischen mehrerer Clips; gemeinsam mit {@link BlendSpace1D}. */
    static final class Mixer {
        private final SkeletonAsset skeleton;
        private final PoseBuffer scratch;
        private final float[] block;
        private final float[] sum;
        private PoseSource single;
        private int used;

        Mixer(SkeletonAsset skeleton) {
            this.skeleton = skeleton;
            this.scratch = new PoseBuffer(skeleton, 1);
            this.block = new float[scratch.poseStride()];
            this.sum = new float[scratch.poseStride()];
        }

        void check(PoseSource clip) {
            if (clip.boneCount() != skeleton.boneCount()) {
                throw new IllegalArgumentException("Clip passt nicht zum Skelett");
            }
        }

        void begin() {
            used = 0;
        }

        void add(PoseSource clip, double weight, float phase) {
            if (weight <= 0.0) {
                return;
            }
            if (used == 0) {
                single = clip;
                Arrays.fill(sum, 0f);
            }
            used++;
            clip.sample(phase * clip.duration(), scratch, 0);
            scratch.readBlock(0, block, 0);
            int bs = scratch.boneStride();
            float w = (float) weight;
            for (int b = 0; b < bs; b++) {
                float dot = 0f;
                for (int ch = PoseBuffer.QX; ch <= PoseBuffer.QW; ch++) {
                    dot += sum[ch * bs + b] * block[ch * bs + b];
                }
                for (int ch = 0; ch < PoseBuffer.FLOATS_PER_BONE; ch++) {
                    boolean flip = dot < 0f && ch >= PoseBuffer.QX && ch <= PoseBuffer.QW;
                    sum[ch * bs + b] += block[ch * bs + b] * (flip ? -w : w);
                }
            }
        }

        void finish(float phase, PoseBuffer out, int pose) {
            if (used == 1) {
                single.sample(phase * single.duration(), out, pose);
                return;
            }
            int bs = scratch.boneStride();
            for (int b = 0; b < bs; b++) {
                float len2 = 0f;
                for (int ch = PoseBuffer.QX; ch <= PoseBuffer.QW; ch++) {
                    len2 += sum[ch * bs + b] * sum[ch * bs + b];
                }
                float inv = len2 > 1e-20f ? (float) (1.0 / Math.sqrt(len2)) : 0f;
                for (int ch = PoseBuffer.QX; ch <= PoseBuffer.QW; ch++) {
                    sum[ch * bs + b] *= inv;
                }
            }
            out.writeBlock(pose, sum, 0);
        }
    }
}
