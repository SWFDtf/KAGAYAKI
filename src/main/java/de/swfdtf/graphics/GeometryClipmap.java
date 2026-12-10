package de.swfdtf.graphics;

import java.util.Objects;

/**
 * Geometry-Clipmap-Ring-Buffer für Großwelt-Terrain ({@code #3836}).
 *
 * <p>Verschachtelte quadratische Clipmap-Ebenen um die Kameraposition: Ebene {@code l} hat den Rasterabstand
 * {@code baseSpacing · 2^l} und hält ein Fenster von {@code size × size} Samples (Höhe und Normale). Das Fenster einer
 * Ebene ist auf Vielfache des doppelten Rasterabstands gerastet; dadurch liegt es konzentrisch in der nächstgröberen
 * Ebene, und die Ringe ({@link #ringInnerMin}/{@link #ringInnerMax}) schließen lückenlos aneinander.</p>
 *
 * <p><b>Toroidales Update:</b> Die Textur jeder Ebene ist ein Ring-Puffer: Sample {@code (ix, iz)} liegt im Texel
 * {@code (ix mod size, iz mod size)}. Bewegt sich die Kamera, werden ausschließlich die neu eintretenden Streifen
 * (L-Form, an den Texturkanten in bis zu vier Rechtecke zerlegt) berechnet und über {@link UploadSink} hochgeladen;
 * alle übrigen Texel bleiben unangetastet an Ort und Stelle. Nur beim ersten Aufruf oder bei einem Sprung um mehr als
 * ein Fenster wird eine Ebene vollständig neu gefüllt. Die Normale wird aus zentralen Differenzen der Quelle bestimmt
 * (gespeichert als {@code (nx, nz)}, {@code ny = sqrt(1 − nx² − nz²)}).</p>
 *
 * <p>Der Shader greift mit {@link #TOROIDAL_FETCH_GLSL} auf die Textur zu.</p>
 */
public final class GeometryClipmap {

    /**
     * GLSL-Funktion für den toroidalen Zugriff auf eine Ebene: {@code gridIndex} ist der globale Sample-Index.
     */
    public static final String TOROIDAL_FETCH_GLSL = """
            float clipmapHeight(sampler2D heights, ivec2 gridIndex, int size) {
                ivec2 t = ivec2(((gridIndex.x % size) + size) % size, ((gridIndex.y % size) + size) % size);
                return texelFetch(heights, t, 0).r;
            }
            """;

    /**
     * Quelle der Höhenwerte (z. B. Streaming-Heightmap oder prozedural).
     */
    @FunctionalInterface
    public interface HeightSource {

        /**
         * Höhe eines Samples.
         *
         * @param level Ebene ({@code 0} = feinste)
         * @param ix    globaler Sample-Index X auf dieser Ebene (Weltposition {@code ix · spacing(level)})
         * @param iz    globaler Sample-Index Z
         * @return Höhe in Metern
         */
        float height(int level, long ix, long iz);
    }

    /**
     * Ziel der neu eintretenden Streifen (z. B. {@link GlGeometryClipmap}); wird synchron aufgerufen.
     */
    @FunctionalInterface
    public interface UploadSink {

        /**
         * Nimmt ein Rechteck von Texeln einer Ebene entgegen. Das Rechteck umschließt nie die Texturkante.
         *
         * @param level   Ebene
         * @param texX    Texel-X der linken Kante
         * @param texZ    Texel-Z der oberen Kante
         * @param width   Breite in Texeln
         * @param height  Höhe in Texeln
         * @param heights Höhen, zeilenweise, mindestens {@code width · height} Werte (Array wird wiederverwendet)
         * @param normals {@code (nx, nz)}-Paare, zeilenweise, mindestens {@code 2 · width · height} Werte
         */
        void upload(int level, int texX, int texZ, int width, int height, float[] heights, float[] normals);
    }

    private final int levels;
    private final int size;
    private final int half;
    private final double baseSpacing;
    private final HeightSource source;
    private final long[] minX;
    private final long[] minZ;
    private final boolean[] filled;
    private final float[] borderHeights;
    private final float[] outHeights;
    private final float[] outNormals;
    private int uploadedTexels;
    private int uploadedRects;

    /**
     * Erzeugt einen Clipmap-Satz (noch ohne Inhalt; der erste {@link #update} füllt alle Ebenen).
     *
     * @param levels      Anzahl der Ebenen ({@code 1..24})
     * @param size        Fenstergröße in Samples je Seite (ungerade, {@code >= 7})
     * @param baseSpacing Rasterabstand der feinsten Ebene in Metern ({@code > 0})
     * @param source      Höhenquelle
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public GeometryClipmap(int levels, int size, double baseSpacing, HeightSource source) {
        if (levels < 1 || levels > 24 || size < 7 || (size & 1) == 0 || !(baseSpacing > 0.0)) {
            throw new IllegalArgumentException("ungültige Clipmap-Parameter");
        }
        this.levels = levels;
        this.size = size;
        this.half = (size - 1) / 2;
        this.baseSpacing = baseSpacing;
        this.source = Objects.requireNonNull(source, "source");
        this.minX = new long[levels];
        this.minZ = new long[levels];
        this.filled = new boolean[levels];
        this.borderHeights = new float[(size + 2) * (size + 2)];
        this.outHeights = new float[size * size];
        this.outNormals = new float[2 * size * size];
    }

    /**
     * Anzahl der Ebenen.
     *
     * @return Ebenen
     */
    public int levels() {
        return levels;
    }

    /**
     * Fenstergröße (Texturkante) je Ebene.
     *
     * @return Samples je Seite
     */
    public int size() {
        return size;
    }

    /**
     * Rasterabstand einer Ebene.
     *
     * @param level Ebene
     * @return Meter je Sample
     */
    public double spacing(int level) {
        return baseSpacing * (double) (1L << level);
    }

    /**
     * Kleinster globaler Sample-Index X des Fensters einer Ebene.
     *
     * @param level Ebene
     * @return Index
     */
    public long windowMinX(int level) {
        return minX[level];
    }

    /**
     * Kleinster globaler Sample-Index Z des Fensters einer Ebene.
     *
     * @param level Ebene
     * @return Index
     */
    public long windowMinZ(int level) {
        return minZ[level];
    }

    /**
     * Linke Weltkante des Rings einer Ebene (Innenrand: das Fenster der nächstfeineren Ebene).
     *
     * @param level Ebene ({@code >= 1})
     * @return {@code {x, z}} der inneren Ecke min in Metern
     */
    public double[] ringInnerMin(int level) {
        double s = spacing(level - 1);
        return new double[] {minX[level - 1] * s, minZ[level - 1] * s};
    }

    /**
     * Rechte Weltkante des Innenrands (Ecke max, Sample-Mitte des letzten Samples der feineren Ebene).
     *
     * @param level Ebene ({@code >= 1})
     * @return {@code {x, z}} in Metern
     */
    public double[] ringInnerMax(int level) {
        double s = spacing(level - 1);
        return new double[] {(minX[level - 1] + size - 1) * s, (minZ[level - 1] + size - 1) * s};
    }

    /**
     * Texel-Koordinate eines globalen Sample-Index (toroidale Adressierung).
     *
     * @param index globaler Index
     * @return {@code index mod size}
     */
    public int texel(long index) {
        return (int) Math.floorMod(index, (long) size);
    }

    /**
     * Anzahl der Texel, die der letzte {@link #update}-Aufruf hochgeladen hat.
     *
     * @return Texel (je Ebene einmal gezählt)
     */
    public int lastUploadedTexels() {
        return uploadedTexels;
    }

    /**
     * Anzahl der Rechtecke des letzten {@link #update}-Aufrufs.
     *
     * @return Rechtecke
     */
    public int lastUploadedRects() {
        return uploadedRects;
    }

    /**
     * Zieht alle Fenster auf die Kameraposition nach und lädt nur die neu eintretenden Streifen hoch.
     *
     * @param camX Kamera X in Metern
     * @param camZ Kamera Z in Metern
     * @param sink Ziel der Streifen
     * @return Zahl der hochgeladenen Texel (alle Ebenen)
     */
    public int update(double camX, double camZ, UploadSink sink) {
        Objects.requireNonNull(sink, "sink");
        uploadedTexels = 0;
        uploadedRects = 0;
        for (int level = 0; level < levels; level++) {
            double pitch = 2.0 * spacing(level);
            long newMinX = (long) Math.floor(camX / pitch) * 2L - half;
            long newMinZ = (long) Math.floor(camZ / pitch) * 2L - half;
            if (!filled[level]) {
                minX[level] = newMinX;
                minZ[level] = newMinZ;
                filled[level] = true;
                emit(level, newMinX, newMinZ, size, size, sink);
                continue;
            }
            long dx = newMinX - minX[level];
            long dz = newMinZ - minZ[level];
            if (dx == 0 && dz == 0) {
                continue;
            }
            long oldMinX = minX[level];
            long oldMinZ = minZ[level];
            minX[level] = newMinX;
            minZ[level] = newMinZ;
            if (Math.abs(dx) >= size || Math.abs(dz) >= size) {
                emit(level, newMinX, newMinZ, size, size, sink);
                continue;
            }
            if (dx != 0) {
                long x0 = dx > 0 ? oldMinX + size : newMinX;
                emit(level, x0, newMinZ, (int) Math.abs(dx), size, sink);
            }
            if (dz != 0) {
                long z0 = dz > 0 ? oldMinZ + size : newMinZ;
                long keepX0 = Math.max(oldMinX, newMinX);
                emit(level, keepX0, z0, (int) (size - Math.abs(dx)), (int) Math.abs(dz), sink);
            }
        }
        return uploadedTexels;
    }

    /** Zerlegt ein Rechteck globaler Indizes an den Texturkanten in höchstens vier Stücke. */
    private void emit(int level, long ix0, long iz0, int w, int h, UploadSink sink) {
        int tx0 = texel(ix0);
        int tz0 = texel(iz0);
        int w0 = Math.min(w, size - tx0);
        int h0 = Math.min(h, size - tz0);
        piece(level, ix0, iz0, tx0, tz0, w0, h0, sink);
        if (w0 < w) {
            piece(level, ix0 + w0, iz0, 0, tz0, w - w0, h0, sink);
        }
        if (h0 < h) {
            piece(level, ix0, iz0 + h0, tx0, 0, w0, h - h0, sink);
        }
        if (w0 < w && h0 < h) {
            piece(level, ix0 + w0, iz0 + h0, 0, 0, w - w0, h - h0, sink);
        }
    }

    private void piece(int level, long ix0, long iz0, int tx, int tz, int w, int h, UploadSink sink) {
        int bw = w + 2;
        for (int j = 0; j < h + 2; j++) {
            for (int i = 0; i < bw; i++) {
                borderHeights[j * bw + i] = source.height(level, ix0 - 1 + i, iz0 - 1 + j);
            }
        }
        double inv = 1.0 / (2.0 * spacing(level));
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                int c = (j + 1) * bw + i + 1;
                double dhdx = (borderHeights[c + 1] - borderHeights[c - 1]) * inv;
                double dhdz = (borderHeights[c + bw] - borderHeights[c - bw]) * inv;
                double len = Math.sqrt(dhdx * dhdx + 1.0 + dhdz * dhdz);
                int o = j * w + i;
                outHeights[o] = borderHeights[c];
                outNormals[2 * o] = (float) (-dhdx / len);
                outNormals[2 * o + 1] = (float) (-dhdz / len);
            }
        }
        sink.upload(level, tx, tz, w, h, outHeights, outNormals);
        uploadedTexels += w * h;
        uploadedRects++;
    }
}
