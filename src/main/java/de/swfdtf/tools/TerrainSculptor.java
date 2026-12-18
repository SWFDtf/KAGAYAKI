package de.swfdtf.tools;

import de.swfdtf.world.TerrainColliderGenerator;

import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ForkJoinTask;
import java.util.stream.IntStream;

/**
 * Pinsel-Engine des Level-Editors für 16-Bit-Heightmaps ({@code #3845}): Raise, Lower, Smooth, Flatten, Ramp und
 * Noise mit einstellbarem Radius, einstellbarer Stärke und Falloff-Kurve.
 *
 * <p>Die Höhen liegen als vorzeichenlose 16-Bit-Werte ({@code 0..65535}) vor und entsprechen
 * {@code 0 .. heightRange} Metern. Ein Strich ({@link #stroke}) verändert nur das Pinselrechteck und aktualisiert im
 * selben Aufruf (1) die Heightmap, (2) die Normalmap ({@code (nx, nz)} je Texel, dieselbe Sobel-Formel wie
 * {@link de.swfdtf.graphics.HeightmapNormals}, nur im Pinselrechteck plus 1 Texel Rand) und (3) die Physik-Collider
 * eines angeschlossenen {@link TerrainColliderGenerator}, dessen Chunks synchron neu gebaut und integriert werden.
 * Zeilen werden parallel bearbeitet.</p>
 *
 * <p>Nicht thread-sicher: ein Editor-Thread ruft {@link #stroke} auf.</p>
 */
public final class TerrainSculptor {

    /** Größte Höhenänderung je Strich bei Stärke 1 für Raise, Lower und Noise (16-Bit-Einheiten). */
    public static final float MAX_STEP = 4096f;

    private static final int MAX = 65535;
    private static final int PARALLEL_ROWS = 48;
    private static final long COLLIDER_TIMEOUT_NANOS = 5_000_000_000L;

    /** Pinselart. */
    public enum Mode {
        /** Hebt das Gelände an. */
        RAISE,
        /** Senkt das Gelände ab. */
        LOWER,
        /** Mischt gegen den 3×3-Mittelwert. */
        SMOOTH,
        /** Mischt gegen eine feste Zielhöhe. */
        FLATTEN,
        /** Mischt gegen eine geneigte Ebene durch die Pinselmitte. */
        RAMP,
        /** Addiert deterministisches Wertrauschen. */
        NOISE
    }

    /** Gewichtskurve von der Pinselmitte ({@code t = 0}) zum Rand ({@code t = 1}). */
    public enum Falloff {
        /** Konstant 1 im ganzen Radius. */
        CONSTANT,
        /** Linear fallend. */
        LINEAR,
        /** Glatt ({@code smoothstep}). */
        SMOOTH,
        /** Kuppelförmig ({@code sqrt(1 − t²)}). */
        SPHERICAL,
        /** Spitz ({@code (1 − t)²}). */
        SHARP;

        /**
         * Gewicht an einer Stelle des Pinsels.
         *
         * @param t Abstand zur Mitte geteilt durch den Radius ({@code 0..1})
         * @return Gewicht {@code 0..1}
         */
        public double weight(double t) {
            if (t >= 1.0) {
                return 0.0;
            }
            return switch (this) {
                case CONSTANT -> 1.0;
                case LINEAR -> 1.0 - t;
                case SMOOTH -> {
                    double u = 1.0 - t;
                    yield u * u * (3.0 - 2.0 * u);
                }
                case SPHERICAL -> Math.sqrt(1.0 - t * t);
                case SHARP -> (1.0 - t) * (1.0 - t);
            };
        }
    }

    /**
     * Pinseleinstellung.
     *
     * @param mode       Pinselart
     * @param radius     Radius in Texeln ({@code > 0})
     * @param strength   Stärke {@code 0..1}
     * @param falloff    Falloff-Kurve
     * @param target     Zielhöhe (16-Bit-Einheiten) für {@link Mode#FLATTEN}, {@code NaN} = Höhe der Pinselmitte
     * @param rampSlope  Steigung für {@link Mode#RAMP} in 16-Bit-Einheiten je Texel
     * @param rampAngle  Steigrichtung für {@link Mode#RAMP} in Radiant (0 = {@code +x})
     * @param noiseScale Merkmalsgröße für {@link Mode#NOISE} in Texeln ({@code > 0})
     * @param noiseSeed  Startwert für {@link Mode#NOISE}
     */
    public record Brush(Mode mode, double radius, double strength, Falloff falloff, double target, double rampSlope,
                        double rampAngle, double noiseScale, long noiseSeed) {

        /**
         * Prüft Radius, Stärke und Rauschgröße.
         *
         * @param mode       Pinselart
         * @param radius     Radius
         * @param strength   Stärke
         * @param falloff    Falloff-Kurve
         * @param target     Zielhöhe
         * @param rampSlope  Steigung
         * @param rampAngle  Richtung
         * @param noiseScale Rauschgröße
         * @param noiseSeed  Startwert
         */
        public Brush {
            Objects.requireNonNull(mode, "mode");
            Objects.requireNonNull(falloff, "falloff");
            if (!(radius > 0.0) || !(strength >= 0.0 && strength <= 1.0) || !(noiseScale > 0.0)) {
                throw new IllegalArgumentException("Pinsel: radius > 0, strength 0..1, noiseScale > 0 nötig");
            }
        }

        /**
         * Pinsel mit Standardwerten für die modusspezifischen Parameter.
         *
         * @param mode     Pinselart
         * @param radius   Radius in Texeln
         * @param strength Stärke {@code 0..1}
         * @param falloff  Falloff-Kurve
         * @return Pinsel
         */
        public static Brush of(Mode mode, double radius, double strength, Falloff falloff) {
            return new Brush(mode, radius, strength, falloff, Double.NaN, 0.0, 0.0, 16.0, 1L);
        }

        /**
         * Kopie mit fester Zielhöhe.
         *
         * @param target Zielhöhe in 16-Bit-Einheiten
         * @return Pinsel
         */
        public Brush withTarget(double target) {
            return new Brush(mode, radius, strength, falloff, target, rampSlope, rampAngle, noiseScale, noiseSeed);
        }

        /**
         * Kopie mit Rampenparametern.
         *
         * @param slope Steigung (16-Bit-Einheiten je Texel)
         * @param angle Richtung in Radiant
         * @return Pinsel
         */
        public Brush withRamp(double slope, double angle) {
            return new Brush(mode, radius, strength, falloff, target, slope, angle, noiseScale, noiseSeed);
        }

        /**
         * Kopie mit Rauschparametern.
         *
         * @param scale Merkmalsgröße in Texeln
         * @param seed  Startwert
         * @return Pinsel
         */
        public Brush withNoise(double scale, long seed) {
            return new Brush(mode, radius, strength, falloff, target, rampSlope, rampAngle, scale, seed);
        }
    }

    /**
     * Ergebnis eines Strichs.
     *
     * @param x0            erste veränderte Spalte
     * @param z0            erste veränderte Zeile
     * @param w             Breite des Pinselrechtecks in Texeln
     * @param h             Höhe des Pinselrechtecks in Texeln
     * @param heightNanos   Zeit für die Heightmap
     * @param normalNanos   Zeit für die Normalmap (läuft nebenläufig zum Collider)
     * @param colliderNanos Zeit für die Physik-Collider ab Ende der Heightmap ({@code 0} ohne Generator)
     * @param totalNanos    Wanduhrzeit des ganzen Strichs (Heightmap, danach Normalmap und Collider nebeneinander)
     */
    public record StrokeResult(int x0, int z0, int w, int h, long heightNanos, long normalNanos, long colliderNanos,
                               long totalNanos) {
    }

    private final int width;
    private final int height;
    private final double spacing;
    private final double heightRange;
    private final short[] heights;
    /** Auf {@code 0..1} normalisierte Kopie der Höhen (Lesequelle der Normalmap, spart Umrechnungen). */
    private final float[] levels;
    private final float[] normals;
    private short[] scratch = new short[0];
    private TerrainColliderGenerator collider;

    /**
     * Erzeugt eine flache Höhenkarte auf Höhe {@code 0} samt passender Normalmap.
     *
     * @param width       Texel in X (mindestens 2)
     * @param height      Texel in Z (mindestens 2)
     * @param spacing     Texelabstand in Metern
     * @param heightRange Höhe in Metern, die dem Wert 65535 entspricht
     */
    public TerrainSculptor(int width, int height, double spacing, double heightRange) {
        if (width < 2 || height < 2 || !(spacing > 0.0) || !(heightRange > 0.0)) {
            throw new IllegalArgumentException("Heightmap: mindestens 2×2 Texel, spacing und heightRange > 0");
        }
        this.width = width;
        this.height = height;
        this.spacing = spacing;
        this.heightRange = heightRange;
        this.heights = new short[Math.multiplyExact(width, height)];
        this.levels = new float[heights.length];
        this.normals = new float[2 * heights.length];
        updateNormals(0, 0, width, height);
    }

    /**
     * Breite in Texeln.
     *
     * @return Texel in X
     */
    public int width() {
        return width;
    }

    /**
     * Höhe in Texeln.
     *
     * @return Texel in Z
     */
    public int height() {
        return height;
    }

    /**
     * Höhe eines Texels als 16-Bit-Wert.
     *
     * @param x Spalte
     * @param z Zeile
     * @return Wert {@code 0..65535}
     */
    public int height16(int x, int z) {
        return heights[z * width + x] & 0xFFFF;
    }

    /**
     * Höhe eines Texels in Metern.
     *
     * @param x Spalte
     * @param z Zeile
     * @return {@code height16 · heightRange / 65535}
     */
    public double heightMeters(int x, int z) {
        return height16(x, z) * heightRange / MAX;
    }

    /**
     * Höhe in Metern, die dem Wert 65535 entspricht.
     *
     * @return Höhenumfang
     */
    public double heightRange() {
        return heightRange;
    }

    /**
     * Texelabstand.
     *
     * @return Abstand in Metern
     */
    public double spacing() {
        return spacing;
    }

    /**
     * Setzt einen Texel (nur für den Aufbau; die Normalmap wird danach über {@link #rebuildNormals} erneuert).
     *
     * @param x     Spalte
     * @param z     Zeile
     * @param value Wert {@code 0..65535}
     */
    public void setHeight16(int x, int z, int value) {
        short v = (short) Math.max(0, Math.min(MAX, value));
        heights[z * width + x] = v;
        levels[z * width + x] = (v & 0xFFFF) / 65535f;
    }

    /**
     * Berechnet die komplette Normalmap neu.
     */
    public void rebuildNormals() {
        updateNormals(0, 0, width, height);
    }

    /**
     * Normalmap: {@code (nx, nz)} je Texel, zeilenweise (Länge {@code 2 · width · height}), Live-Ansicht.
     *
     * @return Normalen
     */
    public float[] normals() {
        return normals;
    }

    /**
     * Die Höhen als Float-Quelle in Metern für den {@link TerrainColliderGenerator}.
     *
     * @return Höhenquelle (Live-Ansicht dieser Heightmap)
     */
    public TerrainColliderGenerator.HeightSource heightSource() {
        return new TerrainColliderGenerator.HeightSource() {
            @Override
            public int samplesX() {
                return width;
            }

            @Override
            public int samplesZ() {
                return height;
            }

            @Override
            public double spacing() {
                return spacing;
            }

            @Override
            public void readRect(int x0, int z0, int w, int h, float[] out) {
                float scale = (float) (heightRange / MAX);
                for (int z = 0; z < h; z++) {
                    int src = (z0 + z) * width + x0;
                    int dst = z * w;
                    for (int x = 0; x < w; x++) {
                        out[dst + x] = (heights[src + x] & 0xFFFF) * scale;
                    }
                }
            }
        };
    }

    /**
     * Schließt einen Collider-Generator an; jeder Strich baut danach die betroffenen Chunks neu.
     *
     * @param generator Generator über {@link #heightSource()} oder {@code null} zum Lösen
     */
    public void attachCollider(TerrainColliderGenerator generator) {
        this.collider = generator;
    }

    /**
     * Führt einen Pinselstrich aus.
     *
     * @param brush Pinsel
     * @param cx    Mitte in Texelkoordinaten (X)
     * @param cz    Mitte in Texelkoordinaten (Z)
     * @return betroffenes Rechteck und Zeiten
     * @throws IllegalStateException wenn der Collider nicht innerhalb von 5 s fertig wird
     */
    public StrokeResult stroke(Brush brush, double cx, double cz) {
        int x0 = Math.max(0, (int) Math.floor(cx - brush.radius()));
        int z0 = Math.max(0, (int) Math.floor(cz - brush.radius()));
        int x1 = Math.min(width - 1, (int) Math.ceil(cx + brush.radius()));
        int z1 = Math.min(height - 1, (int) Math.ceil(cz + brush.radius()));
        if (x1 < x0 || z1 < z0) {
            return new StrokeResult(0, 0, 0, 0, 0, 0, 0, 0);
        }
        int w = x1 - x0 + 1;
        int h = z1 - z0 + 1;
        long t0 = System.nanoTime();
        applyBrush(brush, cx, cz, x0, z0, w, h);
        return finishEdit(x0, z0, w, h, t0, System.nanoTime());
    }

    /**
     * Meldet eine von außen geschriebene Heightmap-Änderung (z. B. Straßen-Carving über {@link #setHeight16}):
     * aktualisiert Normalmap und Collider im Rechteck wie nach einem Pinselstrich.
     *
     * @param x0 erste geänderte Spalte
     * @param z0 erste geänderte Zeile
     * @param w  Breite in Texeln
     * @param h  Höhe in Texeln
     * @return Zeiten (die Heightmap-Zeit ist 0)
     * @throws IllegalStateException wenn der Collider nicht innerhalb von 5 s fertig wird
     */
    public StrokeResult editedRect(int x0, int z0, int w, int h) {
        long now = System.nanoTime();
        return finishEdit(x0, z0, w, h, now, now);
    }

    private StrokeResult finishEdit(int x0, int z0, int w, int h, long t0, long t1) {
        int x1 = x0 + w - 1;
        int z1 = z0 + h - 1;
        int nx0 = Math.max(0, x0 - 1);
        int nz0 = Math.max(0, z0 - 1);
        int nw = Math.min(width, x1 + 2) - nx0;
        int nh = Math.min(height, z1 + 2) - nz0;
        // Normalmap und Collider hängen nur von den neuen Höhen ab und laufen nebeneinander.
        long[] normalNanos = new long[1];
        ForkJoinTask<?> normalsTask = ForkJoinPool.commonPool().submit(() -> {
            long start = System.nanoTime();
            updateNormals(nx0, nz0, nw, nh);
            normalNanos[0] = System.nanoTime() - start;
        });
        long colliderNanos = 0;
        if (collider != null) {
            collider.heightsChanged(x0, z0, w, h);
            long deadline = t1 + COLLIDER_TIMEOUT_NANOS;
            while (!collider.isComplete()) {
                collider.integrate(Integer.MAX_VALUE);
                if (System.nanoTime() > deadline) {
                    normalsTask.cancel(false);
                    throw new IllegalStateException("Collider-Update nicht fertig");
                }
                Thread.onSpinWait();
            }
            colliderNanos = System.nanoTime() - t1;
        }
        normalsTask.join();
        long end = System.nanoTime();
        return new StrokeResult(x0, z0, w, h, t1 - t0, normalNanos[0], colliderNanos, end - t0);
    }

    private void applyBrush(Brush brush, double cx, double cz, int x0, int z0, int w, int h) {
        int centerX = (int) Math.max(0, Math.min(width - 1, Math.round(cx)));
        int centerZ = (int) Math.max(0, Math.min(height - 1, Math.round(cz)));
        float centerHeight = heights[centerZ * width + centerX] & 0xFFFF;
        float target = Double.isNaN(brush.target()) ? centerHeight : (float) brush.target();
        short[] src = brush.mode() == Mode.SMOOTH ? snapshot(x0 - 1, z0 - 1, w + 2, h + 2) : null;
        IntStream rows = IntStream.range(z0, z0 + h);
        if (h >= PARALLEL_ROWS) {
            rows = rows.parallel();
        }
        rows.forEach(z -> {
            float[] k = new float[w];
            double dz = z - cz;
            double invRadius = 1.0 / brush.radius();
            Falloff falloff = brush.falloff();
            float strength = (float) brush.strength();
            for (int i = 0; i < w; i++) {
                double dx = x0 + i - cx;
                double t = Math.sqrt(dx * dx + dz * dz) * invRadius;
                k[i] = t >= 1.0 ? 0f : (float) falloff.weight(t) * strength;
            }
            int row = z * width + x0;
            switch (brush.mode()) {
                case RAISE -> shift(row, k, MAX_STEP);
                case LOWER -> shift(row, k, -MAX_STEP);
                case FLATTEN -> blend(row, k, target);
                case SMOOTH -> smoothRow(row, k, src, (z - z0 + 1) * (w + 2) + 1, w + 2);
                case RAMP -> {
                    float slopeX = (float) (brush.rampSlope() * Math.cos(brush.rampAngle()));
                    float slopeZ = (float) (brush.rampSlope() * Math.sin(brush.rampAngle()));
                    float base = centerHeight + slopeZ * (float) dz - slopeX * (float) (cx - x0);
                    for (int i = 0; i < w; i++) {
                        if (k[i] != 0f) {
                            store(row + i, heights[row + i] & 0xFFFF, k[i], base + slopeX * i);
                        }
                    }
                }
                case NOISE -> noiseRow(row, k, x0, z, brush.noiseSeed(), 1.0 / brush.noiseScale());
            }
        });
    }

    /** Verschiebt die Höhen einer Zeile um {@code k · amount}. */
    private void shift(int row, float[] k, float amount) {
        for (int i = 0; i < k.length; i++) {
            if (k[i] != 0f) {
                int old = heights[row + i] & 0xFFFF;
                store(row + i, old, 1f, old + k[i] * amount);
            }
        }
    }

    /** Mischt die Höhen einer Zeile mit Gewicht {@code k} gegen {@code target}. */
    private void blend(int row, float[] k, float target) {
        for (int i = 0; i < k.length; i++) {
            if (k[i] != 0f) {
                store(row + i, heights[row + i] & 0xFFFF, k[i], target);
            }
        }
    }

    private void smoothRow(int row, float[] k, short[] src, int srcRow, int stride) {
        for (int i = 0; i < k.length; i++) {
            if (k[i] != 0f) {
                store(row + i, heights[row + i] & 0xFFFF, k[i], boxAverage(src, srcRow + i, stride));
            }
        }
    }

    /** Schreibt {@code old + k · (target − old)} gerundet und auf 16 Bit geklemmt. */
    private void store(int index, int old, float k, float target) {
        float value = old + k * (target - old);
        short result = (short) Math.max(0, Math.min(MAX, Math.round(value)));
        heights[index] = result;
        levels[index] = (result & 0xFFFF) / 65535f;
    }

    private static float boxAverage(short[] s, int center, int stride) {
        int up = center - stride;
        int down = center + stride;
        int sum = (s[up - 1] & 0xFFFF) + (s[up] & 0xFFFF) + (s[up + 1] & 0xFFFF)
                + (s[center - 1] & 0xFFFF) + (s[center] & 0xFFFF) + (s[center + 1] & 0xFFFF)
                + (s[down - 1] & 0xFFFF) + (s[down] & 0xFFFF) + (s[down + 1] & 0xFFFF);
        return sum / 9.0f;
    }

    /** Kopiert ein Rechteck samt geklemmtem Rand (außerhalb der Karte wird der Randtexel wiederholt). */
    private short[] snapshot(int x0, int z0, int w, int h) {
        if (scratch.length < w * h) {
            scratch = new short[w * h];
        }
        boolean inside = x0 >= 0 && x0 + w <= width;
        for (int z = 0; z < h; z++) {
            int sz = Math.max(0, Math.min(height - 1, z0 + z));
            if (inside) {
                System.arraycopy(heights, sz * width + x0, scratch, z * w, w);
                continue;
            }
            for (int x = 0; x < w; x++) {
                int sx = Math.max(0, Math.min(width - 1, x0 + x));
                scratch[z * w + x] = heights[sz * width + sx];
            }
        }
        return scratch;
    }

    /**
     * Addiert Wertrauschen entlang einer Zeile; die senkrecht gemischten Gitterwerte werden je Gitterspalte nur
     * einmal berechnet.
     */
    private void noiseRow(int row, float[] k, int x0, int z, long seed, double invNoise) {
        double fz = z * invNoise;
        int iz = (int) Math.floor(fz);
        double dv = fz - iz;
        double v = dv * dv * (3.0 - 2.0 * dv);
        int cachedIx = Integer.MIN_VALUE;
        double left = 0.0;
        double right = 0.0;
        for (int i = 0; i < k.length; i++) {
            if (k[i] == 0f) {
                continue;
            }
            double fx = (x0 + i) * invNoise;
            int ix = (int) Math.floor(fx);
            if (ix != cachedIx) {
                double a = lattice(ix, iz, seed);
                double c = lattice(ix, iz + 1, seed);
                double b = lattice(ix + 1, iz, seed);
                double d = lattice(ix + 1, iz + 1, seed);
                left = a + (c - a) * v;
                right = b + (d - b) * v;
                cachedIx = ix;
            }
            double du = fx - ix;
            double u = du * du * (3.0 - 2.0 * du);
            float noise = (float) (left + (right - left) * u);
            int old = heights[row + i] & 0xFFFF;
            store(row + i, old, 1f, old + k[i] * MAX_STEP * noise);
        }
    }

    private static double lattice(int ix, int iz, long seed) {
        long h = seed * 0x9E3779B97F4A7C15L + ix * 0xC2B2AE3D27D4EB4FL + iz * 0x165667B19E3779F9L;
        h ^= h >>> 32;
        h *= 0xD6E8FEB86659FD93L;
        h ^= h >>> 32;
        return ((h & 0xFFFFFFL) / (double) 0xFFFFFFL) * 2.0 - 1.0;
    }

    /** Sobel-Normalen im Rechteck, Formel und Randbehandlung wie {@code HeightmapNormals.bake}. */
    private void updateNormals(int x0, int z0, int w, int h) {
        float k = (float) (heightRange / (8.0 * spacing));
        IntStream rows = IntStream.range(z0, z0 + h);
        if (h >= PARALLEL_ROWS) {
            rows = rows.parallel();
        }
        rows.forEach(y -> {
            int ym = Math.max(0, y - 1) * width;
            int y0 = y * width;
            int yp = Math.min(height - 1, y + 1) * width;
            for (int x = x0; x < x0 + w; x++) {
                int xm = Math.max(0, x - 1);
                int xp = Math.min(width - 1, x + 1);
                float dx = ((levels[yp + xp] + 2f * levels[y0 + xp] + levels[ym + xp])
                        - (levels[yp + xm] + 2f * levels[y0 + xm] + levels[ym + xm])) * k;
                float dz = ((levels[yp + xm] + 2f * levels[yp + x] + levels[yp + xp])
                        - (levels[ym + xm] + 2f * levels[ym + x] + levels[ym + xp])) * k;
                float invN = 1f / (float) Math.sqrt(dx * dx + 1f + dz * dz);
                int o = 2 * (y0 + x);
                normals[o] = -dx * invN;
                normals[o + 1] = -dz * invN;
            }
        });
    }

    /**
     * Setzt alle Texel auf einen Wert (für Tests und Neuanlage); die Normalmap wird mit aktualisiert.
     *
     * @param value Wert {@code 0..65535}
     */
    public void fill(int value) {
        short v = (short) Math.max(0, Math.min(MAX, value));
        Arrays.fill(heights, v);
        Arrays.fill(levels, (v & 0xFFFF) / 65535f);
        rebuildNormals();
    }
}
