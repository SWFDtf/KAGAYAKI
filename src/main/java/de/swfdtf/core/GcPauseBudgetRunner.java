package de.swfdtf.core;

import com.sun.management.GarbageCollectionNotificationInfo;
import jdk.jfr.Recording;
import jdk.jfr.consumer.RecordedEvent;
import jdk.jfr.consumer.RecordingFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import javax.management.ListenerNotFoundException;
import javax.management.NotificationEmitter;
import javax.management.NotificationListener;
import javax.management.openmbean.CompositeData;

/**
 * GC-Pause- und Safepoint-Latenz-Budget-Runner für ZGC und G1GC ({@code #3256}).
 *
 * <p>Misst reale Stop-the-World-Pausen über {@link GarbageCollectionNotificationInfo} (getrennt von
 * nebenläufigen ZGC-/G1-Zyklen) sowie hochauflösende {@code jdk.GCPhasePause}- und
 * {@code jdk.SafepointBegin}-Events via Java Flight Recorder während intensiver Dialog- und
 * Asset-Streaming-Phasen.</p>
 */
public final class GcPauseBudgetRunner {

    /** Standardbudget für maximale Stop-the-World-Pausen unter ZGC in ms. */
    public static final double DEFAULT_ZGC_MAX_PAUSE_MS = 2.0;

    /** Standarddauer des ZGC-Lasttests ({@code 60 s}). */
    public static final Duration DEFAULT_DURATION = Duration.ofSeconds(60);

    private static final double NANOS_PER_MS = 1_000_000.0;

    /** Erkannter oder angeforderter Garbage Collector. */
    public enum Collector {
        /** ZGC (unter Java 21/22 mit {@code -XX:+ZGenerational}). */
        ZGC,
        /** Garbage-First (G1GC). */
        G1,
        /** Serial GC. */
        SERIAL,
        /** Parallel GC. */
        PARALLEL,
        /** Sonstiger Collector. */
        OTHER
    }

    /**
     * Konfiguration eines GC-Pausen-Lasttests.
     *
     * @param duration       Messdauer (muss positiv sein)
     * @param maxPauseMs     erlaubte maximale Stop-the-World-Pause in ms ({@code > 0})
     * @param enableJfr      ob zusätzlich JFR-Phasenpausen und Safepoints aufgezeichnet werden
     */
    public record Config(Duration duration, double maxPauseMs, boolean enableJfr) {
        /** Validiert Dauer und Pausenbudget. */
        public Config {
            Objects.requireNonNull(duration, "duration must not be null");
            if (duration.isZero() || duration.isNegative()) {
                throw new IllegalArgumentException("duration muss positiv sein: " + duration);
            }
            if (!Double.isFinite(maxPauseMs) || maxPauseMs <= 0.0) {
                throw new IllegalArgumentException("maxPauseMs muss > 0 sein: " + maxPauseMs);
            }
        }
    }

    /**
     * Ergebnisbericht eines GC-Pausen-Lasttests.
     *
     * @param collector            aktiver Garbage Collector
     * @param elapsedMs            tatsächliche Messdauer in ms
     * @param iterations           ausgeführte Last-Iterationen
     * @param pauseCount           Anzahl erfasster Stop-the-World-Pausen
     * @param concurrentCycleCount Anzahl nebenläufiger GC-Zyklen (keine STW-Pause)
     * @param maxPauseMs           längste Stop-the-World-Pause in ms
     * @param p99PauseMs           99.-Perzentil der STW-Pausen in ms
     * @param maxSafepointMs       längste per JFR erfasste Safepoint-Pause in ms
     * @param maxPauseBudgetMs     konfiguriertes Pausenbudget in ms
     * @param passed               {@code true}, wenn {@code maxPauseMs <= maxPauseBudgetMs}
     * @param pauseSamplesMs       einzelne STW-Pausen in ms
     */
    public record Report(
            Collector collector,
            long elapsedMs,
            long iterations,
            int pauseCount,
            int concurrentCycleCount,
            double maxPauseMs,
            double p99PauseMs,
            double maxSafepointMs,
            double maxPauseBudgetMs,
            boolean passed,
            List<Double> pauseSamplesMs
    ) {
        /** Defensiv kopierter Listenkonstruktor. */
        public Report {
            Objects.requireNonNull(collector, "collector must not be null");
            pauseSamplesMs = pauseSamplesMs != null ? List.copyOf(pauseSamplesMs) : List.of();
        }

        /**
         * Formatiert eine kompakte Zusammenfassungszeile.
         *
         * @return lesbare Metrikzeile
         */
        public String formatSummary() {
            return String.format(
                    Locale.ROOT,
                    "collector=%s elapsed=%d ms iterations=%d pauses=%d cycles=%d "
                            + "maxPause=%.3f ms p99Pause=%.3f ms maxSafepoint=%.3f ms budget=%.3f ms passed=%s",
                    collector, elapsedMs, iterations, pauseCount, concurrentCycleCount,
                    maxPauseMs, p99PauseMs, maxSafepointMs, maxPauseBudgetMs, passed);
        }
    }

    private GcPauseBudgetRunner() {
    }

    /**
     * Erkennt den in der laufenden JVM aktiven Garbage Collector.
     *
     * @return erkannter {@link Collector}
     */
    public static Collector detectActiveCollector() {
        for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
            String name = bean.getName().toLowerCase(Locale.ROOT);
            if (name.contains("zgc")) {
                return Collector.ZGC;
            }
            if (name.contains("g1")) {
                return Collector.G1;
            }
            if (name.contains("copy") || name.contains("marksweepcompact")) {
                return Collector.SERIAL;
            }
            if (name.contains("ps scavenge") || name.contains("ps marksweep")) {
                return Collector.PARALLEL;
            }
        }
        return Collector.OTHER;
    }

    /**
     * Entscheidet, ob ein GC-MXBean-Ereignis eine echte Stop-the-World-Pause darstellt
     * (im Gegensatz zu nebenläufigen Zyklen wie {@code ZGC Cycles} oder {@code G1 Concurrent GC}).
     *
     * @param gcName Name des {@link GarbageCollectorMXBean}
     * @return {@code true} bei STW-Pause, {@code false} bei nebenläufigem Zyklus
     */
    public static boolean isStopTheWorldPause(String gcName) {
        if (gcName == null || gcName.isBlank()) {
            return false;
        }
        String lower = gcName.toLowerCase(Locale.ROOT);
        if (lower.contains("cycle") || lower.contains("concurrent")) {
            return false;
        }
        return true;
    }

    /**
     * Bewertet, ob eine maximale Pause das vorgegebene Budget einhält.
     *
     * @param maxPauseMs gemessene Maximalpause in ms
     * @param budgetMs   erlaubtes Budget in ms
     * @return {@code true}, wenn {@code maxPauseMs <= budgetMs}
     */
    public static boolean evaluateBudget(double maxPauseMs, double budgetMs) {
        return Double.isFinite(maxPauseMs) && Double.isFinite(budgetMs)
                && maxPauseMs >= 0.0 && budgetMs > 0.0 && maxPauseMs <= budgetMs;
    }

    /**
     * Führt den GC-Pausen-Lasttest in der laufenden JVM aus.
     *
     * @param config       Messkonfiguration
     * @param workloadStep auszuführender Lastschritt je Iteration
     * @return {@link Report} mit JMX- und optional JFR-Messwerten
     */
    public static Report run(Config config, Runnable workloadStep) {
        Objects.requireNonNull(config, "config must not be null");
        Objects.requireNonNull(workloadStep, "workloadStep must not be null");

        List<Double> jmxPauses = new ArrayList<>();
        int[] concurrentCycles = new int[1];
        List<NotificationEmitter> emitters = new ArrayList<>();

        NotificationListener listener = (notification, handback) -> {
            if (!GarbageCollectionNotificationInfo.GARBAGE_COLLECTION_NOTIFICATION.equals(notification.getType())) {
                return;
            }
            Object data = notification.getUserData();
            if (!(data instanceof CompositeData composite)) {
                return;
            }
            GarbageCollectionNotificationInfo info = GarbageCollectionNotificationInfo.from(composite);
            if (isStopTheWorldPause(info.getGcName())) {
                long durationMs = Math.max(0L, info.getGcInfo().getDuration());
                synchronized (jmxPauses) {
                    jmxPauses.add((double) durationMs);
                }
            } else {
                synchronized (jmxPauses) {
                    concurrentCycles[0]++;
                }
            }
        };

        for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
            if (bean instanceof NotificationEmitter emitter) {
                emitter.addNotificationListener(listener, null, null);
                emitters.add(emitter);
            }
        }

        List<Double> jfrPauses = new ArrayList<>();
        double maxSafepointMs = 0.0;
        Recording recording = null;
        Path jfrFile = null;
        long startNanos = System.nanoTime();
        long deadlineNanos = startNanos + config.duration().toNanos();
        long iterations = 0L;

        try {
            if (config.enableJfr()) {
                recording = new Recording();
                recording.setName("kagayaki-gc-pause-budget");
                recording.enable("jdk.GCPhasePause").with("stackTrace", "false");
                recording.enable("jdk.SafepointBegin").with("stackTrace", "false");
                recording.start();
            }

            while (System.nanoTime() < deadlineNanos) {
                workloadStep.run();
                iterations++;
            }

            if (recording != null) {
                recording.stop();
                jfrFile = Files.createTempFile("kagayaki-gc-pause-", ".jfr");
                recording.dump(jfrFile);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("JFR-Aufzeichnung für GC-Pausen-Test fehlgeschlagen: " + ex.getMessage(),
                    ex);
        } finally {
            if (recording != null) {
                recording.close();
            }
            for (NotificationEmitter emitter : emitters) {
                try {
                    emitter.removeNotificationListener(listener);
                } catch (ListenerNotFoundException ignored) {
                    // Bereits abgemeldet.
                }
            }
        }

        long elapsedMs = Math.max(0L, (System.nanoTime() - startNanos) / 1_000_000L);

        if (jfrFile != null) {
            try {
                for (RecordedEvent event : RecordingFile.readAllEvents(jfrFile)) {
                    String name = event.getEventType().getName();
                    Duration d = event.getDuration();
                    if (d == null) {
                        continue;
                    }
                    double ms = d.toNanos() / NANOS_PER_MS;
                    if ("jdk.GCPhasePause".equals(name)) {
                        jfrPauses.add(ms);
                    } else if ("jdk.SafepointBegin".equals(name)) {
                        if (ms > maxSafepointMs) {
                            maxSafepointMs = ms;
                        }
                    }
                }
            } catch (IOException ex) {
                throw new IllegalStateException("JFR-Datei konnte nicht gelesen werden: " + ex.getMessage(), ex);
            } finally {
                try {
                    Files.deleteIfExists(jfrFile);
                } catch (IOException ignored) {
                    // Best-effort Cleanup.
                }
            }
        }

        List<Double> effectivePauses;
        int cycles;
        synchronized (jmxPauses) {
            cycles = concurrentCycles[0];
            effectivePauses = jfrPauses.isEmpty() ? new ArrayList<>(jmxPauses) : jfrPauses;
        }
        // Bei JMX-Events ohne feineres JFR-Gegenstück das Maximum beider Quellen konservativ prüfen.
        double maxJmx = 0.0;
        synchronized (jmxPauses) {
            for (double p : jmxPauses) {
                if (p > maxJmx) {
                    maxJmx = p;
                }
            }
        }
        double maxPause = maxJmx;
        double[] sorted = new double[effectivePauses.size()];
        for (int i = 0; i < effectivePauses.size(); i++) {
            double v = effectivePauses.get(i);
            sorted[i] = v;
            if (v > maxPause) {
                maxPause = v;
            }
        }
        Arrays.sort(sorted);
        double p99 = sorted.length == 0
                ? 0.0
                : sorted[Math.max(0, Math.min(sorted.length - 1, (int) Math.ceil(0.99 * sorted.length) - 1))];

        boolean passed = evaluateBudget(maxPause, config.maxPauseMs());
        return new Report(
                detectActiveCollector(),
                elapsedMs,
                iterations,
                effectivePauses.size(),
                cycles,
                maxPause,
                p99,
                maxSafepointMs,
                config.maxPauseMs(),
                passed,
                effectivePauses
        );
    }

    /**
     * Erzeugt die Standard-Last für Dialog- und Asset-Streaming-Phasen: formatiert fortlaufend Dialogzeilen
     * und rotiert kurzlebige Asset-Chunks in einem begrenzten Ringpuffer.
     *
     * @return wiederverwendbarer Lastschritt
     */
    public static Runnable defaultDialogAndAssetWorkload() {
        return new DialogAndAssetWorkload();
    }

    /**
     * Startet eine Kind-JVM mit dem gewünschten Garbage Collector und führt den Lasttest aus.
     *
     * @param collector  gewünschter Collector ({@link Collector#ZGC} oder {@link Collector#G1})
     * @param duration   Messdauer
     * @param maxPauseMs erlaubte maximale STW-Pause in ms
     * @return geparster {@link Report} aus dem Kindprozess
     * @throws IOException          wenn der Prozess nicht gestartet werden kann
     * @throws InterruptedException wenn das Warten unterbrochen wird
     */
    public static Report runInChildJvm(Collector collector, Duration duration, double maxPauseMs)
            throws IOException, InterruptedException {
        Objects.requireNonNull(collector, "collector must not be null");
        Objects.requireNonNull(duration, "duration must not be null");
        boolean isWin = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
        Path javaBin = Path.of(System.getProperty("java.home"), "bin", isWin ? "java.exe" : "java");
        String classpath = System.getProperty("java.class.path", "");

        List<String> cmd = new ArrayList<>();
        cmd.add(javaBin.toAbsolutePath().toString());
        if (collector == Collector.ZGC) {
            cmd.add("-XX:+UseZGC");
            if (Runtime.version().feature() < 23) {
                cmd.add("-XX:+ZGenerational");
            }
            cmd.add("-Xms256m");
            cmd.add("-Xmx256m");
        } else if (collector == Collector.G1) {
            cmd.add("-XX:+UseG1GC");
            cmd.add("-XX:MaxGCPauseMillis=10");
            cmd.add("-Xms256m");
            cmd.add("-Xmx256m");
        }
        cmd.add("-cp");
        cmd.add(classpath);
        cmd.add(GcPauseBudgetRunner.class.getName());
        cmd.add("--seconds");
        cmd.add(String.valueOf(Math.max(1L, duration.toSeconds())));
        cmd.add("--max-pause-ms");
        cmd.add(String.format(Locale.ROOT, "%.3f", maxPauseMs));

        Process process = new ProcessBuilder(cmd).redirectErrorStream(true).start();
        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append('\n');
            }
        }
        int exit = process.waitFor();
        return parseChildOutput(collector, maxPauseMs, output.toString(), exit);
    }

    static Report parseChildOutput(Collector fallbackCollector, double maxPauseMs, String text, int exitCode) {
        Collector collector = fallbackCollector;
        long elapsedMs = 0L;
        long iterations = 0L;
        int pauseCount = 0;
        int cycles = 0;
        double maxPause = 0.0;
        double p99Pause = 0.0;
        double maxSafepoint = 0.0;
        boolean parsedLine = false;
        for (String line : text.split("\\R")) {
            if (line.startsWith("GC_REPORT ")) {
                parsedLine = true;
                for (String token : line.substring("GC_REPORT ".length()).split("\\s+")) {
                    int eq = token.indexOf('=');
                    if (eq <= 0) {
                        continue;
                    }
                    String k = token.substring(0, eq);
                    String v = token.substring(eq + 1);
                    switch (k) {
                        case "collector" -> collector = Collector.valueOf(v);
                        case "elapsedMs" -> elapsedMs = Long.parseLong(v);
                        case "iterations" -> iterations = Long.parseLong(v);
                        case "pauseCount" -> pauseCount = Integer.parseInt(v);
                        case "cycles" -> cycles = Integer.parseInt(v);
                        case "maxPauseMs" -> maxPause = Double.parseDouble(v);
                        case "p99PauseMs" -> p99Pause = Double.parseDouble(v);
                        case "maxSafepointMs" -> maxSafepoint = Double.parseDouble(v);
                        default -> {
                            // Unbekanntes Feld ignorieren.
                        }
                    }
                }
            }
        }
        if (!parsedLine) {
            throw new IllegalStateException("Kind-JVM lieferte keinen GC_REPORT (exit=" + exitCode + "): " + text);
        }
        boolean passed = exitCode == 0 && evaluateBudget(maxPause, maxPauseMs);
        return new Report(collector, elapsedMs, iterations, pauseCount, cycles,
                maxPause, p99Pause, maxSafepoint, maxPauseMs, passed, List.of());
    }

    /**
     * CLI-Einstieg ohne {@link System#exit(int)}.
     *
     * @param args {@code [--seconds N] [--max-pause-ms X] [--no-jfr]}
     * @param out  Standardausgabe
     * @param err  Fehlerausgabe
     * @return {@code 0} bestanden, {@code 1} Budget überschritten, {@code 2} falscher Aufruf
     */
    public static int runCli(String[] args, PrintStream out, PrintStream err) {
        Objects.requireNonNull(out, "out must not be null");
        Objects.requireNonNull(err, "err must not be null");
        long seconds = DEFAULT_DURATION.toSeconds();
        double maxPauseMs = DEFAULT_ZGC_MAX_PAUSE_MS;
        boolean enableJfr = true;
        try {
            if (args != null) {
                for (int i = 0; i < args.length; i++) {
                    switch (args[i]) {
                        case "--seconds" -> seconds = Long.parseLong(args[++i]);
                        case "--max-pause-ms" -> maxPauseMs = Double.parseDouble(args[++i]);
                        case "--no-jfr" -> enableJfr = false;
                        default -> throw new IllegalArgumentException("Unbekanntes Argument: " + args[i]);
                    }
                }
            }
            Report report = run(new Config(Duration.ofSeconds(seconds), maxPauseMs, enableJfr),
                    defaultDialogAndAssetWorkload());
            out.println(report.formatSummary());
            out.printf(Locale.ROOT,
                    "GC_REPORT collector=%s elapsedMs=%d iterations=%d pauseCount=%d cycles=%d "
                            + "maxPauseMs=%.4f p99PauseMs=%.4f maxSafepointMs=%.4f passed=%s%n",
                    report.collector(), report.elapsedMs(), report.iterations(), report.pauseCount(),
                    report.concurrentCycleCount(), report.maxPauseMs(), report.p99PauseMs(),
                    report.maxSafepointMs(), report.passed());
            return report.passed() ? 0 : 1;
        } catch (ArrayIndexOutOfBoundsException | IllegalArgumentException ex) {
            err.println("Aufruf: GcPauseBudgetRunner [--seconds N] [--max-pause-ms X] [--no-jfr] ("
                    + ex.getMessage() + ")");
            return 2;
        }
    }

    /**
     * Startpunkt für den Gradle-Task {@code gcPauseBudgetTest} und Kind-JVMs.
     *
     * @param args CLI-Argumente
     */
    public static void main(String[] args) {
        int code = runCli(args, System.out, System.err);
        if (code != 0) {
            System.exit(code);
        }
    }

    private static final class DialogAndAssetWorkload implements Runnable {
        private static final int RESIDENT_CACHE_SLOTS = 64;
        private static final int CHUNK_SIZE_BYTES = 16 * 1024;
        private final byte[][] residentAssets = new byte[RESIDENT_CACHE_SLOTS][];
        private final String[] recentLines = new String[32];
        private long step;
        private int checksum;

        @Override
        public void run() {
            int slot = (int) (step % RESIDENT_CACHE_SLOTS);
            byte[] chunk = new byte[CHUNK_SIZE_BYTES];
            chunk[0] = (byte) step;
            chunk[chunk.length - 1] = (byte) (step >>> 8);
            residentAssets[slot] = chunk;

            String line = "Kapitel " + (step % 7 + 1) + " · Dialogzeile #" + step + ": Schneewittchen spricht.";
            recentLines[(int) (step % recentLines.length)] = line;
            checksum += line.length() + chunk[0];
            if (checksum == Integer.MIN_VALUE) {
                throw new IllegalStateException("unreachable");
            }
            step++;
        }
    }
}
