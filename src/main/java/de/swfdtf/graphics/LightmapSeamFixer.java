package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Lightmap-Seam-Stitching mittels Least-Squares-Optimierung ({@code #4685}).
 *
 * <p>Erkennt geteilte 3D-Kanten, die im Lightmap-UV-Raum auf verschiedenen Chart-Rändern liegen, und löst je
 * Farbkanal (R, G, B) ein dünnbesetztes lineares Gleichungssystem mit konjugierten Gradienten:</p>
 * <pre>
 *   (lambdaData * I + lambdaSmooth * L + lambdaSeam * S^T S) * delta = -lambdaSeam * S^T (S * b)
 * </pre>
 * <p>Dabei ist {@code b} die Ausgangs-Lightmap, {@code delta = x - b} die Korrektur, {@code L} der
 * 4-Nachbarn-Laplace-Operator (erhält innere Helligkeitsverläufe) und {@code S} der bilineare
 * Naht-Differenz-Operator über alle Naht-Abtastpunkte. Das Ergebnis eliminiert sichtbare Luminanzsprünge
 * entlang von UV-Nähten, ohne die übrige Lightmap sichtbar zu verfälschen.</p>
 */
public final class LightmapSeamFixer {

    /** Standardgewicht der Daten-Treue. */
    public static final double DEFAULT_DATA_WEIGHT = 1.0;
    /** Standardgewicht der Gradienten-Glättung. */
    public static final double DEFAULT_SMOOTH_WEIGHT = 4.0;
    /** Standardgewicht der Naht-Angleichung. */
    public static final double DEFAULT_SEAM_WEIGHT = 4000.0;
    /** Standard-Iterationslimit für das CG-Verfahren. */
    public static final int DEFAULT_MAX_ITERATIONS = 300;

    private static final float LUMA_R = 0.2126f;
    private static final float LUMA_G = 0.7152f;
    private static final float LUMA_B = 0.0722f;
    private static final float LUMA_EPSILON = 1e-4f;
    private static final double CG_TOLERANCE = 1e-7;
    private static final float UV_SEAM_THRESHOLD_SQ = 1e-8f;
    private static final double POS_QUANT = 10000.0;

    /**
     * Paar zweier UV-Kanten, die derselben 3D-Kante auf verschiedenen Lightmap-Charts entsprechen.
     *
     * @param u0A Start-U auf Seite A
     * @param v0A Start-V auf Seite A
     * @param u1A End-U auf Seite A
     * @param v1A End-V auf Seite A
     * @param u0B Start-U auf Seite B (entspricht Startpunkt von A in 3D)
     * @param v0B Start-V auf Seite B
     * @param u1B End-U auf Seite B (entspricht Endpunkt von A in 3D)
     * @param v1B End-V auf Seite B
     */
    public record SeamEdge(
            float u0A, float v0A, float u1A, float v1A,
            float u0B, float v0B, float u1B, float v1B
    ) {
    }

    /**
     * Ergebnis des Seam-Stitchings.
     *
     * @param stitchedRgb           korrigierte lineare RGB-Lightmap ({@code width * height * 3})
     * @param maxRelativeDiffBefore maximale relative Luminanzdifferenz entlang der Nähte vor der Korrektur
     * @param maxRelativeDiffAfter  maximale relative Luminanzdifferenz entlang der Nähte nach der Korrektur
     * @param seamSampleCount       Anzahl optimierter Naht-Abtastpunkte
     * @param cgIterations          durchgeführte CG-Iterationen über alle drei Farbkanäle
     */
    public record Result(
            float[] stitchedRgb,
            float maxRelativeDiffBefore,
            float maxRelativeDiffAfter,
            int seamSampleCount,
            int cgIterations
    ) {
        /** Kopiert das Ausgabearray defensiv. */
        public Result {
            stitchedRgb = Objects.requireNonNull(stitchedRgb, "stitchedRgb").clone();
        }

        /**
         * Liefert eine defensive Kopie der korrigierten RGB-Lightmap.
         *
         * @return RGB-Floats ({@code width * height * 3})
         */
        @Override
        public float[] stitchedRgb() {
            return stitchedRgb.clone();
        }
    }

    private record SeamSample(
            int[] idxA, float[] weightA,
            int[] idxB, float[] weightB
    ) {
    }

    private record EdgeHalf(int q0, int q1, float u0, float v0, float u1, float v1) {
    }

    private record PosKey(long x, long y, long z) {
    }

    private final double dataWeight;
    private final double smoothWeight;
    private final double seamWeight;
    private final int maxIterations;

    /**
     * Erzeugt einen {@code LightmapSeamFixer} mit Standardgewichten.
     */
    public LightmapSeamFixer() {
        this(DEFAULT_DATA_WEIGHT, DEFAULT_SMOOTH_WEIGHT, DEFAULT_SEAM_WEIGHT, DEFAULT_MAX_ITERATIONS);
    }

    /**
     * Erzeugt einen {@code LightmapSeamFixer} mit benutzerdefinierten Optimierungsgewichten.
     *
     * @param dataWeight    Gewicht der Originaltreue ({@code > 0})
     * @param smoothWeight  Gewicht der Gradienten-Erhaltung ({@code >= 0})
     * @param seamWeight    Gewicht der Naht-Gleichheitsbedingung ({@code > 0})
     * @param maxIterations maximale CG-Iterationen je Kanal ({@code > 0})
     */
    public LightmapSeamFixer(double dataWeight, double smoothWeight, double seamWeight, int maxIterations) {
        if (dataWeight <= 0.0 || smoothWeight < 0.0 || seamWeight <= 0.0 || maxIterations <= 0) {
            throw new IllegalArgumentException("ungültige Optimierungsparameter");
        }
        this.dataWeight = dataWeight;
        this.smoothWeight = smoothWeight;
        this.seamWeight = seamWeight;
        this.maxIterations = maxIterations;
    }

    /**
     * Extrahiert alle UV-Nahtkantenpaare eines 3D-Meshes: Kanten mit identischen 3D-Endpunkten, deren
     * Lightmap-UVs voneinander abweichen.
     *
     * @param positions Vertex-Positionen ({@code vertexCount * 3})
     * @param uvs       Lightmap-UV-Koordinaten ({@code vertexCount * 2})
     * @param indices   Dreiecksindizes (durch 3 teilbar)
     * @return Liste gefundener Nahtkantenpaare
     */
    public static List<SeamEdge> findSeamEdges(float[] positions, float[] uvs, int[] indices) {
        Objects.requireNonNull(positions, "positions");
        Objects.requireNonNull(uvs, "uvs");
        Objects.requireNonNull(indices, "indices");
        if (positions.length % 3 != 0 || uvs.length % 2 != 0 || indices.length % 3 != 0) {
            throw new IllegalArgumentException("ungültige Mesh-Array-Längen");
        }
        int vertexCount = positions.length / 3;
        if (uvs.length / 2 != vertexCount) {
            throw new IllegalArgumentException("Positions- und UV-Anzahl stimmen nicht überein");
        }

        Map<PosKey, Integer> posIds = new HashMap<>();
        int[] vertPosId = new int[vertexCount];
        int nextPosId = 0;
        for (int i = 0; i < vertexCount; i++) {
            PosKey key = quantizePosition(positions[i * 3], positions[i * 3 + 1], positions[i * 3 + 2]);
            Integer existing = posIds.get(key);
            if (existing == null) {
                existing = nextPosId++;
                posIds.put(key, existing);
            }
            vertPosId[i] = existing;
        }

        Map<Long, List<EdgeHalf>> edgesByPosPair = new HashMap<>();
        for (int t = 0; t < indices.length; t += 3) {
            int[] tri = {indices[t], indices[t + 1], indices[t + 2]};
            for (int e = 0; e < 3; e++) {
                int v0 = tri[e];
                int v1 = tri[(e + 1) % 3];
                int p0 = vertPosId[v0];
                int p1 = vertPosId[v1];
                if (p0 == p1) {
                    continue;
                }
                int lo = Math.min(p0, p1);
                int hi = Math.max(p0, p1);
                long edgeKey = (((long) lo) << 32) | (hi & 0xFFFFFFFFL);
                EdgeHalf half = p0 < p1
                        ? new EdgeHalf(lo, hi, uvs[v0 * 2], uvs[v0 * 2 + 1], uvs[v1 * 2], uvs[v1 * 2 + 1])
                        : new EdgeHalf(lo, hi, uvs[v1 * 2], uvs[v1 * 2 + 1], uvs[v0 * 2], uvs[v0 * 2 + 1]);
                edgesByPosPair.computeIfAbsent(edgeKey, k -> new ArrayList<>()).add(half);
            }
        }

        List<SeamEdge> seams = new ArrayList<>();
        for (List<EdgeHalf> list : edgesByPosPair.values()) {
            if (list.size() < 2) {
                continue;
            }
            for (int i = 0; i < list.size(); i++) {
                EdgeHalf a = list.get(i);
                for (int j = i + 1; j < list.size(); j++) {
                    EdgeHalf b = list.get(j);
                    float d0 = distSq(a.u0(), a.v0(), b.u0(), b.v0());
                    float d1 = distSq(a.u1(), a.v1(), b.u1(), b.v1());
                    if (d0 > UV_SEAM_THRESHOLD_SQ || d1 > UV_SEAM_THRESHOLD_SQ) {
                        seams.add(new SeamEdge(
                                a.u0(), a.v0(), a.u1(), a.v1(),
                                b.u0(), b.v0(), b.u1(), b.v1()));
                    }
                }
            }
        }
        return seams;
    }

    /**
     * Optimiert eine lineare RGB-Lightmap entlang der angegebenen UV-Nahtkanten.
     *
     * @param rgb    Eingangs-Lightmap ({@code width * height * 3})
     * @param width  Breite in Texeln
     * @param height Höhe in Texeln
     * @param seams  UV-Nahtkantenpaare
     * @return Ergebnis mit korrigierter Lightmap und Vorher-/Nachher-Luminanzdifferenz
     */
    public Result stitch(float[] rgb, int width, int height, List<SeamEdge> seams) {
        validateLightmap(rgb, width, height);
        Objects.requireNonNull(seams, "seams");

        List<SeamSample> samples = buildSamples(seams, width, height);
        if (samples.isEmpty()) {
            return new Result(rgb, 0.0f, 0.0f, 0, 0);
        }

        float beforeDiff = measureMaxLuminanceDiff(rgb, samples);
        int texelCount = width * height;
        float[] out = rgb.clone();
        int totalIterations = 0;

        for (int channel = 0; channel < 3; channel++) {
            double[] base = new double[texelCount];
            for (int i = 0; i < texelCount; i++) {
                base[i] = rgb[i * 3 + channel];
            }
            double[] rhs = new double[texelCount];
            for (SeamSample sample : samples) {
                double diff = evalSample(base, sample);
                double scaled = -seamWeight * diff;
                accumulateTransposed(rhs, sample, scaled);
            }
            double[] delta = new double[texelCount];
            totalIterations += solveConjugateGradient(width, height, samples, rhs, delta);
            for (int i = 0; i < texelCount; i++) {
                out[i * 3 + channel] = (float) Math.max(0.0, base[i] + delta[i]);
            }
        }

        float afterDiff = measureMaxLuminanceDiff(out, samples);
        return new Result(out, beforeDiff, afterDiff, samples.size(), totalIterations);
    }

    /**
     * Misst die maximale relative Luminanzdifferenz über alle Nahtkantenpaare.
     *
     * @param rgb    lineare RGB-Lightmap ({@code width * height * 3})
     * @param width  Breite in Texeln
     * @param height Höhe in Texeln
     * @param seams  UV-Nahtkantenpaare
     * @return maximale relative Differenz {@code |L_A - L_B| / max(L_A, L_B, eps)}
     */
    public static float measureMaxSeamLuminanceDiff(float[] rgb, int width, int height, List<SeamEdge> seams) {
        validateLightmap(rgb, width, height);
        Objects.requireNonNull(seams, "seams");
        List<SeamSample> samples = buildSamples(seams, width, height);
        return measureMaxLuminanceDiff(rgb, samples);
    }

    private int solveConjugateGradient(
            int width,
            int height,
            List<SeamSample> samples,
            double[] rhs,
            double[] x
    ) {
        int n = width * height;
        double[] r = Arrays.copyOf(rhs, n);
        double[] p = Arrays.copyOf(r, n);
        double[] ap = new double[n];
        double rr = dot(r, r);
        double initialNorm = Math.sqrt(rr);
        if (initialNorm < CG_TOLERANCE) {
            return 0;
        }
        int iterations = 0;
        for (int iter = 0; iter < maxIterations; iter++) {
            iterations++;
            applySystemMatrix(width, height, samples, p, ap);
            double pap = dot(p, ap);
            if (pap <= 1e-20) {
                break;
            }
            double alpha = rr / pap;
            for (int i = 0; i < n; i++) {
                x[i] += alpha * p[i];
                r[i] -= alpha * ap[i];
            }
            double rrNext = dot(r, r);
            if (Math.sqrt(rrNext) <= CG_TOLERANCE * initialNorm) {
                break;
            }
            double beta = rrNext / rr;
            for (int i = 0; i < n; i++) {
                p[i] = r[i] + beta * p[i];
            }
            rr = rrNext;
        }
        return iterations;
    }

    private void applySystemMatrix(
            int width,
            int height,
            List<SeamSample> samples,
            double[] v,
            double[] out
    ) {
        for (int y = 0; y < height; y++) {
            int row = y * width;
            for (int x = 0; x < width; x++) {
                int i = row + x;
                double center = v[i];
                double lap = 0.0;
                if (x > 0) {
                    lap += center - v[i - 1];
                }
                if (x + 1 < width) {
                    lap += center - v[i + 1];
                }
                if (y > 0) {
                    lap += center - v[i - width];
                }
                if (y + 1 < height) {
                    lap += center - v[i + width];
                }
                out[i] = dataWeight * center + smoothWeight * lap;
            }
        }
        for (SeamSample sample : samples) {
            double diff = evalSample(v, sample);
            accumulateTransposed(out, sample, seamWeight * diff);
        }
    }

    private static double evalSample(double[] values, SeamSample sample) {
        double sum = 0.0;
        for (int k = 0; k < 4; k++) {
            sum += sample.weightA()[k] * values[sample.idxA()[k]];
            sum -= sample.weightB()[k] * values[sample.idxB()[k]];
        }
        return sum;
    }

    private static void accumulateTransposed(double[] target, SeamSample sample, double scale) {
        for (int k = 0; k < 4; k++) {
            target[sample.idxA()[k]] += scale * sample.weightA()[k];
            target[sample.idxB()[k]] -= scale * sample.weightB()[k];
        }
    }

    private static float measureMaxLuminanceDiff(float[] rgb, List<SeamSample> samples) {
        float maxRel = 0.0f;
        for (SeamSample sample : samples) {
            float lumaA = sampleLuminance(rgb, sample.idxA(), sample.weightA());
            float lumaB = sampleLuminance(rgb, sample.idxB(), sample.weightB());
            float denom = Math.max(Math.max(lumaA, lumaB), LUMA_EPSILON);
            float rel = Math.abs(lumaA - lumaB) / denom;
            if (rel > maxRel) {
                maxRel = rel;
            }
        }
        return maxRel;
    }

    private static float sampleLuminance(float[] rgb, int[] idx, float[] weights) {
        float r = 0.0f;
        float g = 0.0f;
        float b = 0.0f;
        for (int k = 0; k < 4; k++) {
            int base = idx[k] * 3;
            float w = weights[k];
            r += w * rgb[base];
            g += w * rgb[base + 1];
            b += w * rgb[base + 2];
        }
        return LUMA_R * r + LUMA_G * g + LUMA_B * b;
    }

    private static List<SeamSample> buildSamples(List<SeamEdge> seams, int width, int height) {
        List<SeamSample> samples = new ArrayList<>();
        for (SeamEdge seam : seams) {
            double lenA = Math.hypot((seam.u1A() - seam.u0A()) * width, (seam.v1A() - seam.v0A()) * height);
            double lenB = Math.hypot((seam.u1B() - seam.u0B()) * width, (seam.v1B() - seam.v0B()) * height);
            int steps = Math.max(2, (int) Math.ceil(Math.max(lenA, lenB) * 2.0));
            for (int s = 0; s <= steps; s++) {
                float t = (float) s / steps;
                float uA = seam.u0A() + (seam.u1A() - seam.u0A()) * t;
                float vA = seam.v0A() + (seam.v1A() - seam.v0A()) * t;
                float uB = seam.u0B() + (seam.u1B() - seam.u0B()) * t;
                float vB = seam.v0B() + (seam.v1B() - seam.v0B()) * t;
                int[] idxA = new int[4];
                float[] weightA = new float[4];
                int[] idxB = new int[4];
                float[] weightB = new float[4];
                bilinearWeights(uA, vA, width, height, idxA, weightA);
                bilinearWeights(uB, vB, width, height, idxB, weightB);
                samples.add(new SeamSample(idxA, weightA, idxB, weightB));
            }
        }
        return samples;
    }

    private static void bilinearWeights(
            float u, float v, int width, int height, int[] idxOut, float[] weightOut
    ) {
        float fx = clamp(u * width - 0.5f, 0.0f, width - 1.0f);
        float fy = clamp(v * height - 0.5f, 0.0f, height - 1.0f);
        int x0 = (int) Math.floor(fx);
        int y0 = (int) Math.floor(fy);
        int x1 = Math.min(x0 + 1, width - 1);
        int y1 = Math.min(y0 + 1, height - 1);
        float tx = fx - x0;
        float ty = fy - y0;

        idxOut[0] = y0 * width + x0;
        idxOut[1] = y0 * width + x1;
        idxOut[2] = y1 * width + x0;
        idxOut[3] = y1 * width + x1;

        weightOut[0] = (1.0f - tx) * (1.0f - ty);
        weightOut[1] = tx * (1.0f - ty);
        weightOut[2] = (1.0f - tx) * ty;
        weightOut[3] = tx * ty;
    }

    private static PosKey quantizePosition(float x, float y, float z) {
        return new PosKey(Math.round(x * POS_QUANT), Math.round(y * POS_QUANT), Math.round(z * POS_QUANT));
    }

    private static float distSq(float u0, float v0, float u1, float v1) {
        float du = u0 - u1;
        float dv = v0 - v1;
        return du * du + dv * dv;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double dot(double[] a, double[] b) {
        double sum = 0.0;
        for (int i = 0; i < a.length; i++) {
            sum += a[i] * b[i];
        }
        return sum;
    }

    private static void validateLightmap(float[] rgb, int width, int height) {
        Objects.requireNonNull(rgb, "rgb");
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Breite und Höhe müssen > 0 sein");
        }
        if (rgb.length != width * height * 3) {
            throw new IllegalArgumentException(
                    "RGB-Array-Länge muss " + (width * height * 3) + " sein, war " + rgb.length);
        }
    }
}
