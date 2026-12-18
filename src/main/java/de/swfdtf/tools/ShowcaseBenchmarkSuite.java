package de.swfdtf.tools;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineVersion;
import de.swfdtf.gameplay.GenreSubsystem;
import de.swfdtf.gameplay.GenreSubsystemRegistry;
import de.swfdtf.gameplay.SeededRandom;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;

import java.io.IOException;
import java.io.PrintStream;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Reproduzierbare Benchmark-Harness über alle Showcase-Szenen ({@code #3026}). Jede {@link ShowcaseScene} läuft
 * nach einer Warmup-Phase über eine feste Anzahl Frames; gemessen werden Frame-Zeiten (min/avg/p95/p99/max),
 * Draw-Calls der Mess-Frames, VRAM-Delta (Saldo von Szenen-Setup bis Messende) und GC-Pausen (über
 * {@link GarbageCollectorMXBean}). Das Ergebnis wird als JSON-Report
 * (Schema {@link #SCHEMA_ID}) geschrieben und vor dem Schreiben gegen das Schema validiert.
 *
 * <p><b>Ehrliche Einordnung:</b> Draw-Calls und VRAM stammen aus einer {@link GpuProbe}. Die mitgelieferte
 * Referenz {@link SimulatedGpuProbe} zählt die von den Szenen abgesetzten Batches und Texturallokationen headless
 * ({@code "gpuMetricsSource": "headless-simulated"}); echte GPU-Zähler erfordern eine GL-/Vulkan-Implementierung
 * der Probe. Frame-Zeiten messen die CPU-Arbeit der Szenen ohne Rendering.</p>
 *
 * <p><b>Pass-Dauern ({@code #3048}):</b> Szenen mit mehreren Render-Passes melden deren Dauer je Frame über
 * {@link GpuProbe#passNanos(String, long)}; der Report enthält sie getrennt je Pass unter {@code gpuPassMs}
 * (Stichproben, min/avg/p95/p99/max in ms), z. B. {@code light_culling} und {@code shadow_map}.</p>
 *
 * <p>CLI: {@code --benchmark-suite [--frames N] [--warmup N] [--output pfad]}; Standardausgabe
 * {@code build/reports/benchmark.json} relativ zum Arbeitsverzeichnis.</p>
 */
public final class ShowcaseBenchmarkSuite {

    /** Schema-Kennung des Reports. */
    public static final String SCHEMA_ID = "kagayaki.benchmark/v1";
    /** CLI-Schalter. */
    public static final String CLI_FLAG = "--benchmark-suite";
    /** Standard-Frameanzahl. */
    public static final int DEFAULT_FRAMES = 1_200;
    /** Standard-Warmup-Frames. */
    public static final int DEFAULT_WARMUP = 120;
    /** Standard-Ausgabepfad relativ zum Arbeitsverzeichnis. */
    public static final String DEFAULT_OUTPUT = "build/reports/benchmark.json";
    /** Exit-Code bei ungültigen Argumenten. */
    public static final int EXIT_USAGE = 1;
    /** Exit-Code bei schemawidrigem Report. */
    public static final int EXIT_INVALID_REPORT = 3;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /**
     * SPI für GPU-Metriken. Implementierungen mit echtem Grafik-Backend lesen Treiberzähler; die Referenz
     * {@link SimulatedGpuProbe} zählt headless.
     */
    public interface GpuProbe {

        /**
         * Kennzeichnung der Metrikquelle im Report.
         *
         * @return z. B. {@code "headless-simulated"}
         */
        String source();

        /**
         * Meldet abgesetzte Draw-Calls.
         *
         * @param count Anzahl
         */
        void drawCalls(int count);

        /**
         * Meldet eine VRAM-Allokation (negativ = Freigabe).
         *
         * @param bytes Bytes
         */
        void allocate(long bytes);

        /**
         * Liefert die Draw-Calls seit dem letzten {@link #reset()}.
         *
         * @return Draw-Calls
         */
        long totalDrawCalls();

        /**
         * Liefert den VRAM-Saldo seit dem letzten {@link #reset()}.
         *
         * @return Bytes
         */
        long vramDelta();

        /** Setzt alle Zähler zurück. */
        void reset();

        /**
         * Meldet die Dauer eines benannten Render-Passes im aktuellen Frame ({@code #3048}), z. B.
         * {@code light_culling} oder {@code shadow_map}. Echte Backends melden GPU-Zeit aus
         * {@code GL_TIME_ELAPSED}-Queries, die headless-Referenz die CPU-Zeit der Referenz-Passes. Standard: ignoriert.
         *
         * @param pass  Pass-Name
         * @param nanos Dauer in Nanosekunden ({@code >= 0})
         */
        default void passNanos(String pass, long nanos) {
        }

        /**
         * Liefert die seit {@link #resetPasses()} gemeldeten Pass-Dauern je Pass (eine Messung je Meldung).
         *
         * @return Pass-Name auf Nanosekunden in Meldungsreihenfolge; Standard: leer
         */
        default Map<String, long[]> passSamples() {
            return Map.of();
        }

        /** Verwirft die gemeldeten Pass-Dauern; die Suite ruft dies nach dem Warmup jeder Szene. */
        default void resetPasses() {
        }
    }

    /**
     * Referenz der {@link GpuProbe}: zählt gemeldete Batches, Allokationen und Pass-Dauern. Standardmäßig als
     * {@code headless-simulated} gekennzeichnet; Backends mit echten Treiberzählern übergeben ihre Quelle selbst.
     */
    public static final class SimulatedGpuProbe implements GpuProbe {
        private final String source;
        private final Map<String, List<Long>> passes = new LinkedHashMap<>();
        private long draws;
        private long vram;

        /** Erzeugt die Probe mit der Quelle {@code headless-simulated}. */
        public SimulatedGpuProbe() {
            this("headless-simulated");
        }

        /**
         * Erzeugt die Probe mit eigener Quellenkennung (z. B. {@code opengl-timer-query}).
         *
         * @param source Kennung der Metrikquelle im Report
         */
        public SimulatedGpuProbe(String source) {
            this.source = source;
        }

        @Override
        public String source() {
            return source;
        }

        @Override
        public void passNanos(String pass, long nanos) {
            passes.computeIfAbsent(pass, k -> new ArrayList<>()).add(Math.max(0, nanos));
        }

        @Override
        public Map<String, long[]> passSamples() {
            Map<String, long[]> copy = new LinkedHashMap<>();
            passes.forEach((name, values) -> copy.put(name, values.stream().mapToLong(Long::longValue).toArray()));
            return copy;
        }

        @Override
        public void resetPasses() {
            passes.clear();
        }

        @Override
        public void drawCalls(int count) {
            draws += count;
        }

        @Override
        public void allocate(long bytes) {
            vram += bytes;
        }

        @Override
        public long totalDrawCalls() {
            return draws;
        }

        @Override
        public long vramDelta() {
            return vram;
        }

        @Override
        public void reset() {
            draws = 0;
            vram = 0;
            passes.clear();
        }
    }

    /** Eine Showcase-Szene der Suite. */
    public interface ShowcaseScene {

        /**
         * Stabile Szenen-ID.
         *
         * @return ID
         */
        String id();

        /**
         * Bereitet die Szene vor (nicht gemessen).
         *
         * @param gpu GPU-Probe
         * @throws IOException bei Ressourcenfehlern
         */
        void setUp(GpuProbe gpu) throws IOException;

        /**
         * Simuliert einen Frame.
         *
         * @param frame Frame-Index (Warmup und Messung fortlaufend)
         * @param gpu   GPU-Probe
         */
        void frame(int frame, GpuProbe gpu);

        /**
         * Gibt Ressourcen frei.
         *
         * @param gpu GPU-Probe
         */
        void tearDown(GpuProbe gpu);
    }

    /**
     * Frame-Zeit-Statistik in Millisekunden.
     *
     * @param min Minimum
     * @param avg Mittelwert
     * @param p95 95. Perzentil
     * @param p99 99. Perzentil
     * @param max Maximum
     */
    public record FrameStats(double min, double avg, double p95, double p99, double max) {

        /**
         * Berechnet die Statistik (Perzentile nach Nearest-Rank).
         *
         * @param nanos Frame-Zeiten in Nanosekunden (nicht leer)
         * @return Statistik
         */
        public static FrameStats of(long[] nanos) {
            long[] sorted = nanos.clone();
            Arrays.sort(sorted);
            double sum = 0;
            for (long n : sorted) {
                sum += n;
            }
            return new FrameStats(ms(sorted[0]), sum / sorted.length / 1e6, ms(rank(sorted, 0.95)),
                    ms(rank(sorted, 0.99)), ms(sorted[sorted.length - 1]));
        }

        private static long rank(long[] sorted, double p) {
            int index = (int) Math.ceil(p * sorted.length) - 1;
            return sorted[Math.max(0, Math.min(sorted.length - 1, index))];
        }

        private static double ms(long nanos) {
            return nanos / 1e6;
        }
    }

    private final List<ShowcaseScene> scenes;
    private final GpuProbe gpu;

    /**
     * Erzeugt eine Suite.
     *
     * @param scenes Szenen
     * @param gpu    GPU-Probe
     */
    public ShowcaseBenchmarkSuite(List<ShowcaseScene> scenes, GpuProbe gpu) {
        this.scenes = List.copyOf(scenes);
        this.gpu = gpu;
    }

    /**
     * Liefert die Standard-Showcase-Szenen: Visual-Novel-Dialog (FULL_DEMO-Vorlage im {@link ScriptRuntime}),
     * 2D-Sprite-Batching, CPU-Partikel und alle sieben Genre-Kernel-Module.
     *
     * @return Szenen
     */
    public static List<ShowcaseScene> defaultScenes() {
        return List.of(new DialogueScene(), new SpriteBatchScene(), new ParticleScene(), new GenreKernelScene());
    }

    /**
     * Führt alle Szenen aus und liefert den Report.
     *
     * @param frames Mess-Frames je Szene ({@code > 0})
     * @param warmup Warmup-Frames je Szene ({@code >= 0})
     * @return Report-JSON
     * @throws IOException bei Szenen-Ressourcenfehlern
     */
    public JsonObject run(int frames, int warmup) throws IOException {
        if (frames <= 0 || warmup < 0) {
            throw new IllegalArgumentException("frames > 0 und warmup >= 0 erforderlich");
        }
        JsonObject report = new JsonObject();
        report.addProperty("schema", SCHEMA_ID);
        report.addProperty("engineVersion", EngineVersion.VERSION);
        report.addProperty("frames", frames);
        report.addProperty("warmupFrames", warmup);
        report.addProperty("gpuMetricsSource", gpu.source());
        JsonObject env = new JsonObject();
        env.addProperty("javaVersion", System.getProperty("java.version"));
        env.addProperty("os", System.getProperty("os.name") + " " + System.getProperty("os.arch"));
        env.addProperty("processors", Runtime.getRuntime().availableProcessors());
        report.add("environment", env);
        JsonArray sceneArray = new JsonArray();
        for (ShowcaseScene scene : scenes) {
            sceneArray.add(runScene(scene, frames, warmup));
        }
        report.add("scenes", sceneArray);
        return report;
    }

    private JsonObject runScene(ShowcaseScene scene, int frames, int warmup) throws IOException {
        gpu.reset();
        scene.setUp(gpu);
        try {
            for (int i = 0; i < warmup; i++) {
                scene.frame(i, gpu);
            }
            gpu.resetPasses();
            long drawsBefore = gpu.totalDrawCalls();
            long gcCount0 = gcCount();
            long gcTime0 = gcTimeMs();
            long[] nanos = new long[frames];
            for (int i = 0; i < frames; i++) {
                long start = System.nanoTime();
                scene.frame(warmup + i, gpu);
                nanos[i] = System.nanoTime() - start;
            }
            long gcCount = gcCount() - gcCount0;
            long gcTime = gcTimeMs() - gcTime0;
            long draws = gpu.totalDrawCalls() - drawsBefore;
            FrameStats stats = FrameStats.of(nanos);
            JsonObject json = new JsonObject();
            json.addProperty("id", scene.id());
            json.addProperty("frames", frames);
            JsonObject ft = new JsonObject();
            ft.addProperty("min", stats.min());
            ft.addProperty("avg", stats.avg());
            ft.addProperty("p95", stats.p95());
            ft.addProperty("p99", stats.p99());
            ft.addProperty("max", stats.max());
            json.add("frameTimeMs", ft);
            JsonObject dc = new JsonObject();
            dc.addProperty("total", draws);
            dc.addProperty("avgPerFrame", draws / (double) frames);
            json.add("drawCalls", dc);
            json.addProperty("vramDeltaBytes", gpu.vramDelta());
            Map<String, long[]> passes = gpu.passSamples();
            if (!passes.isEmpty()) {
                JsonObject passJson = new JsonObject();
                for (Map.Entry<String, long[]> pass : passes.entrySet()) {
                    FrameStats passStats = FrameStats.of(pass.getValue());
                    JsonObject p = new JsonObject();
                    p.addProperty("samples", pass.getValue().length);
                    p.addProperty("min", passStats.min());
                    p.addProperty("avg", passStats.avg());
                    p.addProperty("p95", passStats.p95());
                    p.addProperty("p99", passStats.p99());
                    p.addProperty("max", passStats.max());
                    passJson.add(pass.getKey(), p);
                }
                json.add("gpuPassMs", passJson);
            }
            JsonObject gc = new JsonObject();
            gc.addProperty("count", gcCount);
            gc.addProperty("pauseMs", gcTime);
            json.add("gc", gc);
            return json;
        } finally {
            scene.tearDown(gpu);
        }
    }

    /**
     * Validiert einen Report gegen das Schema {@link #SCHEMA_ID}.
     *
     * @param report Report-JSON
     * @return Liste der Schemaverstöße (leer = gültig)
     */
    public static List<String> validateReport(JsonObject report) {
        List<String> errors = new ArrayList<>();
        if (!SCHEMA_ID.equals(text(report, "schema"))) {
            errors.add("schema muss " + SCHEMA_ID + " sein");
        }
        for (String field : List.of("engineVersion", "gpuMetricsSource")) {
            if (text(report, field) == null || text(report, field).isBlank()) {
                errors.add(field + " fehlt");
            }
        }
        long frames = number(report, "frames", errors, "frames");
        number(report, "warmupFrames", errors, "warmupFrames");
        if (!report.has("environment") || !report.get("environment").isJsonObject()) {
            errors.add("environment fehlt");
        }
        if (!report.has("scenes") || !report.get("scenes").isJsonArray()
                || report.getAsJsonArray("scenes").isEmpty()) {
            errors.add("scenes muss ein nicht-leeres Array sein");
            return errors;
        }
        Set<String> ids = new HashSet<>();
        for (JsonElement el : report.getAsJsonArray("scenes")) {
            if (!el.isJsonObject()) {
                errors.add("Szene ist kein Objekt");
                continue;
            }
            JsonObject scene = el.getAsJsonObject();
            String id = text(scene, "id");
            String p = "scenes[" + id + "].";
            if (id == null || !ids.add(id)) {
                errors.add("Szenen-ID fehlt oder doppelt: " + id);
            }
            if (number(scene, "frames", errors, p + "frames") != frames) {
                errors.add(p + "frames weicht von frames ab");
            }
            JsonObject ft = object(scene, "frameTimeMs", errors, p);
            if (ft != null) {
                double min = decimal(ft, "min", errors, p);
                double avg = decimal(ft, "avg", errors, p);
                double p95 = decimal(ft, "p95", errors, p);
                double p99 = decimal(ft, "p99", errors, p);
                double max = decimal(ft, "max", errors, p);
                if (!(min <= avg && avg <= max && min <= p95 && p95 <= p99 && p99 <= max)) {
                    errors.add(p + "frameTimeMs verletzt min <= avg/p95 <= p99 <= max");
                }
            }
            JsonObject dc = object(scene, "drawCalls", errors, p);
            if (dc != null) {
                number(dc, "total", errors, p + "drawCalls.total");
                decimal(dc, "avgPerFrame", errors, p + "drawCalls.");
            }
            if (!scene.has("vramDeltaBytes") || !scene.get("vramDeltaBytes").isJsonPrimitive()
                    || !scene.getAsJsonPrimitive("vramDeltaBytes").isNumber()) {
                errors.add(p + "vramDeltaBytes fehlt");
            }
            if (scene.has("gpuPassMs")) {
                validatePasses(scene, errors, p);
            }
            JsonObject gc = object(scene, "gc", errors, p);
            if (gc != null) {
                number(gc, "count", errors, p + "gc.count");
                number(gc, "pauseMs", errors, p + "gc.pauseMs");
            }
        }
        return errors;
    }

    private static void validatePasses(JsonObject scene, List<String> errors, String prefix) {
        JsonObject passes = object(scene, "gpuPassMs", errors, prefix);
        if (passes == null) {
            return;
        }
        if (passes.size() == 0) {
            errors.add(prefix + "gpuPassMs darf nicht leer sein");
        }
        for (Map.Entry<String, JsonElement> entry : passes.entrySet()) {
            String q = prefix + "gpuPassMs." + entry.getKey() + ".";
            if (!entry.getValue().isJsonObject()) {
                errors.add(q + " ist kein Objekt");
                continue;
            }
            JsonObject pass = entry.getValue().getAsJsonObject();
            if (number(pass, "samples", errors, q + "samples") < 1) {
                errors.add(q + "samples muss >= 1 sein");
            }
            double min = decimal(pass, "min", errors, q);
            double avg = decimal(pass, "avg", errors, q);
            double p95 = decimal(pass, "p95", errors, q);
            double p99 = decimal(pass, "p99", errors, q);
            double max = decimal(pass, "max", errors, q);
            if (!(min <= avg && avg <= max && min <= p95 && p95 <= p99 && p99 <= max)) {
                errors.add(q + " verletzt min <= avg/p95 <= p99 <= max");
            }
        }
    }

    /**
     * Prüft, ob die Argumente die Benchmark-Suite anfordern.
     *
     * @param args CLI-Argumente
     * @return {@code true}, wenn {@link #CLI_FLAG} enthalten ist
     */
    public static boolean isRequested(String[] args) {
        return args != null && Arrays.asList(args).contains(CLI_FLAG);
    }

    /**
     * CLI-Einstieg ohne {@link System#exit(int)}.
     *
     * @param args       {@code --benchmark-suite [--frames N] [--warmup N] [--output pfad]}
     * @param workingDir Basis für relative Ausgabepfade
     * @param out        Ausgabestrom
     * @return Exit-Code ({@code 0}, {@link #EXIT_USAGE} oder {@link #EXIT_INVALID_REPORT})
     */
    public static int runCli(String[] args, Path workingDir, PrintStream out) {
        int frames = DEFAULT_FRAMES;
        int warmup = DEFAULT_WARMUP;
        Path output = workingDir.resolve(DEFAULT_OUTPUT);
        try {
            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "--frames" -> frames = Integer.parseInt(args[++i]);
                    case "--warmup" -> warmup = Integer.parseInt(args[++i]);
                    case "--output" -> output = workingDir.resolve(args[++i]);
                    default -> {
                        // Andere Engine-Argumente werden ignoriert.
                    }
                }
            }
            JsonObject report = new ShowcaseBenchmarkSuite(defaultScenes(), new SimulatedGpuProbe())
                    .run(frames, warmup);
            List<String> errors = validateReport(report);
            if (!errors.isEmpty()) {
                out.println("Benchmark-Report verletzt das Schema: " + errors);
                return EXIT_INVALID_REPORT;
            }
            Files.createDirectories(output.toAbsolutePath().getParent());
            Files.writeString(output, GSON.toJson(report) + "\n", StandardCharsets.UTF_8);
            for (JsonElement scene : report.getAsJsonArray("scenes")) {
                JsonObject s = scene.getAsJsonObject();
                JsonObject ft = s.getAsJsonObject("frameTimeMs");
                out.printf(Locale.ROOT, "%-18s avg %.3f ms  p95 %.3f ms  p99 %.3f ms  draws/frame %.1f%n",
                        s.get("id").getAsString(), ft.get("avg").getAsDouble(), ft.get("p95").getAsDouble(),
                        ft.get("p99").getAsDouble(), s.getAsJsonObject("drawCalls").get("avgPerFrame").getAsDouble());
            }
            out.println("Benchmark-Report: " + output.toAbsolutePath());
            return 0;
        } catch (ArrayIndexOutOfBoundsException | IllegalArgumentException ex) {
            out.println("Aufruf: " + CLI_FLAG + " [--frames N] [--warmup N] [--output pfad] (" + ex.getMessage() + ")");
            return EXIT_USAGE;
        } catch (IOException ex) {
            out.println("Benchmark fehlgeschlagen: " + ex.getMessage());
            return EXIT_USAGE;
        }
    }

    private static long gcCount() {
        long sum = 0;
        for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
            sum += Math.max(0, bean.getCollectionCount());
        }
        return sum;
    }

    private static long gcTimeMs() {
        long sum = 0;
        for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
            sum += Math.max(0, bean.getCollectionTime());
        }
        return sum;
    }

    private static String text(JsonObject obj, String field) {
        JsonElement el = obj.get(field);
        return el != null && el.isJsonPrimitive() && el.getAsJsonPrimitive().isString() ? el.getAsString() : null;
    }

    private static JsonObject object(JsonObject obj, String field, List<String> errors, String prefix) {
        JsonElement el = obj.get(field);
        if (el == null || !el.isJsonObject()) {
            errors.add(prefix + field + " fehlt");
            return null;
        }
        return el.getAsJsonObject();
    }

    private static long number(JsonObject obj, String field, List<String> errors, String label) {
        JsonElement el = obj.get(field);
        if (el == null || !el.isJsonPrimitive() || !el.getAsJsonPrimitive().isNumber()) {
            errors.add(label + " fehlt oder ist keine Zahl");
            return -1;
        }
        double value = el.getAsDouble();
        if (value < 0 || value != Math.rint(value)) {
            errors.add(label + " muss eine nicht-negative Ganzzahl sein");
        }
        return el.getAsLong();
    }

    private static double decimal(JsonObject obj, String field, List<String> errors, String prefix) {
        JsonElement el = obj.get(field);
        if (el == null || !el.isJsonPrimitive() || !el.getAsJsonPrimitive().isNumber()
                || !Double.isFinite(el.getAsDouble()) || el.getAsDouble() < 0) {
            errors.add(prefix + field + " muss eine endliche Zahl >= 0 sein");
            return Double.NaN;
        }
        return el.getAsDouble();
    }

    /** Visual-Novel-Dialog: FULL_DEMO-Vorlage im headless {@link ScriptRuntime}. */
    private static final class DialogueScene implements ShowcaseScene {
        private Path dir;
        private ScriptRuntime runtime;

        @Override
        public String id() {
            return "vn_dialogue";
        }

        @Override
        public void setUp(GpuProbe gpu) throws IOException {
            dir = Files.createTempDirectory("kagayaki-bench-vn");
            Path root = OfficialTemplateCatalog.materialize(ProjectTemplateGenerator.TemplateType.FULL_DEMO,
                    dir.resolve("full_demo"));
            EngineAPI engine = new EngineAPI(EngineConfig.builder().projectDir(root).headless(true).build());
            engine.getLogger().setConsoleOutputEnabled(false);
            runtime = new ScriptRuntime(ProjectScanner.scan(root), engine);
            runtime.start();
            gpu.allocate(2L * 1920 * 1080 * 4);
        }

        @Override
        public void frame(int frame, GpuProbe gpu) {
            if (frame % 4 == 0) {
                switch (runtime.getStatus()) {
                    case WAITING_MENU -> runtime.choose(runtime.getActiveMenu().options().stream()
                            .filter(o -> o.visible() && o.enabled()).findFirst().orElseThrow().index());
                    case WAITING_INPUT -> runtime.submitInput("Bench");
                    case ENDED -> runtime.start();
                    default -> runtime.advance();
                }
            }
            runtime.update(1.0 / 60.0);
            gpu.drawCalls(3);
        }

        @Override
        public void tearDown(GpuProbe gpu) {
            gpu.allocate(-2L * 1920 * 1080 * 4);
            deleteTree(dir);
        }
    }

    /** 2D-Sprite-Batching: 4.000 Sprites, nach Textur sortiert, ein Draw-Call je Textur-Batch. */
    private static final class SpriteBatchScene implements ShowcaseScene {
        private static final int SPRITES = 4_000;
        private static final int TEXTURES = 12;
        private final float[] x = new float[SPRITES];
        private final float[] y = new float[SPRITES];
        private final float[] angle = new float[SPRITES];
        private final int[] texture = new int[SPRITES];
        private final float[] vertices = new float[SPRITES * 8];
        private final Integer[] order = new Integer[SPRITES];

        @Override
        public String id() {
            return "sprite_batch_2d";
        }

        @Override
        public void setUp(GpuProbe gpu) {
            SeededRandom rng = new SeededRandom(3026L);
            for (int i = 0; i < SPRITES; i++) {
                x[i] = rng.nextInt(1920);
                y[i] = rng.nextInt(1080);
                texture[i] = rng.nextInt(TEXTURES);
                order[i] = i;
            }
            gpu.allocate((long) TEXTURES * 256 * 256 * 4 + (long) SPRITES * 8 * Float.BYTES);
        }

        @Override
        public void frame(int frame, GpuProbe gpu) {
            for (int i = 0; i < SPRITES; i++) {
                angle[i] += 0.01f;
                float c = (float) Math.cos(angle[i]) * 16f;
                float s = (float) Math.sin(angle[i]) * 16f;
                int v = i * 8;
                vertices[v] = x[i] - c + s;
                vertices[v + 1] = y[i] - s - c;
                vertices[v + 2] = x[i] + c + s;
                vertices[v + 3] = y[i] + s - c;
                vertices[v + 4] = x[i] + c - s;
                vertices[v + 5] = y[i] + s + c;
                vertices[v + 6] = x[i] - c - s;
                vertices[v + 7] = y[i] - s + c;
            }
            Arrays.sort(order, Comparator.comparingInt(i -> texture[i]));
            int batches = 0;
            int last = -1;
            for (Integer index : order) {
                if (texture[index] != last) {
                    batches++;
                    last = texture[index];
                }
            }
            gpu.drawCalls(batches);
        }

        @Override
        public void tearDown(GpuProbe gpu) {
            gpu.allocate(-((long) TEXTURES * 256 * 256 * 4 + (long) SPRITES * 8 * Float.BYTES));
        }
    }

    /** CPU-Partikel: 20.000 Partikel mit Schwerkraft, Lebensdauer und Respawn, ein instanzierter Draw-Call. */
    private static final class ParticleScene implements ShowcaseScene {
        private static final int COUNT = 20_000;
        private final float[] px = new float[COUNT];
        private final float[] py = new float[COUNT];
        private final float[] vx = new float[COUNT];
        private final float[] vy = new float[COUNT];
        private final float[] life = new float[COUNT];
        private SeededRandom rng;

        @Override
        public String id() {
            return "particles_cpu";
        }

        @Override
        public void setUp(GpuProbe gpu) {
            rng = new SeededRandom(1426L);
            for (int i = 0; i < COUNT; i++) {
                spawn(i);
            }
            gpu.allocate((long) COUNT * 4 * Float.BYTES);
        }

        @Override
        public void frame(int frame, GpuProbe gpu) {
            float dt = 1f / 60f;
            for (int i = 0; i < COUNT; i++) {
                vy[i] += 300f * dt;
                px[i] += vx[i] * dt;
                py[i] += vy[i] * dt;
                life[i] -= dt;
                if (life[i] <= 0f || py[i] > 1080f) {
                    spawn(i);
                }
            }
            gpu.drawCalls(1);
        }

        @Override
        public void tearDown(GpuProbe gpu) {
            gpu.allocate(-(long) COUNT * 4 * Float.BYTES);
        }

        private void spawn(int i) {
            px[i] = 960f;
            py[i] = 540f;
            vx[i] = rng.nextInt(400) - 200f;
            vy[i] = -rng.nextInt(400);
            life[i] = 1f + rng.nextInt(200) / 100f;
        }
    }

    /** Alle sieben Genre-Kernel-Module mit je einem Bot-Befehl und Tick pro Frame. */
    private static final class GenreKernelScene implements ShowcaseScene {
        private GenreSubsystemRegistry registry;
        private SeededRandom rng;

        @Override
        public String id() {
            return "genre_kernels";
        }

        @Override
        public void setUp(GpuProbe gpu) {
            registry = GenreSubsystemRegistry.withDefaults();
            rng = new SeededRandom(3024L);
            for (String id : registry.ids()) {
                registry.activate(id, 3024L);
            }
            gpu.allocate(1024L * 1024 * 4);
        }

        @Override
        public void frame(int frame, GpuProbe gpu) {
            for (GenreSubsystem subsystem : registry.activeSubsystems()) {
                List<List<String>> commands = subsystem.suggestedCommands();
                if (!commands.isEmpty()) {
                    List<String> line = commands.get(rng.nextInt(commands.size()));
                    subsystem.execute(line.get(0), line.subList(1, line.size()));
                }
            }
            registry.tickAll();
            gpu.drawCalls(registry.activeSubsystems().size() + 1);
        }

        @Override
        public void tearDown(GpuProbe gpu) {
            registry.disposeAll();
            gpu.allocate(-1024L * 1024 * 4);
        }
    }

    private static void deleteTree(Path dir) {
        if (dir == null) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(p);
            }
        } catch (IOException ignored) {
            // Temporäre Dateien – Aufräumfehler sind unkritisch.
        }
    }
}
