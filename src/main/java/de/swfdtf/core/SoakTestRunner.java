package de.swfdtf.core;

import de.swfdtf.graphics.ParticleSystem;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.SceneNode;
import de.swfdtf.math.ScreenShake;
import de.swfdtf.math.Transform2D;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Deterministischer Soak- und Langzeit-Stress-Test-Runner ({@code #3233}).
 *
 * <p>Führt eine feste Anzahl virtueller Game-Ticks (Standard: {@code 100.000}) mit periodischen Szenenwechseln
 * und Auto-Saves aus, überwacht Tick-Latenzen sowie Live-Heap nach GC-Stabilisierung und bestimmt per
 * linearer Regression (OLS) die Heap-Steigung in {@code MB/h}.</p>
 */
public final class SoakTestRunner {

    private static final double BYTES_PER_MIB = 1_048_576.0;
    private static final double SECONDS_PER_HOUR = 3_600.0;

    /**
     * Vom {@link SoakTestRunner} getriebene deterministische Last.
     */
    public interface SoakWorkload {

        /**
         * Führt einen einzelnen Simulations-Tick aus.
         *
         * @param tick 0-basierter Tick-Index
         * @param dt   feste Schrittweite in Sekunden
         */
        void onTick(long tick, double dt);

        /**
         * Führt einen Szenenwechsel aus.
         *
         * @param tick       aktueller Tick
         * @param sceneIndex 1-basierter Zähler des Szenenwechsels
         */
        default void onSceneSwitch(long tick, int sceneIndex) {
        }

        /**
         * Führt einen Auto-Save aus.
         *
         * @param tick      aktueller Tick
         * @param saveIndex 1-basierter Zähler des Auto-Saves
         */
        default void onAutoSave(long tick, int saveIndex) {
        }

        /**
         * Liefert einen deterministischen Zustandshash für Reproduzierbarkeitsprüfungen.
         *
         * @return 64-Bit-Zustandshash
         */
        default long stateHash() {
            return 0L;
        }
    }

    /**
     * Konfiguration für einen Soak-Lauf.
     *
     * @param totalTicks               Gesamtanzahl virtueller Ticks ({@code > 0})
     * @param fixedDeltaSeconds        virtuelle Tick-Dauer in Sekunden ({@code > 0})
     * @param warmupTicks              Aufwärm-Ticks vor Beginn der Heap-Proben ({@code >= 0})
     * @param sampleIntervalTicks      Abstand zwischen Heap-Proben in Ticks ({@code > 0})
     * @param sceneSwitchIntervalTicks Abstand zwischen Szenenwechseln ({@code <= 0} deaktiviert)
     * @param autoSaveIntervalTicks    Abstand zwischen Auto-Saves ({@code <= 0} deaktiviert)
     * @param triggerGcBeforeSample    ob vor jeder Heap-Probe ein GC zur Live-Set-Bereinigung ausgelöst wird
     */
    public record Config(
            long totalTicks,
            double fixedDeltaSeconds,
            long warmupTicks,
            long sampleIntervalTicks,
            long sceneSwitchIntervalTicks,
            long autoSaveIntervalTicks,
            boolean triggerGcBeforeSample
    ) {

        /**
         * Validiert alle Konfigurationsparameter.
         *
         * @param totalTicks               Gesamtanzahl Ticks
         * @param fixedDeltaSeconds        Tick-Dauer
         * @param warmupTicks              Aufwärm-Ticks
         * @param sampleIntervalTicks      Proben-Intervall
         * @param sceneSwitchIntervalTicks Szenenwechsel-Intervall
         * @param autoSaveIntervalTicks    Auto-Save-Intervall
         * @param triggerGcBeforeSample    GC vor Heap-Probe
         */
        public Config {
            if (totalTicks <= 0) {
                throw new IllegalArgumentException("totalTicks muss > 0 sein");
            }
            if (!Double.isFinite(fixedDeltaSeconds) || fixedDeltaSeconds <= 0.0) {
                throw new IllegalArgumentException("fixedDeltaSeconds muss > 0 sein");
            }
            if (warmupTicks < 0 || warmupTicks >= totalTicks) {
                throw new IllegalArgumentException("warmupTicks muss in [0, totalTicks) liegen");
            }
            if (sampleIntervalTicks <= 0) {
                throw new IllegalArgumentException("sampleIntervalTicks muss > 0 sein");
            }
        }

        /**
         * Standardkonfiguration für den 100.000-Tick-Soak-Test (60 Hz, 100 Szenenwechsel, 40 Auto-Saves).
         *
         * @return Standardkonfiguration
         */
        public static Config defaultHundredThousand() {
            return new Config(100_000L, 1.0 / 60.0, 10_000L, 10_000L, 1_000L, 2_500L, true);
        }
    }

    /**
     * Einzelne Live-Heap-Stichprobe.
     *
     * @param tick          Tick-Index der Messung
     * @param virtualHours  verstrichene virtuelle Spielzeit in Stunden
     * @param liveHeapBytes gemessener genutzter Java-Heap in Bytes
     */
    public record HeapSample(long tick, double virtualHours, long liveHeapBytes) {

        /**
         * Genutzter Heap in MiB ({@code 1 MiB = 1.048.576 Byte}).
         *
         * @return Heap in MiB
         */
        public double liveHeapMiB() {
            return liveHeapBytes / BYTES_PER_MIB;
        }
    }

    /**
     * Zusammenfassung eines abgeschlossenen Soak-Laufs.
     *
     * @param totalTicks        ausgeführte Ticks
     * @param virtualHours      simulierte Spielzeit in Stunden
     * @param sceneSwitches     Anzahl durchgeführter Szenenwechsel
     * @param autoSaves         Anzahl durchgeführter Auto-Saves
     * @param samples           aufgezeichnete Heap-Stichproben nach dem Warmup
     * @param heapSlopeMbPerHour Steigung des linearen Fits in MiB/h
     * @param heapInterceptMb   Achsenabschnitt des linearen Fits in MiB
     * @param meanTickMs        mittlere Tick-Ausführungszeit in Millisekunden
     * @param p95TickMs         95.-Perzentil der Tick-Zeit in Millisekunden
     * @param p99TickMs         99.-Perzentil der Tick-Zeit in Millisekunden
     * @param maxTickMs         maximale Tick-Zeit in Millisekunden
     * @param finalStateHash    abschließender Zustandshash der Workload
     */
    public record SoakReport(
            long totalTicks,
            double virtualHours,
            int sceneSwitches,
            int autoSaves,
            List<HeapSample> samples,
            double heapSlopeMbPerHour,
            double heapInterceptMb,
            double meanTickMs,
            double p95TickMs,
            double p99TickMs,
            double maxTickMs,
            long finalStateHash
    ) {
    }

    private SoakTestRunner() {
    }

    /**
     * Führt einen deterministischen Soak-Lauf aus und liefert Heap-Regression sowie Frame-Zeit-Kennzahlen.
     *
     * @param config   Laufkonfiguration
     * @param workload deterministische Simulationslast
     * @return vollständiger Soak-Bericht
     */
    public static SoakReport run(Config config, SoakWorkload workload) {
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(workload, "workload");

        MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
        int sampleCountInt = (int) Math.min(config.totalTicks(), 2_000_000L);
        long[] tickNanos = new long[sampleCountInt];
        int recordedNanos = 0;

        List<HeapSample> samples = new ArrayList<>();
        int sceneSwitches = 0;
        int autoSaves = 0;
        double dt = config.fixedDeltaSeconds();

        if (config.warmupTicks() == 0) {
            samples.add(measureHeap(memoryBean, 0L, 0.0, config.triggerGcBeforeSample()));
        }

        for (long tick = 0; tick < config.totalTicks(); tick++) {
            long start = System.nanoTime();

            if (config.sceneSwitchIntervalTicks() > 0 && tick > 0 && tick % config.sceneSwitchIntervalTicks() == 0) {
                sceneSwitches++;
                workload.onSceneSwitch(tick, sceneSwitches);
            }
            if (config.autoSaveIntervalTicks() > 0 && tick > 0 && tick % config.autoSaveIntervalTicks() == 0) {
                autoSaves++;
                workload.onAutoSave(tick, autoSaves);
            }
            workload.onTick(tick, dt);

            long elapsed = System.nanoTime() - start;
            if (recordedNanos < tickNanos.length) {
                tickNanos[recordedNanos++] = elapsed;
            }

            long completed = tick + 1;
            if (completed >= config.warmupTicks()
                    && (completed - config.warmupTicks()) % config.sampleIntervalTicks() == 0) {
                double hours = completed * dt / SECONDS_PER_HOUR;
                samples.add(measureHeap(memoryBean, completed, hours, config.triggerGcBeforeSample()));
            }
        }

        if (samples.size() < 2) {
            double hours = config.totalTicks() * dt / SECONDS_PER_HOUR;
            samples.add(measureHeap(memoryBean, config.totalTicks(), hours, config.triggerGcBeforeSample()));
        }

        double[] xs = new double[samples.size()];
        double[] ys = new double[samples.size()];
        for (int i = 0; i < samples.size(); i++) {
            xs[i] = samples.get(i).virtualHours();
            ys[i] = samples.get(i).liveHeapMiB();
        }
        double[] fit = linearRegression(xs, ys);

        double sumNanos = 0.0;
        long maxNanos = 0L;
        for (int i = 0; i < recordedNanos; i++) {
            long v = tickNanos[i];
            sumNanos += v;
            if (v > maxNanos) {
                maxNanos = v;
            }
        }
        Arrays.sort(tickNanos, 0, recordedNanos);
        double meanMs = recordedNanos == 0 ? 0.0 : (sumNanos / recordedNanos) / 1_000_000.0;
        double p95Ms = percentileMs(tickNanos, recordedNanos, 0.95);
        double p99Ms = percentileMs(tickNanos, recordedNanos, 0.99);
        double maxMs = maxNanos / 1_000_000.0;

        return new SoakReport(
                config.totalTicks(),
                config.totalTicks() * dt / SECONDS_PER_HOUR,
                sceneSwitches,
                autoSaves,
                List.copyOf(samples),
                fit[0],
                fit[1],
                meanMs,
                p95Ms,
                p99Ms,
                maxMs,
                workload.stateHash()
        );
    }

    /**
     * Berechnet eine gewöhnliche lineare Regression {@code y = slope * x + intercept}.
     *
     * @param xs X-Werte (mindestens 2 Punkte)
     * @param ys Y-Werte (gleiche Länge wie {@code xs})
     * @return zweielementiges Array {@code [slope, intercept]}
     */
    public static double[] linearRegression(double[] xs, double[] ys) {
        Objects.requireNonNull(xs, "xs");
        Objects.requireNonNull(ys, "ys");
        if (xs.length != ys.length || xs.length < 2) {
            throw new IllegalArgumentException("Mindestens zwei x/y-Paare gleicher Länge erforderlich");
        }
        int n = xs.length;
        double meanX = 0.0;
        double meanY = 0.0;
        for (int i = 0; i < n; i++) {
            meanX += xs[i];
            meanY += ys[i];
        }
        meanX /= n;
        meanY /= n;

        double num = 0.0;
        double den = 0.0;
        for (int i = 0; i < n; i++) {
            double dx = xs[i] - meanX;
            num += dx * (ys[i] - meanY);
            den += dx * dx;
        }
        double slope = den == 0.0 ? 0.0 : num / den;
        double intercept = meanY - slope * meanX;
        return new double[]{slope, intercept};
    }

    /**
     * Erstellt eine deterministische Standard-Workload mit {@link SceneGraph} und {@link ParticleSystem}.
     *
     * @param seed Start-Seed für Partikel- und Szenenwechsel
     * @return betriebsbereite {@link SoakWorkload}
     */
    public static SoakWorkload createDefaultSceneParticleWorkload(long seed) {
        return new SceneParticleWorkload(seed);
    }

    private static HeapSample measureHeap(MemoryMXBean bean, long tick, double hours, boolean triggerGc) {
        long best = Long.MAX_VALUE;
        int rounds = triggerGc ? 2 : 1;
        for (int i = 0; i < rounds; i++) {
            if (triggerGc) {
                System.gc();
            }
            long used = bean.getHeapMemoryUsage().getUsed();
            if (used < best) {
                best = used;
            }
        }
        return new HeapSample(tick, hours, best);
    }

    private static double percentileMs(long[] sortedNanos, int length, double quantile) {
        if (length == 0) {
            return 0.0;
        }
        int idx = Math.min(length - 1, Math.max(0, (int) Math.ceil(quantile * length) - 1));
        return sortedNanos[idx] / 1_000_000.0;
    }

    private static final class SceneParticleWorkload implements SoakWorkload {

        private final SceneGraph sceneGraph = new SceneGraph();
        private final ParticleSystem particles = new ParticleSystem();
        private final long seed;
        private int activeNodes = 8;

        SceneParticleWorkload(long seed) {
            this.seed = seed;
            setupScene(0);
        }

        private void setupScene(int sceneIndex) {
            sceneGraph.clearAll();
            particles.clearEmitters();
            Random rng = new Random(seed ^ ((long) sceneIndex * 0x9E3779B97F4A7C15L));
            switch (sceneIndex % 4) {
                case 0 -> particles.addEmitter(ParticleSystem.snowBlossom(64, 90.0f, 15.0f, rng));
                case 1 -> particles.addEmitter(ParticleSystem.cherryBlossoms(48, rng));
                case 2 -> particles.addEmitter(ParticleSystem.sparks(48, rng));
                default -> particles.addEmitter(ParticleSystem.dust(48, rng));
            }
            particles.attachToForeground(sceneGraph);
            for (int i = 0; i < activeNodes; i++) {
                SceneNode sprite = new SceneNode("actor_" + sceneIndex + "_" + i);
                sprite.setTransform(new Transform2D().setXpos(120.0f * i).setYpos(300.0f));
                sprite.setSize(128.0f, 256.0f);
                sceneGraph.addNode(SceneGraph.LAYER_MASTER, sprite);
            }
            sceneGraph.setScreenShake(ScreenShake.custom(4.0f, 4.0f, 6.0f, 30.0f, 0.25f));
        }

        @Override
        public void onTick(long tick, double dt) {
            sceneGraph.update((float) dt);
            particles.update(dt);
        }

        @Override
        public void onSceneSwitch(long tick, int sceneIndex) {
            setupScene(sceneIndex);
        }

        @Override
        public long stateHash() {
            long h = particles.getTotalParticleCount();
            for (var emitter : particles.getEmitters()) {
                for (var p : emitter.getParticles()) {
                    h = h * 31L + Float.floatToRawIntBits(p.x);
                    h = h * 31L + Float.floatToRawIntBits(p.y);
                }
            }
            return Xxh3.hash64(new byte[]{
                (byte) (h >>> 56), (byte) (h >>> 48), (byte) (h >>> 40), (byte) (h >>> 32),
                (byte) (h >>> 24), (byte) (h >>> 16), (byte) (h >>> 8), (byte) h
            });
        }
    }
}
