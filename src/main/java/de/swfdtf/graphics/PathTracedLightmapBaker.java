package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Progressiver Pfadtracing-Lightmapper ({@code #4643}) auf CPU-Basis (reines Java, parallel über Texel): Berechnet je
 * Lightmap-Texel die einfallende, kosinusgewichtete Strahldichte {@code E/π} (albedo-unabhängig) über eine
 * {@link LightmapBvh} mit Russian Roulette und direkter Lichtabtastung (Next Event Estimation) an Flächenlichtern.
 * Samples werden progressiv akkumuliert ({@link #accumulate}), bis die Ziel-Varianz erreicht ist
 * ({@link #bakeUntil}). Die erste Bounce-Richtung stammt aus einer je Texel Owen-skalierten, indexgemischten
 * Sobol-(0,2)-Folge, die Lichtproben sind geschichtet, alle weiteren Zufallszahlen kommen aus einem Hash — das
 * Ergebnis ist deterministisch und unabhängig von der Thread-Zahl. Ein Sample kann mehrere Pfade enthalten
 * ({@code pathsPerSample}, Branched Path Tracing).
 *
 * <p><b>Einschränkung:</b> Es läuft kein Compute-Shader — OpenGL 4.1 (macOS) kennt keine Compute-Shader. Die
 * Algorithmik (BVH-Traversierung, Russian Roulette, Akkumulation) entspricht der GPU-Variante, ist aber nur als
 * Java-Referenz implementiert.</p>
 */
public final class PathTracedLightmapBaker {

    /**
     * Beidseitig diffuse Parallelogramm-Fläche.
     *
     * @param name Name
     * @param origin Ursprung (3)
     * @param edgeU erste Kante (3)
     * @param edgeV zweite Kante (3)
     * @param albedo diffuse Reflexion RGB (3)
     * @param emission Strahldichte RGB (3); alles 0 = keine Lichtquelle
     * @param baked {@code true}, wenn die Fläche Lightmap-Texel erhält
     * @param normal Einheitsnormale (3)
     */
    public record Surface(String name, double[] origin, double[] edgeU, double[] edgeV, double[] albedo,
                          double[] emission, boolean baked, double[] normal) {

        /**
         * Erzeugt eine Fläche, deren Normale zur Referenzseite zeigt (bzw. von ihr weg).
         *
         * @param name Name
         * @param origin Ursprung
         * @param edgeU erste Kante
         * @param edgeV zweite Kante
         * @param albedo Albedo RGB
         * @param emission Emission RGB
         * @param baked mit Lightmap
         * @param reference Referenzpunkt (3)
         * @param towardReference {@code true}: Normale zeigt zum Referenzpunkt, sonst von ihm weg
         * @return Fläche
         */
        public static Surface of(String name, double[] origin, double[] edgeU, double[] edgeV, double[] albedo,
                                 double[] emission, boolean baked, double[] reference, boolean towardReference) {
            double[] n = cross(edgeU, edgeV);
            double len = Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]);
            double side = n[0] * (reference[0] - origin[0]) + n[1] * (reference[1] - origin[1])
                    + n[2] * (reference[2] - origin[2]);
            double sign = (side >= 0) == towardReference ? 1.0 : -1.0;
            return new Surface(name, origin, edgeU, edgeV, albedo, emission, baked,
                    new double[] {sign * n[0] / len, sign * n[1] / len, sign * n[2] / len});
        }

        /**
         * Liefert den Flächeninhalt.
         *
         * @return Fläche
         */
        public double area() {
            double[] n = cross(edgeU, edgeV);
            return Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]);
        }

        boolean emissive() {
            return emission[0] > 0 || emission[1] > 0 || emission[2] > 0;
        }
    }

    private static final double EPS = 1e-5;
    /** Zahl der Schattenstrahlen (Lichtproben, in u geschichtet) am Start und an den ersten Treffern. */
    private static final int[] NEE_SAMPLES = {8, 16, 8, 4};

    private final List<Surface> surfaces;
    private final int texelsPerSide;
    private final boolean russianRoulette;
    private final int maxDepth;
    private final int pathsPerSample;
    private final long seed;
    private final LightmapBvh bvh;
    private final List<Integer> bakedSurfaces = new ArrayList<>();
    private final List<Integer> lights = new ArrayList<>();
    private final double lightArea;
    private final int texels;
    private final double[] sum;
    private final double[] sumLum;
    private final double[] sumLum2;
    private int spp;

    /**
     * Erzeugt den Baker.
     *
     * @param surfaces Szene (Fläche {@code i} belegt die Dreiecke {@code 2i} und {@code 2i+1})
     * @param texelsPerSide Texel je Seite und gebackener Fläche
     * @param russianRoulette Russian Roulette ab dem dritten Bounce (sonst feste Tiefe {@code maxDepth})
     * @param maxDepth maximale Zahl der Bounces
     * @param pathsPerSample Pfade je Sample (Branched Path Tracing: gemeinsam geschichtete erste Richtungen, Mittelwert
     *                       der Pfade); 1 = klassisch ein Pfad je Sample
     * @param seed Zufallsstartwert
     */
    public PathTracedLightmapBaker(List<Surface> surfaces, int texelsPerSide, boolean russianRoulette,
                                   int maxDepth, int pathsPerSample, long seed) {
        this.surfaces = List.copyOf(surfaces);
        this.texelsPerSide = texelsPerSide;
        this.russianRoulette = russianRoulette;
        this.maxDepth = maxDepth;
        this.pathsPerSample = Math.max(1, pathsPerSample);
        this.seed = seed;
        double[] tris = new double[this.surfaces.size() * 18];
        double total = 0;
        for (int i = 0; i < this.surfaces.size(); i++) {
            Surface s = this.surfaces.get(i);
            double[] p1 = add(s.origin(), s.edgeU());
            double[] p2 = add(s.origin(), s.edgeV());
            double[] p3 = add(p1, s.edgeV());
            System.arraycopy(s.origin(), 0, tris, i * 18, 3);
            System.arraycopy(p1, 0, tris, i * 18 + 3, 3);
            System.arraycopy(p3, 0, tris, i * 18 + 6, 3);
            System.arraycopy(s.origin(), 0, tris, i * 18 + 9, 3);
            System.arraycopy(p3, 0, tris, i * 18 + 12, 3);
            System.arraycopy(p2, 0, tris, i * 18 + 15, 3);
            if (s.baked()) {
                bakedSurfaces.add(i);
            }
            if (s.emissive()) {
                lights.add(i);
                total += s.area();
            }
        }
        if (lights.isEmpty()) {
            throw new IllegalArgumentException("Szene ohne Lichtquelle");
        }
        this.lightArea = total;
        this.bvh = new LightmapBvh(tris);
        this.texels = bakedSurfaces.size() * texelsPerSide * texelsPerSide;
        this.sum = new double[texels * 3];
        this.sumLum = new double[texels];
        this.sumLum2 = new double[texels];
    }

    /**
     * Erzeugt die Cornell-Box (Raum [0,1]³, rote linke und grüne rechte Wand, Deckenlicht, hohe und niedrige Box).
     *
     * @return Flächenliste (Lichtquelle als letzte Fläche, ohne Lightmap)
     */
    public static List<Surface> cornellBox() {
        double[] white = {0.725, 0.71, 0.68};
        double[] red = {0.63, 0.065, 0.05};
        double[] green = {0.14, 0.45, 0.091};
        double[] none = {0, 0, 0};
        double[] center = {0.5, 0.5, 0.5};
        List<Surface> s = new ArrayList<>();
        s.add(Surface.of("floor", new double[] {0, 0, 0}, new double[] {1, 0, 0}, new double[] {0, 0, 1}, white, none,
                true, center, true));
        s.add(Surface.of("ceiling", new double[] {0, 1, 0}, new double[] {1, 0, 0}, new double[] {0, 0, 1}, white,
                none, true, center, true));
        s.add(Surface.of("back", new double[] {0, 0, 0}, new double[] {1, 0, 0}, new double[] {0, 1, 0}, white, none,
                true, center, true));
        s.add(Surface.of("left", new double[] {0, 0, 0}, new double[] {0, 1, 0}, new double[] {0, 0, 1}, red, none,
                true, center, true));
        s.add(Surface.of("right", new double[] {1, 0, 0}, new double[] {0, 1, 0}, new double[] {0, 0, 1}, green, none,
                true, center, true));
        addBox(s, 0.32, 0.35, 0.14, 0.6, 0.14, Math.toRadians(18), white);
        addBox(s, 0.68, 0.62, 0.14, 0.28, 0.14, Math.toRadians(-17), white);
        s.add(Surface.of("light", new double[] {0.35, 0.999, 0.35}, new double[] {0.3, 0, 0},
                new double[] {0, 0, 0.3}, none, new double[] {18, 15, 10}, false, center, true));
        return s;
    }

    private static void addBox(List<Surface> out, double cx, double cz, double hx, double h, double hz, double angle,
                               double[] albedo) {
        double[] ax = {Math.cos(angle), 0, -Math.sin(angle)};
        double[] az = {Math.sin(angle), 0, Math.cos(angle)};
        double[] none = {0, 0, 0};
        double[] ref = {cx, h / 2, cz};
        double[] base = {cx - hx * ax[0] - hz * az[0], 0, cz - hx * ax[2] - hz * az[2]};
        double[] ux = {2 * hx * ax[0], 0, 2 * hx * ax[2]};
        double[] uz = {2 * hz * az[0], 0, 2 * hz * az[2]};
        double[] up = {0, h, 0};
        String id = "box@" + cx;
        out.add(Surface.of(id + "/top", add(base, up), ux, uz, albedo, none, true, ref, false));
        out.add(Surface.of(id + "/-z", base, ux, up, albedo, none, true, ref, false));
        out.add(Surface.of(id + "/-x", base, uz, up, albedo, none, true, ref, false));
        out.add(Surface.of(id + "/+z", add(base, uz), ux, up, albedo, none, true, ref, false));
        out.add(Surface.of(id + "/+x", add(base, ux), uz, up, albedo, none, true, ref, false));
    }

    private static double[] add(double[] a, double[] b) {
        return new double[] {a[0] + b[0], a[1] + b[1], a[2] + b[2]};
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static long mix(long z0) {
        long z = z0 + 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    private static int lkPermutation(int x0, int seed) {
        int x = x0 + seed;
        x ^= x * 0x6c50b47c;
        x ^= x * 0xb82f1e52;
        x ^= x * 0xc7afe638;
        x ^= x * 0x8d22f6e6;
        return x;
    }

    private static int nestedScramble(int x, int seed) {
        return Integer.reverse(lkPermutation(Integer.reverse(x), seed));
    }

    /**
     * Owen-skalierte, indexgemischte Sobol-(0,2)-Folge (Burley 2020): Jedes 2D-Paar ist für jede
     * Zweierpotenz-Sampleanzahl gleichmäßig geschichtet und zwischen Paaren und Texeln unkorreliert.
     */
    private double[] sobolPair(long texel, int index, int pair) {
        int base = (int) mix(seed ^ mix(texel * 31 + pair));
        int i = nestedScramble(index, base);
        int x = Integer.reverse(i);
        int y = 0;
        int v = 1 << 31;
        for (int bits = i; bits != 0; bits >>>= 1) {
            if ((bits & 1) != 0) {
                y ^= v;
            }
            v ^= v >>> 1;
        }
        x = nestedScramble(x, base * 0x9E3779B1 + 1);
        y = nestedScramble(y, base * 0x85EBCA6B + 2);
        return new double[] {(x >>> 8) * 0x1.0p-24, (y >>> 8) * 0x1.0p-24};
    }

    private double rnd(long texel, long sample, int dim) {
        long h = mix(seed ^ mix(texel * 0x9E3779B97F4A7C15L + dim) ^ mix(sample * 0xD1B54A32D192ED03L + dim));
        return (h >>> 11) * 0x1.0p-53;
    }

    /**
     * Liefert die Zahl der Texel in der Lightmap.
     *
     * @return Texelzahl
     */
    public int texelCount() {
        return texels;
    }

    /**
     * Liefert die Atlasbreite (gebackene Flächen nebeneinander).
     *
     * @return Breite in Texeln
     */
    public int atlasWidth() {
        return bakedSurfaces.size() * texelsPerSide;
    }

    /**
     * Liefert die Atlashöhe.
     *
     * @return Höhe in Texeln
     */
    public int atlasHeight() {
        return texelsPerSide;
    }

    /**
     * Liefert die bisher akkumulierten Samples je Texel.
     *
     * @return Samples pro Pixel (jedes Sample enthält {@link #pathsPerSample()} Pfade)
     */
    public int samplesPerTexel() {
        return spp;
    }

    /**
     * Liefert die Zahl der Pfade je Sample.
     *
     * @return Pfade je Sample
     */
    public int pathsPerSample() {
        return pathsPerSample;
    }

    /**
     * Liefert das Dreiecks-BVH (zu Testzwecken).
     *
     * @return BVH
     */
    public LightmapBvh bvh() {
        return bvh;
    }

    /**
     * Akkumuliert weitere Samples für alle Texel (parallel).
     *
     * @param samples Zahl zusätzlicher Samples je Texel
     */
    public void accumulate(int samples) {
        final int from = spp;
        final int to = spp + samples;
        IntStream.range(0, texels).parallel().forEach(t -> traceTexel(t, from, to));
        spp = to;
    }

    /**
     * Backt progressiv in Blöcken, bis die mittlere relative Standardabweichung des Mittelwerts die Ziel-Varianz
     * unterschreitet oder {@code maxSpp} erreicht ist.
     *
     * @param targetRelativeStdError Ziel für {@link #meanRelativeStdError()}
     * @param batch Samples je Durchlauf
     * @param maxSpp harte Obergrenze der Samples je Texel
     * @return erreichte Samples je Texel
     */
    public int bakeUntil(double targetRelativeStdError, int batch, int maxSpp) {
        while (spp < maxSpp) {
            accumulate(Math.min(batch, maxSpp - spp));
            if (spp >= 2 * batch && meanRelativeStdError() <= targetRelativeStdError) {
                break;
            }
        }
        return spp;
    }

    /**
     * Liefert den Mittelwert der relativen Standardabweichung des Texel-Mittelwerts (aus der Luminanzvarianz).
     *
     * @return relativer Standardfehler; {@code Infinity} vor dem zweiten Sample
     */
    public double meanRelativeStdError() {
        if (spp < 2) {
            return Double.POSITIVE_INFINITY;
        }
        double acc = 0;
        int used = 0;
        for (int t = 0; t < texels; t++) {
            double mean = sumLum[t] / spp;
            if (mean <= 0) {
                continue;
            }
            double var = Math.max(0, (sumLum2[t] / spp - mean * mean) * spp / (spp - 1));
            acc += Math.sqrt(var / spp) / mean;
            used++;
        }
        return used == 0 ? 0 : acc / used;
    }

    /**
     * Liefert das Lightmap-Bild (RGB je Texel, Zeile für Zeile, gebackene Flächen nebeneinander).
     *
     * @return {@code float[atlasWidth * atlasHeight * 3]}
     */
    public float[] image() {
        float[] out = new float[atlasWidth() * atlasHeight() * 3];
        int n = texelsPerSide;
        for (int slot = 0; slot < bakedSurfaces.size(); slot++) {
            for (int ty = 0; ty < n; ty++) {
                for (int tx = 0; tx < n; tx++) {
                    int texel = (slot * n + ty) * n + tx;
                    int px = (ty * atlasWidth() + slot * n + tx) * 3;
                    for (int c = 0; c < 3; c++) {
                        out[px + c] = spp == 0 ? 0f : (float) (sum[texel * 3 + c] / spp);
                    }
                }
            }
        }
        return out;
    }

    /**
     * Relativer RMSE zweier Bilder: {@code sqrt(mean((a-b)²)) / mean(ref)} über alle Kanalwerte.
     *
     * @param image Testbild
     * @param reference Referenzbild
     * @return relativer RMSE (0,01 = 1 %)
     */
    public static double relativeRmse(float[] image, float[] reference) {
        double se = 0;
        double mean = 0;
        for (int i = 0; i < image.length; i++) {
            double d = image[i] - reference[i];
            se += d * d;
            mean += reference[i];
        }
        return Math.sqrt(se / image.length) / (mean / image.length);
    }

    private void traceTexel(int texel, int from, int to) {
        int n = texelsPerSide;
        int slot = texel / (n * n);
        int local = texel % (n * n);
        Surface s = surfaces.get(bakedSurfaces.get(slot));
        double fu = (local % n + 0.5) / n;
        double fv = (local / n + 0.5) / n;
        double[] nrm = s.normal();
        double px = s.origin()[0] + s.edgeU()[0] * fu + s.edgeV()[0] * fv + nrm[0] * EPS;
        double py = s.origin()[1] + s.edgeU()[1] * fu + s.edgeV()[1] * fv + nrm[1] * EPS;
        double pz = s.origin()[2] + s.edgeU()[2] * fu + s.edgeV()[2] * fv + nrm[2] * EPS;
        double[] radiance = new double[3];
        double[] hit = new double[1];
        for (int i = from; i < to; i++) {
            radiance[0] = 0;
            radiance[1] = 0;
            radiance[2] = 0;
            samplePath(texel, i, px, py, pz, nrm, radiance, hit);
            for (int c = 0; c < 3; c++) {
                sum[texel * 3 + c] += radiance[c];
            }
            double lum = 0.2126 * radiance[0] + 0.7152 * radiance[1] + 0.0722 * radiance[2];
            sumLum[texel] += lum;
            sumLum2[texel] += lum * lum;
        }
    }

    /**
     * Ein Sample = {@link #pathsPerSample} Pfade mit gemeinsam geschichteter erster Richtung (Sobol-(0,2)-Folge über
     * alle {@code sample * pathsPerSample + j}); Ergebnis ist der Mittelwert der Pfade.
     */
    private void samplePath(long texel, long sample, double startX, double startY, double startZ, double[] startN,
                            double[] out, double[] hitT) {
        double[] sampleOut = new double[3];
        for (int j = 0; j < pathsPerSample; j++) {
            long index = sample * pathsPerSample + j;
            tracePath(texel, index, startX, startY, startZ, startN, sampleOut, hitT);
        }
        for (int c = 0; c < 3; c++) {
            out[c] += sampleOut[c] / pathsPerSample;
        }
    }

    private void tracePath(long texel, long index, double startX, double startY, double startZ, double[] startN,
                           double[] out, double[] hitT) {
        double px = startX;
        double py = startY;
        double pz = startZ;
        double[] n = startN;
        double[] throughput = {1, 1, 1};
        directLight(px, py, pz, n, throughput, out, texel, index, 0);
        for (int depth = 0; depth < maxDepth; depth++) {
            double[] dir = depth == 0 ? sobolPair(texel, (int) index, 0)
                    : new double[] {rnd(texel, index, 20 + depth * 4), rnd(texel, index, 21 + depth * 4)};
            double[] d = cosineDirection(n, dir[0], dir[1]);
            int tri = bvh.closestHit(px, py, pz, d[0], d[1], d[2], Double.MAX_VALUE, hitT);
            if (tri < 0) {
                return;
            }
            Surface hs = surfaces.get(tri / 2);
            if (hs.emissive()) {
                return;
            }
            double[] hn = hs.normal();
            double sign = hn[0] * d[0] + hn[1] * d[1] + hn[2] * d[2] > 0 ? -1.0 : 1.0;
            n = new double[] {sign * hn[0], sign * hn[1], sign * hn[2]};
            px += d[0] * hitT[0] + n[0] * EPS;
            py += d[1] * hitT[0] + n[1] * EPS;
            pz += d[2] * hitT[0] + n[2] * EPS;
            for (int c = 0; c < 3; c++) {
                throughput[c] *= hs.albedo()[c];
            }
            directLight(px, py, pz, n, throughput, out, texel, index, depth + 1);
            if (russianRoulette && depth >= 2) {
                double p = Math.min(0.95, Math.max(throughput[0], Math.max(throughput[1], throughput[2])));
                if (rnd(texel, index, 22 + depth * 4) > p) {
                    return;
                }
                for (int c = 0; c < 3; c++) {
                    throughput[c] /= p;
                }
            }
        }
    }

    /** Direkte Beleuchtung mit mehreren, in u geschichteten Lichtproben (Splitting an den ersten Treffern). */
    private void directLight(double px, double py, double pz, double[] n, double[] throughput, double[] out,
                             long texel, long sample, int bounce) {
        int k = NEE_SAMPLES[Math.min(bounce, NEE_SAMPLES.length - 1)];
        double[] weighted = {throughput[0] / k, throughput[1] / k, throughput[2] / k};
        for (int j = 0; j < k; j++) {
            int dim = 100 + bounce * 40 + j * 2;
            nextEventEstimation(px, py, pz, n, (j + rnd(texel, sample, dim)) / k, rnd(texel, sample, dim + 1),
                    weighted, out, texel, sample);
        }
    }

    private void nextEventEstimation(double px, double py, double pz, double[] n, double u, double v,
                                     double[] throughput, double[] out, long texel, long sample) {
        int pick = lights.size() == 1 ? 0 : (int) (rnd(texel, sample, 9) * lights.size()) % lights.size();
        Surface light = surfaces.get(lights.get(pick));
        double lx = light.origin()[0] + light.edgeU()[0] * u + light.edgeV()[0] * v;
        double ly = light.origin()[1] + light.edgeU()[1] * u + light.edgeV()[1] * v;
        double lz = light.origin()[2] + light.edgeU()[2] * u + light.edgeV()[2] * v;
        double wx = lx - px;
        double wy = ly - py;
        double wz = lz - pz;
        double dist2 = wx * wx + wy * wy + wz * wz;
        double dist = Math.sqrt(dist2);
        wx /= dist;
        wy /= dist;
        wz /= dist;
        double cosX = n[0] * wx + n[1] * wy + n[2] * wz;
        double[] ln = light.normal();
        double cosL = -(ln[0] * wx + ln[1] * wy + ln[2] * wz);
        if (cosX <= 0 || cosL <= 0) {
            return;
        }
        if (bvh.occluded(px, py, pz, wx, wy, wz, dist - 1e-4)) {
            return;
        }
        double scale = cosX * cosL * lightArea / (Math.PI * dist2);
        for (int c = 0; c < 3; c++) {
            out[c] += throughput[c] * light.emission()[c] * scale;
        }
    }

    private static double[] cosineDirection(double[] n, double u1, double u2) {
        double r = Math.sqrt(u1);
        double phi = 2 * Math.PI * u2;
        double x = r * Math.cos(phi);
        double y = r * Math.sin(phi);
        double z = Math.sqrt(Math.max(0, 1 - u1));
        double[] helper = Math.abs(n[0]) > 0.9 ? new double[] {0, 1, 0} : new double[] {1, 0, 0};
        double[] t = cross(helper, n);
        double tl = Math.sqrt(t[0] * t[0] + t[1] * t[1] + t[2] * t[2]);
        t = new double[] {t[0] / tl, t[1] / tl, t[2] / tl};
        double[] bt = cross(n, t);
        return new double[] {x * t[0] + y * bt[0] + z * n[0], x * t[1] + y * bt[1] + z * n[1],
            x * t[2] + y * bt[2] + z * n[2]};
    }
}
