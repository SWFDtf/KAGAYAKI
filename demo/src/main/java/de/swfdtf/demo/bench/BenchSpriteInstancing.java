package de.swfdtf.demo.bench;

import de.swfdtf.tools.ShowcaseBenchmarkSuite;

import java.util.SplittableRandom;

/**
 * Benchmark-Showcase-Szene „10.000-Glühwürmchen-Sturm“ ({@code #3047}, {@code BenchSpriteInstancing}): 10.000
 * animierte, additiv geblendete Partikel-Sprites mit individueller Sinus-Bewegung zur Messung des Batch-Renderers.
 *
 * <p>Jedes Glühwürmchen besitzt eine eigene Basisposition, Amplitude, Frequenz, Phase, Größe, Farbe und
 * Animationsgeschwindigkeit (vier Glow-Frames). Position: {@code x = baseX + ampX * sin(freqX * t + phase)},
 * {@code y = baseY + ampY * sin(freqY * t + 1,7 * phase)}. Die Bewegung wird im Vertex-Shader aus den statischen
 * Instanzdaten berechnet; pro Frame wird nur {@code uTime} hochgeladen und <b>ein</b> instanzierter Draw-Call
 * abgesetzt ({@link #MAX_DRAW_CALLS_PER_FRAME} = 4 ist die Obergrenze des Akzeptanzkriteriums).</p>
 *
 * <p>Ohne {@link Backend} läuft die Szene als CPU-Referenz ({@link #centre}) in der
 * {@link ShowcaseBenchmarkSuite}; mit {@link InstancedSpriteRenderer} rendert sie echt in OpenGL.</p>
 */
public final class BenchSpriteInstancing implements ShowcaseBenchmarkSuite.ShowcaseScene {

    /** Szenen-ID im Benchmark-Report. */
    public static final String ID = "bench_sprite_instancing";
    /** Anzahl der Sprites. */
    public static final int SPRITE_COUNT = 10_000;
    /** Obergrenze der Draw-Calls je Frame laut Akzeptanzkriterium. */
    public static final int MAX_DRAW_CALLS_PER_FRAME = 4;
    /** Ziel-Bildrate laut Akzeptanzkriterium. */
    public static final double TARGET_FPS = 60.0;
    /** Logische Breite der Szene in Pixeln. */
    public static final int WIDTH = 1920;
    /** Logische Höhe der Szene in Pixeln. */
    public static final int HEIGHT = 1080;
    /** Floats je Sprite in {@link #instanceData()}: {@code base(4) + motion(4) + color(4)}. */
    public static final int FLOATS_PER_SPRITE = 12;
    /** Anzahl der Glow-Animationsframes. */
    public static final int ANIMATION_FRAMES = 4;
    /** Simulationsschritt je Frame in Sekunden. */
    public static final float FRAME_SECONDS = 1.0f / 60.0f;

    private static final long SEED = 3047L;

    /** Rendering-Backend der Szene (OpenGL). */
    public interface Backend extends AutoCloseable {

        /**
         * Rendert einen Frame.
         *
         * @param time Simulationszeit in Sekunden
         */
        void renderFrame(float time);

        /**
         * Liefert die Draw-Calls des zuletzt gerenderten Frames.
         *
         * @return Anzahl
         */
        int drawCallsLastFrame();

        @Override
        void close();
    }

    private final float[] data = generate();
    private final Backend backend;
    private final float[] positions = new float[SPRITE_COUNT * 2];
    private double checksum;

    /** Erzeugt die Szene als CPU-Referenz ohne GL-Backend. */
    public BenchSpriteInstancing() {
        this(null);
    }

    /**
     * Erzeugt die Szene mit einem Render-Backend.
     *
     * @param backend Backend oder {@code null} für die CPU-Referenz
     */
    public BenchSpriteInstancing(Backend backend) {
        this.backend = backend;
    }

    private static float[] generate() {
        SplittableRandom rng = new SplittableRandom(SEED);
        float[] out = new float[SPRITE_COUNT * FLOATS_PER_SPRITE];
        for (int i = 0; i < SPRITE_COUNT; i++) {
            int o = i * FLOATS_PER_SPRITE;
            out[o] = 100f + rng.nextFloat() * (WIDTH - 200f);
            out[o + 1] = 100f + rng.nextFloat() * (HEIGHT - 200f);
            out[o + 2] = 5f + rng.nextFloat() * 6f;
            out[o + 3] = rng.nextFloat() * 6.2831853f;
            out[o + 4] = 20f + rng.nextFloat() * 60f;
            out[o + 5] = 20f + rng.nextFloat() * 60f;
            out[o + 6] = 0.5f + rng.nextFloat() * 2.0f;
            out[o + 7] = 0.5f + rng.nextFloat() * 2.0f;
            float warm = rng.nextFloat();
            out[o + 8] = 0.25f + 0.1f * warm;
            out[o + 9] = 0.35f + 0.1f * warm;
            out[o + 10] = 0.05f + 0.05f * (1f - warm);
            out[o + 11] = 2f + rng.nextFloat() * 6f;
        }
        return out;
    }

    /**
     * Liefert die statischen Instanzdaten (Kopie), wie sie als Vertexattribute hochgeladen werden.
     *
     * @return {@code SPRITE_COUNT * FLOATS_PER_SPRITE} Floats
     */
    public float[] instanceData() {
        return data.clone();
    }

    /**
     * CPU-Referenz der Bewegung (identische Formel wie im Vertex-Shader).
     *
     * @param sprite Sprite-Index
     * @param time   Zeit in Sekunden
     * @param out    Ausgabe {@code {x, y}} (y von unten, Framebuffer-Koordinaten)
     */
    public void centre(int sprite, float time, float[] out) {
        int o = sprite * FLOATS_PER_SPRITE;
        out[0] = data[o] + data[o + 4] * (float) Math.sin(data[o + 6] * time + data[o + 3]);
        out[1] = data[o + 1] + data[o + 5] * (float) Math.sin(data[o + 7] * time + data[o + 3] * 1.7f);
    }

    /**
     * Liefert die Größe (halbe Kantenlänge) eines Sprites.
     *
     * @param sprite Sprite-Index
     * @return Halbe Kantenlänge in Pixeln
     */
    public float size(int sprite) {
        return data[sprite * FLOATS_PER_SPRITE + 2];
    }

    /**
     * Liefert eine Prüfsumme der zuletzt berechneten CPU-Positionen (verhindert Wegoptimieren der Referenz).
     *
     * @return Prüfsumme
     */
    public double checksum() {
        return checksum;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void setUp(ShowcaseBenchmarkSuite.GpuProbe gpu) {
        gpu.allocate((long) data.length * Float.BYTES);
    }

    @Override
    public void frame(int frame, ShowcaseBenchmarkSuite.GpuProbe gpu) {
        float time = frame * FRAME_SECONDS;
        if (backend == null) {
            float[] c = new float[2];
            double sum = 0;
            for (int i = 0; i < SPRITE_COUNT; i++) {
                centre(i, time, c);
                positions[i * 2] = c[0];
                positions[i * 2 + 1] = c[1];
                sum += c[0] + c[1];
            }
            checksum = sum;
            gpu.drawCalls(1);
        } else {
            backend.renderFrame(time);
            gpu.drawCalls(backend.drawCallsLastFrame());
        }
    }

    @Override
    public void tearDown(ShowcaseBenchmarkSuite.GpuProbe gpu) {
        gpu.allocate(-(long) data.length * Float.BYTES);
    }
}
