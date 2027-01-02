package de.swfdtf.tools;

import com.sun.management.ThreadMXBean;
import de.swfdtf.core.FrameProfiler;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.SpriteNode;
import jdk.jfr.Category;
import jdk.jfr.Event;
import jdk.jfr.FlightRecorder;
import jdk.jfr.Label;
import jdk.jfr.Name;
import jdk.jfr.Recording;
import jdk.jfr.StackTrace;
import jdk.jfr.consumer.RecordedEvent;
import jdk.jfr.consumer.RecordedFrame;
import jdk.jfr.consumer.RecordedMethod;
import jdk.jfr.consumer.RecordedStackTrace;
import jdk.jfr.consumer.RecordedThread;
import jdk.jfr.consumer.RecordingFile;

import java.io.IOException;
import java.io.PrintStream;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntConsumer;

/**
 * JFR-Allocation-Profiler-Gate für den Render-Loop ({@code #3252}).
 *
 * <p>Zeichnet während einer definierten Frame-Sequenz Objektallokationen via Java Flight Recorder
 * ({@code jdk.ObjectAllocationSample}, {@code jdk.ObjectAllocationInNewTLAB},
 * {@code jdk.ObjectAllocationOutsideTLAB}) sowie exakt pro Thread über
 * {@link com.sun.management.ThreadMXBean#getCurrentThreadAllocatedBytes()} auf und erzwingt
 * Zero-Allocation-Disziplin im Hot-Path (Standardgrenze: {@code < 1.024 Bytes/Frame} über {@code 1.000}
 * Frames).</p>
 */
public final class JfrAllocationProfilerGate {

    /** Standardanzahl gemessener Frames. */
    public static final int DEFAULT_FRAMES = 1_000;

    /** Standardanzahl Warmup-Frames vor Beginn der Aufzeichnung. */
    public static final int DEFAULT_WARMUP = 200;

    /** Strenge Standardgrenze in Bytes pro Frame ({@code < 1 KB/Frame}). */
    public static final long DEFAULT_MAX_BYTES_PER_FRAME = 1_024L;

    private static final int DEFAULT_SPRITES = 16;
    private static final int DEFAULT_BATCH_QUADS = 64;

    static {
        FlightRecorder.register(AllocGateBoundary.class);
    }

    /**
     * JFR-Grenzmarke zur exakten Begrenzung des gemessenen Frame-Fensters, damit Aufwärmphasen und
     * JFR-eigene Start-/Stop-Instrumentierung (z. B. ASM-{@code MethodNode}) nicht in den Messwert
     * einfließen.
     */
    @Name(AllocGateBoundary.EVENT_NAME)
    @Label("KAGAYAKI Allocation Gate Boundary")
    @Category({"KAGAYAKI", "Profiling"})
    @StackTrace(false)
    public static final class AllocGateBoundary extends Event {
        static final String EVENT_NAME = "de.swfdtf.AllocGateBoundary";

        /** {@code false} für den Beginn, {@code true} für das Ende des Messfensters. */
        @Label("End")
        public boolean end;

        /** Erzeugt eine neue Grenzmarke. */
        public AllocGateBoundary() {
        }
    }

    /**
     * Ergebnisbericht eines JFR-Allokations-Laufs.
     *
     * @param frames               gemessene Frame-Anzahl
     * @param maxBytesPerFrame     strenge Obergrenze in Bytes/Frame ({@code effective < maxBytesPerFrame})
     * @param jfrSampledBytes      Summe der {@code jdk.ObjectAllocationSample}-Gewichte auf dem Messthread
     * @param jfrTlabBytes         Summe der {@code jdk.ObjectAllocationInNewTLAB}-Größen auf dem Messthread
     * @param jfrOutsideTlabBytes  Summe der {@code jdk.ObjectAllocationOutsideTLAB}-Größen auf dem Messthread
     * @param threadAllocatedBytes exakter {@code ThreadMXBean}-Allokationszuwachs ({@code -1} falls nicht unterstützt)
     * @param jfrEventCount        Anzahl ausgewerteter JFR-Allokationsevents
     * @param profilerScopeEvents  Anzahl erfasster {@code de.swfdtf.ProfilerScope}-Events
     * @param topAllocationSites   häufigste Allokationsorte laut JFR-Stacktraces
     */
    public record Report(
            int frames,
            long maxBytesPerFrame,
            long jfrSampledBytes,
            long jfrTlabBytes,
            long jfrOutsideTlabBytes,
            long threadAllocatedBytes,
            int jfrEventCount,
            int profilerScopeEvents,
            List<String> topAllocationSites
    ) {
        /** Defensiv kopierter Listenkonstruktor. */
        public Report {
            topAllocationSites = topAllocationSites != null ? List.copyOf(topAllocationSites) : List.of();
        }

        /**
         * Durchschnittliche per JFR gemeldete Allokation pro Frame (Maximum aus Sample- und TLAB-Summe).
         *
         * @return Bytes pro Frame
         */
        public double jfrBytesPerFrame() {
            if (frames <= 0) {
                return 0.0;
            }
            long tlabTotal = jfrTlabBytes + jfrOutsideTlabBytes;
            return Math.max(jfrSampledBytes, tlabTotal) / (double) frames;
        }

        /**
         * Exakte durchschnittliche Thread-Allokation pro Frame ({@code 0.0}, falls nicht messbar).
         *
         * @return Bytes pro Frame
         */
        public double threadBytesPerFrame() {
            if (frames <= 0 || threadAllocatedBytes < 0L) {
                return 0.0;
            }
            return threadAllocatedBytes / (double) frames;
        }

        /**
         * Konservatives Maß: Maximum aus JFR-Schätzung und exakter Thread-Messung.
         *
         * @return maßgebliche Bytes pro Frame
         */
        public double effectiveBytesPerFrame() {
            return Math.max(jfrBytesPerFrame(), threadBytesPerFrame());
        }

        /**
         * Prüft, ob die Allokation strikt unterhalb {@link #maxBytesPerFrame()} bleibt.
         *
         * @return {@code true} bei bestandenem Gate
         */
        public boolean passed() {
            return frames > 0 && effectiveBytesPerFrame() < maxBytesPerFrame;
        }

        /**
         * Formatiert eine kompakte Zusammenfassung.
         *
         * @return formatierte Berichtzeile
         */
        public String formatSummary() {
            return String.format(
                    Locale.ROOT,
                    "frames=%d jfrBytes/frame=%.2f threadBytes/frame=%.2f effective=%.2f "
                            + "limit<%d jfrEvents=%d passed=%s",
                    frames, jfrBytesPerFrame(), threadBytesPerFrame(), effectiveBytesPerFrame(),
                    maxBytesPerFrame, jfrEventCount, passed());
        }
    }

    private JfrAllocationProfilerGate() {
    }

    /**
     * Profiliert die Standard-Render-Loop-Last über {@value #DEFAULT_FRAMES} Frames.
     *
     * @return {@link Report}
     * @throws IOException bei Fehlern beim Schreiben/Lesen der temporären JFR-Datei
     */
    public static Report profileStandardRenderLoop() throws IOException {
        return profileStandardRenderLoop(DEFAULT_FRAMES, DEFAULT_WARMUP, DEFAULT_MAX_BYTES_PER_FRAME);
    }

    /**
     * Profiliert die Standard-Render-Loop-Last ({@link SceneGraph#update(float)},
     * {@link RenderPipeline2D#prepareZeroAllocationBatch(int)}, {@link FrameProfiler}) via JFR.
     *
     * @param frames           Anzahl gemessener Frames ({@code > 0})
     * @param warmup           Anzahl Warmup-Frames ({@code >= 0})
     * @param maxBytesPerFrame strikte Obergrenze in Bytes/Frame ({@code > 0})
     * @return {@link Report}
     * @throws IOException bei JFR-E/A-Fehlern
     */
    public static Report profileStandardRenderLoop(int frames, int warmup, long maxBytesPerFrame)
            throws IOException {
        try (FrameProfiler profiler = new FrameProfiler(FrameProfiler.ClockMode.PRECISE, 1024)) {
            profiler.setAutoJfrExport(false);
            int updateMarker = profiler.registerMarker("scene_update");
            int batchMarker = profiler.registerMarker("batch_sort");
            SceneGraph graph = new SceneGraph();
            for (int i = 0; i < DEFAULT_SPRITES; i++) {
                SpriteNode node = new SpriteNode("sprite_" + i, "tag_" + i);
                node.setWidth(128.0f).setHeight(256.0f);
                node.getTransform().setXpos(i * 100.0f).setYpos(300.0f);
                graph.addNode(SceneGraph.LAYER_MASTER, node);
            }
            RenderPipeline2D pipeline = new RenderPipeline2D();
            return profile(frames, warmup, maxBytesPerFrame, frameIndex -> {
                profiler.beginFrame();
                profiler.begin(updateMarker);
                graph.update(1.0f / 60.0f);
                profiler.end(updateMarker);
                profiler.begin(batchMarker);
                pipeline.prepareZeroAllocationBatch(DEFAULT_BATCH_QUADS);
                profiler.end(batchMarker);
                profiler.endFrame();
            });
        }
    }

    /**
     * Profiliert eine beliebige Frame-Aktion per Java Flight Recorder und {@link ThreadMXBean}.
     *
     * @param frames           Anzahl gemessener Frames ({@code > 0})
     * @param warmup           Anzahl Warmup-Frames ({@code >= 0})
     * @param maxBytesPerFrame strikte Obergrenze in Bytes/Frame ({@code > 0})
     * @param frameAction      auszuführender Render-Loop-Schritt (erhält 0-basierten Frame-Index)
     * @return {@link Report}
     * @throws IOException bei JFR-E/A-Fehlern
     */
    public static Report profile(int frames, int warmup, long maxBytesPerFrame, IntConsumer frameAction)
            throws IOException {
        Objects.requireNonNull(frameAction, "frameAction must not be null");
        if (frames <= 0 || warmup < 0 || maxBytesPerFrame <= 0L) {
            throw new IllegalArgumentException(
                    "Ungültige Parameter: frames=" + frames + ", warmup=" + warmup + ", max=" + maxBytesPerFrame);
        }

        long threadId = Thread.currentThread().threadId();
        Path jfrFile = Files.createTempFile("kagayaki-alloc-gate-", ".jfr");
        long allocBefore;
        long allocAfter;

        try (Recording recording = new Recording()) {
            recording.setName("kagayaki-render-loop-alloc-gate");
            recording.enable("jdk.ObjectAllocationSample")
                    .with("throttle", "10000/s")
                    .with("stackTrace", "true");
            recording.enable("jdk.ObjectAllocationInNewTLAB")
                    .with("stackTrace", "true");
            recording.enable("jdk.ObjectAllocationOutsideTLAB")
                    .with("stackTrace", "true");
            recording.enable("de.swfdtf.ProfilerScope")
                    .with("stackTrace", "false");
            recording.enable(AllocGateBoundary.EVENT_NAME)
                    .with("stackTrace", "false");
            recording.start();
            // Aufwärmen nach recording.start(), damit JFR-Instrumentierung und initialer Sampler-Stand
            // vor dem markierten Messfenster [startMark, endMark] liegen.
            for (int i = 0; i < warmup; i++) {
                frameAction.accept(i);
            }
            AllocGateBoundary startMark = new AllocGateBoundary();
            startMark.end = false;
            startMark.commit();
            allocBefore = currentThreadAllocatedBytes();
            for (int i = 0; i < frames; i++) {
                frameAction.accept(warmup + i);
            }
            allocAfter = currentThreadAllocatedBytes();
            AllocGateBoundary endMark = new AllocGateBoundary();
            endMark.end = true;
            endMark.commit();
            recording.stop();
            recording.dump(jfrFile);
        }

        long threadDelta = (allocBefore >= 0L && allocAfter >= allocBefore) ? (allocAfter - allocBefore) : -1L;
        long sampledBytes = 0L;
        long tlabBytes = 0L;
        long outsideBytes = 0L;
        int jfrEvents = 0;
        int scopeEvents = 0;
        Map<String, Long> siteWeights = new LinkedHashMap<>();

        try {
            List<RecordedEvent> events = RecordingFile.readAllEvents(jfrFile);
            Instant windowStart = null;
            Instant windowEnd = null;
            for (RecordedEvent event : events) {
                if (!AllocGateBoundary.EVENT_NAME.equals(event.getEventType().getName())) {
                    continue;
                }
                RecordedThread eventThread = event.getThread();
                if (eventThread == null || eventThread.getJavaThreadId() != threadId) {
                    continue;
                }
                if (event.hasField("end") && event.getBoolean("end")) {
                    windowEnd = event.getStartTime();
                } else {
                    windowStart = event.getStartTime();
                }
            }

            for (RecordedEvent event : events) {
                String type = event.getEventType().getName();
                if (AllocGateBoundary.EVENT_NAME.equals(type)) {
                    continue;
                }
                if ("de.swfdtf.ProfilerScope".equals(type)) {
                    scopeEvents++;
                    continue;
                }
                RecordedThread eventThread = event.getThread();
                if (eventThread == null || eventThread.getJavaThreadId() != threadId) {
                    continue;
                }
                Instant eventTime = event.getStartTime();
                if (windowStart != null && eventTime.isBefore(windowStart)) {
                    continue;
                }
                if (windowEnd != null && eventTime.isAfter(windowEnd)) {
                    continue;
                }
                if ("jdk.ObjectAllocationSample".equals(type)) {
                    long weight = event.hasField("weight") ? Math.max(0L, event.getLong("weight")) : 0L;
                    sampledBytes += weight;
                    jfrEvents++;
                    recordTopSite(event, weight, siteWeights);
                } else if ("jdk.ObjectAllocationInNewTLAB".equals(type)) {
                    long size = event.hasField("allocationSize")
                            ? Math.max(0L, event.getLong("allocationSize")) : 0L;
                    tlabBytes += size;
                    jfrEvents++;
                    recordTopSite(event, size, siteWeights);
                } else if ("jdk.ObjectAllocationOutsideTLAB".equals(type)) {
                    long size = event.hasField("allocationSize")
                            ? Math.max(0L, event.getLong("allocationSize")) : 0L;
                    outsideBytes += size;
                    jfrEvents++;
                    recordTopSite(event, size, siteWeights);
                }
            }
        } finally {
            try {
                Files.deleteIfExists(jfrFile);
            } catch (IOException ignored) {
                // Best-effort Cleanup.
            }
        }

        List<String> topSites = siteWeights.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()))
                .limit(5)
                .map(e -> e.getKey() + " (" + e.getValue() + " B)")
                .toList();

        return new Report(
                frames,
                maxBytesPerFrame,
                sampledBytes,
                tlabBytes,
                outsideBytes,
                threadDelta,
                jfrEvents,
                scopeEvents,
                topSites
        );
    }

    /**
     * CLI-Einstieg ohne {@link System#exit(int)}.
     *
     * @param args {@code [--frames N] [--warmup N] [--max-bytes-per-frame B]}
     * @param out  Standardausgabe
     * @param err  Fehlerausgabe
     * @return {@code 0} bestanden, {@code 1} Budget verletzt, {@code 2} falscher Aufruf
     */
    public static int runCli(String[] args, PrintStream out, PrintStream err) {
        Objects.requireNonNull(out, "out must not be null");
        Objects.requireNonNull(err, "err must not be null");
        int frames = DEFAULT_FRAMES;
        int warmup = DEFAULT_WARMUP;
        long maxBytes = DEFAULT_MAX_BYTES_PER_FRAME;
        try {
            if (args != null) {
                for (int i = 0; i < args.length; i++) {
                    switch (args[i]) {
                        case "--frames" -> frames = Integer.parseInt(args[++i]);
                        case "--warmup" -> warmup = Integer.parseInt(args[++i]);
                        case "--max-bytes-per-frame" -> maxBytes = Long.parseLong(args[++i]);
                        default -> throw new IllegalArgumentException("Unbekanntes Argument: " + args[i]);
                    }
                }
            }
            Report report = profileStandardRenderLoop(frames, warmup, maxBytes);
            out.println("JfrAllocationProfilerGate: " + report.formatSummary());
            if (!report.topAllocationSites().isEmpty()) {
                out.println("Top-Allokationsorte: " + String.join(", ", report.topAllocationSites()));
            }
            return report.passed() ? 0 : 1;
        } catch (ArrayIndexOutOfBoundsException | IllegalArgumentException ex) {
            err.println("Aufruf: JfrAllocationProfilerGate [--frames N] [--warmup N] [--max-bytes-per-frame B] ("
                    + ex.getMessage() + ")");
            return 2;
        } catch (IOException ex) {
            err.println("JFR-Profiler fehlgeschlagen: " + ex.getMessage());
            return 2;
        }
    }

    /**
     * Startpunkt für den Gradle-Task {@code jfrAllocGate}.
     *
     * @param args CLI-Argumente
     */
    public static void main(String[] args) {
        int code = runCli(args, System.out, System.err);
        if (code != 0) {
            System.exit(code);
        }
    }

    private static void recordTopSite(RecordedEvent event, long bytes, Map<String, Long> siteWeights) {
        RecordedStackTrace trace = event.getStackTrace();
        if (trace == null || trace.getFrames().isEmpty()) {
            return;
        }
        RecordedFrame frame = trace.getFrames().get(0);
        RecordedMethod method = frame.getMethod();
        String key = method != null
                ? method.getType().getName() + "." + method.getName() + ":" + frame.getLineNumber()
                : "unknown";
        siteWeights.merge(key, bytes, Long::sum);
    }

    private static long currentThreadAllocatedBytes() {
        java.lang.management.ThreadMXBean bean = ManagementFactory.getThreadMXBean();
        if (bean instanceof ThreadMXBean ext && ext.isThreadAllocatedMemorySupported()) {
            if (!ext.isThreadAllocatedMemoryEnabled()) {
                ext.setThreadAllocatedMemoryEnabled(true);
            }
            return ext.getCurrentThreadAllocatedBytes();
        }
        return -1L;
    }
}
