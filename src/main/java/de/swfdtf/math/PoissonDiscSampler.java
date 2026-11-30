package de.swfdtf.math;

import java.util.Arrays;

/**
 * Bridson-Poisson-Disc-Sampler ({@code #4447}): Blau-Rausch-Punktverteilung in 2D und 3D mit räumlichem Hash-Grid und
 * variabler Mindestdistanz-Funktion (z. B. dichter Wald im Tal, lichter Bestand am Hang).
 *
 * <p>Abstandsregel (symmetrisch): zwei Punkte {@code a, b} erfüllen {@code |a − b| ≥ max(r(a), r(b))}, wobei
 * {@code r} die auf {@code [rMin, rMax]} geklemmte Radiusfunktion ist. Das Grid hat die Zellkante
 * {@code rMin/√d}; damit liegt höchstens ein Punkt pro Zelle, und eine Nachbarschaft von
 * {@code ceil(rMax / Zellkante)} Zellen deckt jeden möglichen Konflikt ab.</p>
 *
 * <p>Ablauf nach Bridson (2007): {@code k} Kandidaten um einen aktiven Punkt, danach Deaktivierung. In 2D in der
 * Roberts-Variante (Kandidaten auf dem Ring {@code r(p)·1,0001} bei gleichmäßig verteilten Winkeln ab zufälligem
 * Start; ist der lokale Radius am Kandidaten größer, wird er auf dessen Ring geschoben), in 3D zufällig in der
 * Kugelschale {@code [r, 2r]}. Der aktive Punkt wird LIFO gewählt (zuletzt eingefügt): die Front bleibt räumlich
 * zusammenhängend und das Grid im L1-Cache – Faktor ~3 schneller als zufällige Wahl bei gleicher Abstandsgarantie.
 * Das 2D-Grid speichert Koordinaten und Radius² direkt; leere Zellen liegen im Unendlichen, wodurch die
 * Nachbarprüfung je Zeile verzweigungsfrei ist (Zeilen von innen nach außen, früher Abbruch).
 * Zufall: eingebetteter SplitMix64 (deterministisch pro Seed).</p>
 */
public final class PoissonDiscSampler {

    /** Radiusfunktion in 2D. */
    @FunctionalInterface
    public interface RadiusField2D {
        /**
         * Lokale Mindestdistanz am Ort.
         *
         * @param x Position X
         * @param y Position Y
         * @return Radius (wird auf {@code [rMin, rMax]} geklemmt)
         */
        float radius(float x, float y);
    }

    /** Radiusfunktion in 3D. */
    @FunctionalInterface
    public interface RadiusField3D {
        /**
         * Lokale Mindestdistanz am Ort.
         *
         * @param x Position X
         * @param y Position Y
         * @param z Position Z
         * @return Radius (wird auf {@code [rMin, rMax]} geklemmt)
         */
        float radius(float x, float y, float z);
    }

    /** Standardanzahl Kandidaten pro aktivem Punkt (Roberts-Variante; klassisch nach Bridson: 30). */
    public static final int DEFAULT_CANDIDATES = 12;

    private static final float TWO_PI = (float) (2.0 * Math.PI);
    private static final int DIRECTION_BITS = 12;
    private static final int DIRECTION_COUNT = 1 << DIRECTION_BITS;
    /** Kandidatenabstand knapp außerhalb des Radius (Roberts-Variante: dichteste Packung bei wenigen Versuchen). */
    private static final float RING = 1.0001f;
    /** Gleichverteilte Einheitsrichtungen {@code (cos, sin)} statt Trigonometrie pro Kandidat. */
    private static final float[] DIRECTIONS_2D = new float[2 * DIRECTION_COUNT];

    static {
        for (int i = 0; i < DIRECTION_COUNT; i++) {
            double a = (i + 0.5) * (2.0 * Math.PI / DIRECTION_COUNT);
            DIRECTIONS_2D[2 * i] = (float) Math.cos(a);
            DIRECTIONS_2D[2 * i + 1] = (float) Math.sin(a);
        }
    }

    /** Sicherheitsfaktor gegen Rundung: garantiert strikt höchstens einen Punkt pro Zelle. */
    private static final float CELL_SHRINK = 0.999f;

    private final long seed;
    private final int candidates;
    private long rng;

    /**
     * Erzeugt einen Sampler.
     *
     * @param seed Zufalls-Seed (gleicher Seed ⇒ gleiche Punkte)
     * @param candidates Kandidaten pro aktivem Punkt (1–4096, Standard {@link #DEFAULT_CANDIDATES})
     * @throws IllegalArgumentException bei ungültiger Kandidatenzahl
     */
    public PoissonDiscSampler(long seed, int candidates) {
        if (candidates <= 0 || candidates > DIRECTION_COUNT) {
            throw new IllegalArgumentException("candidates must be in [1, " + DIRECTION_COUNT + "]: " + candidates);
        }
        this.seed = seed;
        this.candidates = candidates;
    }

    /**
     * Streut bis zu {@code maxPoints} Punkte im Rechteck {@code [0, width) × [0, height)}.
     *
     * @param width Gebietsbreite (&gt; 0)
     * @param height Gebietshöhe (&gt; 0)
     * @param rMin kleinster erlaubter Radius (&gt; 0)
     * @param rMax größter erlaubter Radius (&ge; {@code rMin})
     * @param field Radiusfunktion
     * @param maxPoints Obergrenze der Punktzahl
     * @param outXy Ausgabe {@code x0, y0, x1, y1, …} (Länge &ge; {@code 2·maxPoints})
     * @param outRadius optionale Ausgabe der geklemmten Radien (Länge &ge; {@code maxPoints}) oder {@code null}
     * @return Anzahl erzeugter Punkte
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public int sample2D(float width, float height, float rMin, float rMax, RadiusField2D field, int maxPoints,
                        float[] outXy, float[] outRadius) {
        validate(width, height, 1f, rMin, rMax, maxPoints, outXy.length, 2, outRadius);
        if (maxPoints == 0) {
            return 0;
        }
        rng = seed;
        float cell = rMin / (float) Math.sqrt(2.0) * CELL_SHRINK;
        float inv = 1f / cell;
        int gw = (int) Math.ceil(width * inv);
        int gh = (int) Math.ceil(height * inv);
        int reach = (int) Math.ceil(rMax * inv);
        // Das Grid speichert Koordinaten und Radius² direkt (keine Indirektion); leere Zellen liegen unendlich fern,
        // sodass die Nachbarprüfung ohne datenabhängige Sprünge auskommt.
        int cells = Math.multiplyExact(gw, gh);
        float[] cellX = new float[cells];
        float[] cellY = new float[cells];
        float[] cellR2 = new float[cells];
        Arrays.fill(cellX, Float.POSITIVE_INFINITY);
        Arrays.fill(cellY, Float.POSITIVE_INFINITY);
        float[] xs = new float[maxPoints];
        float[] ys = new float[maxPoints];
        float[] radius = new float[maxPoints];
        int[] active = new int[maxPoints];
        xs[0] = nextFloat() * width;
        ys[0] = nextFloat() * height;
        radius[0] = clamp(field.radius(xs[0], ys[0]), rMin, rMax);
        int c0 = cellIndex(xs[0], inv, gw) + cellIndex(ys[0], inv, gh) * gw;
        cellX[c0] = xs[0];
        cellY[c0] = ys[0];
        cellR2[c0] = radius[0] * radius[0];
        int count = 1;
        active[0] = 0;
        int activeCount = 1;
        int step = DIRECTION_COUNT / candidates;
        while (activeCount > 0 && count < maxPoints) {
            int slot = activeCount - 1;
            int p = active[slot];
            float px = xs[p];
            float py = ys[p];
            float rp = radius[p];
            int dir = (int) (nextLong() >>> (64 - DIRECTION_BITS));
            boolean placed = false;
            for (int k = 0; k < candidates; k++, dir += step) {
                int d = (dir & (DIRECTION_COUNT - 1)) << 1;
                float ux = DIRECTIONS_2D[d];
                float uy = DIRECTIONS_2D[d + 1];
                float dist = rp * RING;
                float cx = px + dist * ux;
                float cy = py + dist * uy;
                float rc = clamp(field.radius(cx, cy), rMin, rMax);
                if (rc > rp) {
                    // Größerer lokaler Radius: Kandidat auf dessen Ring schieben und neu bewerten.
                    dist = rc * RING;
                    cx = px + dist * ux;
                    cy = py + dist * uy;
                    rc = clamp(field.radius(cx, cy), rMin, rMax);
                }
                if (!(cx >= 0f && cy >= 0f && cx < width && cy < height)) {
                    continue;
                }
                int gx = cellIndex(cx, inv, gw);
                int gy = cellIndex(cy, inv, gh);
                if (!fits2D(cellX, cellY, cellR2, gw, gh, gx, gy, reach, cx, cy, rc * rc)) {
                    continue;
                }
                xs[count] = cx;
                ys[count] = cy;
                radius[count] = rc;
                int ci = gx + gy * gw;
                cellX[ci] = cx;
                cellY[ci] = cy;
                cellR2[ci] = rc * rc;
                active[activeCount++] = count;
                count++;
                placed = true;
                break;
            }
            if (!placed) {
                active[slot] = active[--activeCount];
            }
        }
        for (int i = 0; i < count; i++) {
            outXy[2 * i] = xs[i];
            outXy[2 * i + 1] = ys[i];
        }
        if (outRadius != null) {
            System.arraycopy(radius, 0, outRadius, 0, count);
        }
        return count;
    }

    /**
     * Streut bis zu {@code maxPoints} Punkte im Quader {@code [0, width) × [0, height) × [0, depth)}.
     *
     * @param width Ausdehnung X (&gt; 0)
     * @param height Ausdehnung Y (&gt; 0)
     * @param depth Ausdehnung Z (&gt; 0)
     * @param rMin kleinster erlaubter Radius (&gt; 0)
     * @param rMax größter erlaubter Radius (&ge; {@code rMin})
     * @param field Radiusfunktion
     * @param maxPoints Obergrenze der Punktzahl
     * @param outXyz Ausgabe {@code x0, y0, z0, …} (Länge &ge; {@code 3·maxPoints})
     * @param outRadius optionale Ausgabe der geklemmten Radien (Länge &ge; {@code maxPoints}) oder {@code null}
     * @return Anzahl erzeugter Punkte
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public int sample3D(float width, float height, float depth, float rMin, float rMax, RadiusField3D field,
                        int maxPoints, float[] outXyz, float[] outRadius) {
        validate(width, height, depth, rMin, rMax, maxPoints, outXyz.length, 3, outRadius);
        rng = seed;
        float cell = rMin / (float) Math.sqrt(3.0) * CELL_SHRINK;
        float inv = 1f / cell;
        int gw = (int) Math.ceil(width * inv);
        int gh = (int) Math.ceil(height * inv);
        int gd = (int) Math.ceil(depth * inv);
        int reach = (int) Math.ceil(rMax * inv);
        int[] grid = new int[Math.multiplyExact(Math.multiplyExact(gw, gh), gd)];
        Arrays.fill(grid, -1);
        float[] radius = outRadius != null ? outRadius : new float[maxPoints];
        int[] active = new int[maxPoints];
        if (maxPoints == 0) {
            return 0;
        }
        outXyz[0] = nextFloat() * width;
        outXyz[1] = nextFloat() * height;
        outXyz[2] = nextFloat() * depth;
        radius[0] = clamp(field.radius(outXyz[0], outXyz[1], outXyz[2]), rMin, rMax);
        grid[cellIndex(outXyz[0], inv, gw) + (cellIndex(outXyz[1], inv, gh)
                + cellIndex(outXyz[2], inv, gd) * gh) * gw] = 0;
        int count = 1;
        active[0] = 0;
        int activeCount = 1;
        while (activeCount > 0 && count < maxPoints) {
            int slot = activeCount - 1;
            int p = active[slot];
            float rp = radius[p];
            boolean placed = false;
            for (int k = 0; k < candidates; k++) {
                // Gleichverteilte Richtung (Archimedes) und Abstand in der Kugelschale [r, 2r].
                float uz = 2f * nextFloat() - 1f;
                float phi = nextFloat() * TWO_PI;
                float s = (float) Math.sqrt(1f - uz * uz);
                float dist = rp * (float) Math.cbrt(1f + 7f * nextFloat());
                float cx = outXyz[3 * p] + dist * s * (float) Math.cos(phi);
                float cy = outXyz[3 * p + 1] + dist * s * (float) Math.sin(phi);
                float cz = outXyz[3 * p + 2] + dist * uz;
                if (cx < 0f || cy < 0f || cz < 0f || cx >= width || cy >= height || cz >= depth) {
                    continue;
                }
                float rc = clamp(field.radius(cx, cy, cz), rMin, rMax);
                int gx = cellIndex(cx, inv, gw);
                int gy = cellIndex(cy, inv, gh);
                int gz = cellIndex(cz, inv, gd);
                if (!fits3D(grid, gw, gh, gd, gx, gy, gz, reach, outXyz, radius, cx, cy, cz, rc)) {
                    continue;
                }
                outXyz[3 * count] = cx;
                outXyz[3 * count + 1] = cy;
                outXyz[3 * count + 2] = cz;
                radius[count] = rc;
                grid[gx + (gy + gz * gh) * gw] = count;
                active[activeCount++] = count;
                count++;
                placed = true;
                break;
            }
            if (!placed) {
                active[slot] = active[--activeCount];
            }
        }
        return count;
    }

    private static boolean fits2D(float[] cellX, float[] cellY, float[] cellR2, int gw, int gh, int gx, int gy,
                                  int reach, float cx, float cy, float rc2) {
        int x0 = Math.max(0, gx - reach);
        int x1 = Math.min(gw - 1, gx + reach);
        // Zeilen von innen nach außen: Konflikte liegen fast immer nahe, abgelehnte Kandidaten enden früh.
        for (int o = 0; o <= 2 * reach; o++) {
            int y = gy + ((o & 1) == 0 ? o >> 1 : -((o + 1) >> 1));
            if (y < 0 || y >= gh) {
                continue;
            }
            int row = y * gw;
            boolean conflict = false;
            for (int i = row + x0, end = row + x1; i <= end; i++) {
                float dx = cellX[i] - cx;
                float dy = cellY[i] - cy;
                float d2 = dx * dx + dy * dy;
                conflict |= (d2 < rc2) | (d2 < cellR2[i]);
            }
            if (conflict) {
                return false;
            }
        }
        return true;
    }

    private static boolean fits3D(int[] grid, int gw, int gh, int gd, int gx, int gy, int gz, int reach, float[] xyz,
                                  float[] radius, float cx, float cy, float cz, float rc) {
        int x0 = Math.max(0, gx - reach);
        int x1 = Math.min(gw - 1, gx + reach);
        int y0 = Math.max(0, gy - reach);
        int y1 = Math.min(gh - 1, gy + reach);
        int z0 = Math.max(0, gz - reach);
        int z1 = Math.min(gd - 1, gz + reach);
        for (int z = z0; z <= z1; z++) {
            for (int y = y0; y <= y1; y++) {
                int row = (y + z * gh) * gw;
                for (int x = x0; x <= x1; x++) {
                    int q = grid[row + x];
                    if (q >= 0) {
                        float dx = xyz[3 * q] - cx;
                        float dy = xyz[3 * q + 1] - cy;
                        float dz = xyz[3 * q + 2] - cz;
                        float r = Math.max(rc, radius[q]);
                        if (dx * dx + dy * dy + dz * dz < r * r) {
                            return false;
                        }
                    }
                }
            }
        }
        return true;
    }

    private static void validate(float w, float h, float d, float rMin, float rMax, int maxPoints, int outLength,
                                 int dims, float[] outRadius) {
        if (!(w > 0f) || !(h > 0f) || !(d > 0f)) {
            throw new IllegalArgumentException("domain extents must be > 0");
        }
        if (!(rMin > 0f) || !(rMax >= rMin) || Float.isInfinite(rMax)) {
            throw new IllegalArgumentException("require 0 < rMin <= rMax < inf: " + rMin + ", " + rMax);
        }
        if (maxPoints < 0 || outLength < (long) dims * maxPoints) {
            throw new IllegalArgumentException("output too small for " + maxPoints + " points");
        }
        if (outRadius != null && outRadius.length < maxPoints) {
            throw new IllegalArgumentException("radius output too small for " + maxPoints + " points");
        }
    }

    private static int cellIndex(float v, float inv, int cells) {
        return Math.min(cells - 1, (int) (v * inv));
    }

    private static float clamp(float r, float rMin, float rMax) {
        // NaN der Radiusfunktion fällt auf rMin zurück, damit die Abstandsgarantie nie verloren geht.
        return r >= rMin ? (r <= rMax ? r : rMax) : rMin;
    }

    private long nextLong() {
        rng += SplitMix64.GOLDEN_GAMMA;
        return SplitMix64.mix64(rng);
    }

    private float nextFloat() {
        return (nextLong() >>> 40) * 0x1.0p-24f;
    }
}
