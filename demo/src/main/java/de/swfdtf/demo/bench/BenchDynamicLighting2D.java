package de.swfdtf.demo.bench;

import de.swfdtf.tools.ShowcaseBenchmarkSuite;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Benchmark-Showcase-Szene „Schattenhöhle der Zwerge“ ({@code #3048}, {@code BenchDynamicLighting2D}): 64 dynamische
 * Punktlichter mit Normal-Maps und 2D-Schattenwurf-Polygonen in einer interaktiven Stollen-Szene.
 *
 * <p>Die Szene besteht aus drei Render-Passes, deren Dauer die {@link ShowcaseBenchmarkSuite} getrennt erfasst
 * ({@link ShowcaseBenchmarkSuite.GpuProbe#passNanos(String, long)}):</p>
 * <ol>
 *   <li>{@link #PASS_LIGHT_CULLING}: Kachel-Culling ({@value #TILE_SIZE}-Pixel-Kacheln, 64-Bit-Lichtmaske je
 *       Kachel);</li>
 *   <li>{@link #PASS_SHADOW_MAP}: 1D-Winkel-Schattenkarte je Licht aus den Polygonkanten der Occluder;</li>
 *   <li>{@link #PASS_LIGHTING}: Beleuchtung mit Normal-Map, Kachelmaske und Schattenkarte.</li>
 * </ol>
 *
 * <p>Ohne {@link Backend} läuft die {@link CpuReferenceBackend} (nur Culling und Schattenkarte, CPU-Zeit); mit
 * {@link DynamicLighting2DRenderer} läuft alles auf der GPU und die Pass-Dauern stammen aus
 * {@code GL_TIME_ELAPSED}-Queries.</p>
 */
public final class BenchDynamicLighting2D implements ShowcaseBenchmarkSuite.ShowcaseScene {

    /** Szenen-ID im Benchmark-Report. */
    public static final String ID = "bench_dynamic_lighting_2d";
    /** Pass-Name des Light-Cullings im Report. */
    public static final String PASS_LIGHT_CULLING = "light_culling";
    /** Pass-Name der Schattenkarte im Report. */
    public static final String PASS_SHADOW_MAP = "shadow_map";
    /** Pass-Name der Beleuchtung im Report. */
    public static final String PASS_LIGHTING = "lighting";
    /** Anzahl der dynamischen Punktlichter. */
    public static final int LIGHT_COUNT = 64;
    /** Szenenbreite in Pixeln. */
    public static final int WIDTH = 1280;
    /** Szenenhöhe in Pixeln. */
    public static final int HEIGHT = 720;
    /** Kantenlänge einer Culling-Kachel in Pixeln. */
    public static final int TILE_SIZE = 32;
    /** Kachelspalten. */
    public static final int TILES_X = (WIDTH + TILE_SIZE - 1) / TILE_SIZE;
    /** Kachelzeilen. */
    public static final int TILES_Y = (HEIGHT + TILE_SIZE - 1) / TILE_SIZE;
    /** Winkelauflösung der Schattenkarte je Licht. */
    public static final int SHADOW_ANGLES = 1024;
    /** Höchstzahl der Occluder-Kanten (Größe des Shader-Arrays). */
    public static final int MAX_SEGMENTS = 128;
    /** Anzahl der Occluder-Polygone. */
    public static final int OCCLUDER_COUNT = 20;
    /** Kantenlänge der Normal-/Albedo-Textur. */
    public static final int TEXTURE_SIZE = 256;
    /** Simulationsschritt je Frame in Sekunden. */
    public static final float FRAME_SECONDS = 1.0f / 60.0f;

    private static final long SEED = 3048L;

    /** Empfänger für Pass-Dauern: Name und Nanosekunden. */
    @FunctionalInterface
    public interface PassSink {

        /**
         * Meldet die Dauer eines Passes.
         *
         * @param pass  Pass-Name
         * @param nanos Dauer in Nanosekunden
         */
        void pass(String pass, long nanos);
    }

    /** Rendering-Backend der Szene. */
    public interface Backend extends AutoCloseable {

        /**
         * Rendert einen Frame und meldet die Pass-Dauern.
         *
         * @param time   Simulationszeit in Sekunden
         * @param lights {@code x, y, radius, unbenutzt} je Licht (Pixel, y von unten)
         * @param sink   Empfänger der Pass-Dauern
         */
        void renderFrame(float time, float[] lights, PassSink sink);

        /**
         * Liefert die Draw-Calls des zuletzt gerenderten Frames.
         *
         * @return Anzahl
         */
        int drawCallsLastFrame();

        @Override
        void close();
    }

    private final float[] baseLights = new float[LIGHT_COUNT * 4];
    private final float[] orbit = new float[LIGHT_COUNT * 4];
    private final float[] colors = new float[LIGHT_COUNT * 4];
    private final float[] segments;
    private final List<float[]> polygons = new ArrayList<>();
    private final Backend backend;
    private final float[] lightBuffer = new float[LIGHT_COUNT * 4];

    /** Erzeugt die Szene mit der {@link CpuReferenceBackend}. */
    public BenchDynamicLighting2D() {
        this(null);
    }

    /**
     * Erzeugt die Szene mit einem Backend.
     *
     * @param backend Backend oder {@code null} für die {@link CpuReferenceBackend}
     */
    public BenchDynamicLighting2D(Backend backend) {
        SplittableRandom rng = new SplittableRandom(SEED);
        for (int i = 0; i < LIGHT_COUNT; i++) {
            int o = i * 4;
            baseLights[o] = 90f + rng.nextFloat() * (WIDTH - 180f);
            baseLights[o + 1] = 90f + rng.nextFloat() * (HEIGHT - 180f);
            baseLights[o + 2] = 70f + rng.nextFloat() * 90f;
            orbit[o] = 18f + rng.nextFloat() * 36f;
            orbit[o + 1] = 0.4f + rng.nextFloat() * 1.2f;
            orbit[o + 2] = rng.nextFloat() * 6.2831853f;
            boolean crystal = i % 4 == 0;
            colors[o] = crystal ? 0.35f : 1.0f;
            colors[o + 1] = crystal ? 0.75f : 0.62f;
            colors[o + 2] = crystal ? 1.0f : 0.28f;
            colors[o + 3] = 0.9f + rng.nextFloat() * 0.6f;
        }
        List<Float> edges = new ArrayList<>();
        for (int p = 0; p < OCCLUDER_COUNT; p++) {
            int sides = 3 + rng.nextInt(2);
            float cx = 120f + rng.nextFloat() * (WIDTH - 240f);
            float cy = 120f + rng.nextFloat() * (HEIGHT - 240f);
            float radius = 14f + rng.nextFloat() * 18f;
            float rotation = rng.nextFloat() * 6.2831853f;
            float[] polygon = new float[sides * 2];
            for (int v = 0; v < sides; v++) {
                double angle = rotation + v * 2.0 * Math.PI / sides;
                polygon[v * 2] = cx + radius * (float) Math.cos(angle);
                polygon[v * 2 + 1] = cy + radius * (float) Math.sin(angle);
            }
            polygons.add(polygon);
            for (int v = 0; v < sides; v++) {
                int n = (v + 1) % sides;
                edges.add(polygon[v * 2]);
                edges.add(polygon[v * 2 + 1]);
                edges.add(polygon[n * 2]);
                edges.add(polygon[n * 2 + 1]);
            }
        }
        segments = new float[edges.size()];
        for (int i = 0; i < segments.length; i++) {
            segments[i] = edges.get(i);
        }
        if (segments.length / 4 > MAX_SEGMENTS) {
            throw new IllegalStateException("Zu viele Occluder-Kanten: " + segments.length / 4);
        }
        this.backend = backend != null ? backend : new CpuReferenceBackend(segments);
    }

    /**
     * Berechnet die Lichtpositionen zur Zeit {@code time} (Kreisbahn um die Basisposition).
     *
     * @param time Zeit in Sekunden
     * @param out  Ausgabe, {@code LIGHT_COUNT * 4} Floats ({@code x, y, radius, 0})
     */
    public void lightsAt(float time, float[] out) {
        for (int i = 0; i < LIGHT_COUNT; i++) {
            int o = i * 4;
            float angle = orbit[o + 1] * time + orbit[o + 2];
            out[o] = baseLights[o] + orbit[o] * (float) Math.cos(angle);
            out[o + 1] = baseLights[o + 1] + orbit[o] * (float) Math.sin(angle);
            out[o + 2] = baseLights[o + 2];
            out[o + 3] = 0f;
        }
    }

    /**
     * Liefert die Lichtfarben (Kopie).
     *
     * @return {@code r, g, b, Intensität} je Licht
     */
    public float[] lightColors() {
        return colors.clone();
    }

    /**
     * Liefert die Occluder-Kanten (Kopie).
     *
     * @return {@code x1, y1, x2, y2} je Kante
     */
    public float[] segments() {
        return segments.clone();
    }

    /**
     * Liefert die Occluder-Polygone (Kopie), je Polygon {@code x0, y0, x1, y1, ...}.
     *
     * @return Polygonliste
     */
    public List<float[]> polygons() {
        List<float[]> copy = new ArrayList<>();
        for (float[] polygon : polygons) {
            copy.add(polygon.clone());
        }
        return copy;
    }

    private static float height(int x, int y) {
        float fx = x * 6.2831853f / TEXTURE_SIZE;
        float fy = y * 6.2831853f / TEXTURE_SIZE;
        return 0.5f * (float) (Math.sin(fx * 4 + Math.sin(fy * 3)) + Math.sin(fy * 5 - Math.cos(fx * 2))
                + 0.5 * Math.sin((fx + fy) * 9));
    }

    /**
     * Erzeugt die kachelbare Normal-Map (Tangentenraum, {@code n * 0,5 + 0,5}) der Stollenwände.
     *
     * @return {@code TEXTURE_SIZE²} RGB-Pixel
     */
    public static byte[] normalMapRgb() {
        byte[] rgb = new byte[TEXTURE_SIZE * TEXTURE_SIZE * 3];
        for (int y = 0; y < TEXTURE_SIZE; y++) {
            for (int x = 0; x < TEXTURE_SIZE; x++) {
                float dx = height((x + 1) % TEXTURE_SIZE, y) - height((x + TEXTURE_SIZE - 1) % TEXTURE_SIZE, y);
                float dy = height(x, (y + 1) % TEXTURE_SIZE) - height(x, (y + TEXTURE_SIZE - 1) % TEXTURE_SIZE);
                float nx = -dx * 1.5f;
                float ny = -dy * 1.5f;
                float nz = 1f;
                float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                int o = (y * TEXTURE_SIZE + x) * 3;
                rgb[o] = (byte) Math.round((nx / len * 0.5f + 0.5f) * 255f);
                rgb[o + 1] = (byte) Math.round((ny / len * 0.5f + 0.5f) * 255f);
                rgb[o + 2] = (byte) Math.round((nz / len * 0.5f + 0.5f) * 255f);
            }
        }
        return rgb;
    }

    /**
     * Erzeugt die kachelbare Albedo-Textur (grauer Fels mit Adern).
     *
     * @return {@code TEXTURE_SIZE²} RGB-Pixel
     */
    public static byte[] albedoRgb() {
        byte[] rgb = new byte[TEXTURE_SIZE * TEXTURE_SIZE * 3];
        for (int y = 0; y < TEXTURE_SIZE; y++) {
            for (int x = 0; x < TEXTURE_SIZE; x++) {
                float h = height(x, y);
                int o = (y * TEXTURE_SIZE + x) * 3;
                rgb[o] = (byte) Math.round(Math.min(1f, Math.max(0f, 0.55f + 0.18f * h)) * 255f);
                rgb[o + 1] = (byte) Math.round(Math.min(1f, Math.max(0f, 0.50f + 0.16f * h)) * 255f);
                rgb[o + 2] = (byte) Math.round(Math.min(1f, Math.max(0f, 0.45f + 0.14f * h)) * 255f);
            }
        }
        return rgb;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void setUp(ShowcaseBenchmarkSuite.GpuProbe gpu) {
        gpu.allocate((long) TEXTURE_SIZE * TEXTURE_SIZE * 3 * 2 + (long) SHADOW_ANGLES * LIGHT_COUNT * Float.BYTES
                + (long) TILES_X * TILES_Y * 8);
    }

    @Override
    public void frame(int frame, ShowcaseBenchmarkSuite.GpuProbe gpu) {
        float time = frame * FRAME_SECONDS;
        lightsAt(time, lightBuffer);
        backend.renderFrame(time, lightBuffer, gpu::passNanos);
        gpu.drawCalls(backend.drawCallsLastFrame());
    }

    @Override
    public void tearDown(ShowcaseBenchmarkSuite.GpuProbe gpu) {
        gpu.allocate(-((long) TEXTURE_SIZE * TEXTURE_SIZE * 3 * 2 + (long) SHADOW_ANGLES * LIGHT_COUNT * Float.BYTES
                + (long) TILES_X * TILES_Y * 8));
    }

    /**
     * Headless-Referenz: führt Light-Culling und Schattenkarte auf der CPU aus und meldet deren CPU-Zeit. Die
     * Beleuchtung entfällt (kein Rasterizer); {@link #lastMasks()} und {@link #lastShadowMap()} liefern die
     * Ergebnisse des letzten Frames.
     */
    public static final class CpuReferenceBackend implements Backend {

        private final float[] segments;
        private long[] masks = new long[0];
        private float[] shadow = new float[0];

        /**
         * Erzeugt die Referenz.
         *
         * @param segments Occluder-Kanten
         */
        public CpuReferenceBackend(float[] segments) {
            this.segments = segments.clone();
        }

        @Override
        public void renderFrame(float time, float[] lights, PassSink sink) {
            long start = System.nanoTime();
            masks = LightCulling2D.cull(lights, TILES_X, TILES_Y, TILE_SIZE);
            sink.pass(PASS_LIGHT_CULLING, System.nanoTime() - start);
            start = System.nanoTime();
            shadow = ShadowMap2D.build(lights, segments, SHADOW_ANGLES);
            sink.pass(PASS_SHADOW_MAP, System.nanoTime() - start);
        }

        @Override
        public int drawCallsLastFrame() {
            return 0;
        }

        /**
         * Liefert die Kachelmasken des letzten Frames.
         *
         * @return Masken
         */
        public long[] lastMasks() {
            return masks.clone();
        }

        /**
         * Liefert die Schattenkarte des letzten Frames.
         *
         * @return Distanzen
         */
        public float[] lastShadowMap() {
            return shadow.clone();
        }

        @Override
        public void close() {
            // Keine Ressourcen.
        }
    }
}
