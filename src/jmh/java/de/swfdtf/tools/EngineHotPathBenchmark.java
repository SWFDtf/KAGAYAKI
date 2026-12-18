package de.swfdtf.tools;

import de.swfdtf.audio.AudioBusMatrix;
import de.swfdtf.ecs.ArchetypeChunk;
import de.swfdtf.ecs.ComponentType;
import de.swfdtf.ecs.EcsWorld;
import de.swfdtf.graphics.MultiDrawIndirectBatcher;
import de.swfdtf.graphics.OpenTypeFontBuilder;
import de.swfdtf.graphics.OpenTypeFontFile;
import de.swfdtf.graphics.OpenTypeShaper;
import de.swfdtf.graphics.TextShaper;
import de.swfdtf.parser.VJavaLexer;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.TearDown;
import org.openjdk.jmh.annotations.Warmup;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * JMH-Mikrobenchmark-Suite für die heißen Engine-Pfade ({@code #3231}): Lexer, ECS-Iteration, Batch-Aufbau,
 * Text-Shaping und Audio-Mixing. Jede Messung läuft in drei isolierten JVM-Forks mit festem Heap und Serial-GC
 * (weniger GC-Rauschen); der Task {@code ./gradlew jmh} ergänzt den GC-Profiler ({@code -prof gc}) und liefert so Durchsatz <em>und</em>
 * Allokationsrate ({@code gc.alloc.rate.norm}) im JSON-Profil.
 */
@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 8, time = 2)
@Fork(value = 3, jvmArgsAppend = {"-Xms1g", "-Xmx1g", "-Xmn600m", "-XX:+UseSerialGC",
        "-XX:+AlwaysPreTouch"})
public class EngineHotPathBenchmark {

    private static final String SCRIPT = """
            define snow = Character("Schneewittchen", color="#e6edf3")
            default apples = 3

            label start:
                scene bg_forest with dissolve(0.5)
                show hero at center
                move hero to 960 540 duration 1.0 easing ease_out
                snow "Ein sonniger Tag im Wald, [apples] Aepfel gesammelt."
                menu:
                    "Weiter":
                        jump finale
                    "Warten":
                        jump finale
                if apples >= 2:
                    $ apples += 1
                    jump finale
                return

            label finale:
                "Ende."
                return
            """;

    private static final int ENTITIES = 20_000;
    private static final int SPRITES = 4_096;
    private static final int MATERIALS = 8;
    private static final int AUDIO_FRAMES = 512;
    private static final int AUDIO_BLOCKS = 8;
    private static final int SHAPING_PARAGRAPHS = 4;

    private String lexerSource;
    private EcsWorld world;
    private ComponentType position;
    private ComponentType velocity;
    private MultiDrawIndirectBatcher batcher;
    private OpenTypeShaper shaper;
    private String shapedText;
    private AudioBusMatrix bus;
    private Map<String, float[]> busInputs;
    private float[] master;

    /** Baut alle Arbeitslasten einmalig je Fork auf. */
    @Setup(Level.Trial)
    public void setUp() {
        lexerSource = SCRIPT.repeat(40);

        world = new EcsWorld(ENTITIES + 16);
        position = world.floatComponent("Position", 3);
        velocity = world.floatComponent("Velocity", 3);
        for (int i = 0; i < ENTITIES; i++) {
            long e = world.spawn(position, velocity);
            world.setFloat(e, velocity, 0, 1.0f + i % 7);
        }

        batcher = new MultiDrawIndirectBatcher(SPRITES, MATERIALS, new MultiDrawIndirectBatcher.RecordingBackend(64));
        for (int m = 0; m < MATERIALS; m++) {
            batcher.registerMaterial("sprite" + m, m);
        }

        shaper = new OpenTypeShaper(OpenTypeFontFile.parse(buildFont()));
        shapedText = "the quick brown fox jumps over the lazy dog ".repeat(8);

        bus = new AudioBusMatrix(48_000f);
        bus.addBus("music", AudioBusMatrix.MASTER);
        bus.addBus("sfx", AudioBusMatrix.MASTER);
        bus.addBus("voice", AudioBusMatrix.MASTER);
        busInputs = new HashMap<>();
        for (String name : List.of("music", "sfx", "voice")) {
            float[] in = new float[AUDIO_FRAMES];
            for (int i = 0; i < AUDIO_FRAMES; i++) {
                in[i] = (float) Math.sin(i * 0.05 * (1 + name.length()));
            }
            busInputs.put(name, in);
        }
        master = new float[AUDIO_FRAMES];
    }

    /** Gibt die ECS-Welt frei. */
    @TearDown(Level.Trial)
    public void tearDown() {
        world.close();
    }

    /**
     * Lexer über ein 40-fach wiederholtes Skript.
     *
     * @return Tokenanzahl (gegen Dead-Code-Eliminierung)
     */
    @Benchmark
    public int lexer() {
        return VJavaLexer.tokenize(lexerSource, "bench.vjava").size();
    }

    /**
     * ECS-Iteration: Position += Velocity über alle Chunks.
     *
     * @return verarbeitete Entities
     */
    @Benchmark
    public int ecsIteration() {
        int[] processed = new int[1];
        world.forEachChunk(0L, chunk -> processed[0] += integrate(chunk));
        return processed[0];
    }

    private int integrate(ArchetypeChunk chunk) {
        float[] pos = chunk.floatColumnForWrite(position);
        float[] vel = chunk.floatColumn(velocity);
        int n = chunk.size() * 3;
        for (int i = 0; i < n; i++) {
            pos[i] += vel[i] * 0.016f;
        }
        return chunk.size();
    }

    /**
     * Batch-Aufbau: 4096 Sprites in 8 Material-Buckets sortieren und als Indirect-Commands schreiben.
     *
     * @return Draw-Calls
     */
    @Benchmark
    public int batchBuild() {
        batcher.beginFrame();
        for (int i = 0; i < SPRITES; i++) {
            batcher.submit(i % MATERIALS, i, i * 0.5f, 16f, 16f, 0f, 0, 0xFFFFFFFF, 0.5f);
        }
        return batcher.endFrame();
    }

    /**
     * Text-Shaping von vier 352 Zeichen langen Absätzen.
     *
     * @return Gesamtvorschub
     */
    @Benchmark
    public int textShaping() {
        int advance = 0;
        for (int i = 0; i < SHAPING_PARAGRAPHS; i++) {
            advance += shaper.shape(shapedText, "latn", TextShaper.Direction.LTR).totalAdvance();
        }
        return advance;
    }

    /**
     * Audio-Mixing: acht 512-Frame-Blöcke über drei Busse mit Master-Filterkette.
     *
     * @return erster Master-Sample (gegen Dead-Code-Eliminierung)
     */
    @Benchmark
    public float audioMixing() {
        for (int block = 0; block < AUDIO_BLOCKS; block++) {
            bus.process(busInputs, master, AUDIO_FRAMES);
        }
        return master[AUDIO_FRAMES - 1];
    }

    private static byte[] buildFont() {
        OpenTypeFontBuilder b = new OpenTypeFontBuilder("BenchFont", 1000, 800, -200);
        int space = b.addGlyph("space", 300, List.of());
        b.mapCodepoint(' ', space);
        int[] ids = new int[26];
        for (int c = 0; c < 26; c++) {
            ids[c] = b.addGlyph("g" + c, 450 + 10 * c,
                    List.of(OpenTypeFontBuilder.rectangle(50, 0, 400, 600)));
            b.mapCodepoint('a' + c, ids[c]);
        }
        int ligature = b.addGlyph("t_h", 800, List.of(OpenTypeFontBuilder.rectangle(50, 0, 700, 600)));
        b.addLigature("latn", "liga", ligature, ids['t' - 'a'], ids['h' - 'a']);
        b.addPairAdjustment("latn", "kern", ids['o' - 'a'], ids['v' - 'a'], -60);
        return b.build();
    }
}
