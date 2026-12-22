package de.swfdtf.core;

import java.io.IOException;
import java.lang.management.LockInfo;
import java.lang.management.ManagementFactory;
import java.lang.management.MonitorInfo;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * Laufzeit-Watchdog und Deadlock-Detektor für Engine-Threads ({@code #3249}).
 *
 * <p>Überwacht registrierte Threads (z. B. Main-, Render- und Audio-Thread) über
 * {@link ThreadMXBean} sowohl auf zyklische Monitor-/Synchronizer-Deadlocks als auch auf
 * ausgebliebene Heartbeats (Hänger über {@link #DEFAULT_HANG_THRESHOLD_NANOS}, Standard 5 s) und
 * schreibt bei Bedarf vollständige Thread-Dumps (ohne 8-Frame-Kürzung) als Diagnose-Bericht.</p>
 */
public final class RuntimeWatchdog implements AutoCloseable {

    /** Standard-Hänger-Schwelle: 5 Sekunden ohne Heartbeat. */
    public static final long DEFAULT_HANG_THRESHOLD_NANOS = 5_000_000_000L;

    /** Standard-Prüfintervall des Hintergrund-Threads in Millisekunden. */
    public static final long DEFAULT_POLL_INTERVAL_MILLIS = 250L;

    /** Standard-Sperrfrist zwischen gleichartigen Diagnose-Dumps: 5 Sekunden. */
    public static final long DEFAULT_DUMP_COOLDOWN_NANOS = 5_000_000_000L;

    private static final String LOG_CATEGORY = "RuntimeWatchdog";
    private static final DateTimeFormatter FILE_TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS").withZone(ZoneOffset.UTC);

    /**
     * Auslöser eines Diagnose-Dumps.
     */
    public enum TriggerKind {
        /** Zyklischer Monitor- oder Ownable-Synchronizer-Deadlock. */
        DEADLOCK,
        /** Überwachter Thread meldet länger als die Schwelle keinen Heartbeat. */
        HANG
    }

    /**
     * Erzeugter Diagnose-Dump mit Metadaten, betroffenem Thread-Kreis und vollständigem Thread-Dump.
     *
     * @param timestamp         Zeitpunkt der Erfassung
     * @param kind              Auslöseursache ({@link TriggerKind})
     * @param summary           Kurzzusammenfassung der Störung
     * @param affectedThreadIds IDs der direkt betroffenen Threads
     * @param fullThreadDump    vollständiger JVM-Thread-Dump inklusive Lock-Informationen
     * @param dumpFile          geschriebene Diagnose-Datei oder {@code null}, falls kein Verzeichnis konfiguriert ist
     */
    public record DiagnosticDump(
            Instant timestamp,
            TriggerKind kind,
            String summary,
            List<Long> affectedThreadIds,
            String fullThreadDump,
            Path dumpFile
    ) {

        /**
         * Validiert die Pflichtfelder und erstellt eine unveränderliche Kopie der Thread-ID-Liste.
         */
        public DiagnosticDump {
            Objects.requireNonNull(timestamp, "timestamp must not be null");
            Objects.requireNonNull(kind, "kind must not be null");
            Objects.requireNonNull(summary, "summary must not be null");
            affectedThreadIds = affectedThreadIds == null ? List.of() : List.copyOf(affectedThreadIds);
            Objects.requireNonNull(fullThreadDump, "fullThreadDump must not be null");
        }
    }

    private static final class MonitoredThread {

        private final String role;
        private final Thread thread;
        private volatile long lastHeartbeatNanos;
        private volatile long lastHangDumpNanos = Long.MIN_VALUE;

        private MonitoredThread(String role, Thread thread, long nowNanos) {
            this.role = role;
            this.thread = thread;
            this.lastHeartbeatNanos = nowNanos;
        }
    }

    private final EngineLogger logger;
    private final Path dumpDirectory;
    private final long hangThresholdNanos;
    private final long pollIntervalMillis;
    private final long dumpCooldownNanos;
    private final Consumer<DiagnosticDump> listener;
    private final ThreadMXBean threadMxBean = ManagementFactory.getThreadMXBean();
    private final ConcurrentHashMap<String, MonitoredThread> monitored = new ConcurrentHashMap<>();
    private final CopyOnWriteArrayList<DiagnosticDump> dumps = new CopyOnWriteArrayList<>();
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicLong dumpSequence = new AtomicLong(0);
    private final Object pollMonitor = new Object();

    private volatile long lastDeadlockDumpNanos = Long.MIN_VALUE;
    private Thread watchdogThread;

    /**
     * Erzeugt einen Watchdog mit Standardwerten (5 s Hänger-Schwelle, 250 ms Prüfintervall, 5 s Cooldown).
     *
     * @param logger        Engine-Logger für Diagnose-Meldungen
     * @param dumpDirectory Zielverzeichnis für geschriebene Dump-Dateien (oder {@code null} für nur In-Memory)
     */
    public RuntimeWatchdog(EngineLogger logger, Path dumpDirectory) {
        this(logger, dumpDirectory, DEFAULT_HANG_THRESHOLD_NANOS, DEFAULT_POLL_INTERVAL_MILLIS,
                DEFAULT_DUMP_COOLDOWN_NANOS, null);
    }

    /**
     * Erzeugt einen vollständig konfigurierbaren Watchdog.
     *
     * @param logger             Engine-Logger für Diagnose-Meldungen
     * @param dumpDirectory      Zielverzeichnis für geschriebene Dump-Dateien (oder {@code null})
     * @param hangThresholdNanos erlaubte Zeit ohne Heartbeat in Nanosekunden (&gt; 0)
     * @param pollIntervalMillis Prüfintervall des Hintergrund-Threads in Millisekunden (&gt; 0)
     * @param dumpCooldownNanos  Mindestabstand zwischen gleichartigen Dumps in Nanosekunden (&gt;= 0)
     * @param listener           optionaler Listener für neu erzeugte Dumps (kann {@code null} sein)
     * @throws IllegalArgumentException bei ungültigen Zeitparametern
     */
    public RuntimeWatchdog(
            EngineLogger logger,
            Path dumpDirectory,
            long hangThresholdNanos,
            long pollIntervalMillis,
            long dumpCooldownNanos,
            Consumer<DiagnosticDump> listener
    ) {
        this.logger = Objects.requireNonNull(logger, "logger must not be null");
        this.dumpDirectory = dumpDirectory;
        if (hangThresholdNanos <= 0L) {
            throw new IllegalArgumentException("hangThresholdNanos must be > 0");
        }
        if (pollIntervalMillis <= 0L) {
            throw new IllegalArgumentException("pollIntervalMillis must be > 0");
        }
        if (dumpCooldownNanos < 0L) {
            throw new IllegalArgumentException("dumpCooldownNanos must be >= 0");
        }
        this.hangThresholdNanos = hangThresholdNanos;
        this.pollIntervalMillis = pollIntervalMillis;
        this.dumpCooldownNanos = dumpCooldownNanos;
        this.listener = listener;
    }

    /**
     * Registriert einen Thread unter einer logischen Rolle (z. B. {@code "Main"}, {@code "Render"},
     * {@code "Audio"}) für die Hänger-Überwachung und setzt den initialen Heartbeat.
     *
     * @param role   eindeutiger Rollenname
     * @param thread zu überwachender Thread
     */
    public void registerThread(String role, Thread thread) {
        Objects.requireNonNull(role, "role must not be null");
        Objects.requireNonNull(thread, "thread must not be null");
        if (role.isBlank()) {
            throw new IllegalArgumentException("role must not be blank");
        }
        monitored.put(role, new MonitoredThread(role, thread, System.nanoTime()));
    }

    /**
     * Entfernt eine Thread-Rolle aus der Hänger-Überwachung.
     *
     * @param role Rollenname
     */
    public void unregisterThread(String role) {
        if (role != null) {
            monitored.remove(role);
        }
    }

    /**
     * Meldet einen Lebenszeichen-Heartbeat für die angegebene Rolle.
     *
     * @param role Rollenname
     */
    public void heartbeat(String role) {
        if (role == null) {
            return;
        }
        MonitoredThread entry = monitored.get(role);
        if (entry != null) {
            entry.lastHeartbeatNanos = System.nanoTime();
        }
    }

    /**
     * Meldet einen Lebenszeichen-Heartbeat für alle Rollen, die an den aktuellen Thread gebunden sind.
     */
    public void heartbeatCurrentThread() {
        Thread current = Thread.currentThread();
        long now = System.nanoTime();
        for (MonitoredThread entry : monitored.values()) {
            if (entry.thread == current) {
                entry.lastHeartbeatNanos = now;
            }
        }
    }

    /**
     * Startet den Daemon-Watchdog-Thread (idempotent).
     */
    public synchronized void start() {
        if (running.get()) {
            return;
        }
        running.set(true);
        watchdogThread = new Thread(this::watchLoop, "kagayaki-runtime-watchdog");
        watchdogThread.setDaemon(true);
        watchdogThread.start();
    }

    /**
     * Prüft, ob der Watchdog-Thread aktiv läuft.
     *
     * @return {@code true}, wenn gestartet und noch nicht geschlossen
     */
    public boolean isRunning() {
        return running.get();
    }

    /**
     * Führt eine einzelne Deadlock- und Hänger-Prüfung synchron aus.
     *
     * @return in diesem Prüfzyklus neu erzeugte Dumps (leer, wenn alles gesund oder im Cooldown)
     */
    public List<DiagnosticDump> pollOnce() {
        synchronized (pollMonitor) {
            long nowNanos = System.nanoTime();
            List<DiagnosticDump> created = new ArrayList<>();

            long[] deadlockedIds = findDeadlockedThreadIds();
            if (deadlockedIds != null && deadlockedIds.length > 0
                    && isCooldownElapsed(lastDeadlockDumpNanos, nowNanos)) {
                lastDeadlockDumpNanos = nowNanos;
                List<Long> ids = new ArrayList<>(deadlockedIds.length);
                for (long id : deadlockedIds) {
                    ids.add(id);
                }
                String summary = "Deadlock zwischen " + deadlockedIds.length + " Threads erkannt: "
                        + Arrays.toString(deadlockedIds);
                created.add(emitDump(TriggerKind.DEADLOCK, summary, ids));
            }

            for (MonitoredThread entry : monitored.values()) {
                if (!entry.thread.isAlive()) {
                    continue;
                }
                long silentNanos = nowNanos - entry.lastHeartbeatNanos;
                if (silentNanos >= hangThresholdNanos && isCooldownElapsed(entry.lastHangDumpNanos, nowNanos)) {
                    entry.lastHangDumpNanos = nowNanos;
                    String summary = String.format(
                            Locale.ROOT,
                            "Thread '%s' (%s, id=%d) hängt seit %.2f s ohne Heartbeat",
                            entry.role,
                            entry.thread.getName(),
                            entry.thread.threadId(),
                            silentNanos / 1_000_000_000.0
                    );
                    created.add(emitDump(TriggerKind.HANG, summary, List.of(entry.thread.threadId())));
                }
            }
            return List.copyOf(created);
        }
    }

    /**
     * Liefert alle bisher aufgezeichneten Diagnose-Dumps.
     *
     * @return unveränderlicher Schnappschuss der Dumps
     */
    public List<DiagnosticDump> recordedDumps() {
        return List.copyOf(dumps);
    }

    /**
     * Liefert die konfigurierte Hänger-Schwelle in Nanosekunden.
     *
     * @return Schwelle in ns
     */
    public long hangThresholdNanos() {
        return hangThresholdNanos;
    }

    /**
     * Beendet den Watchdog-Thread sauber und wartet auf dessen Abschluss.
     */
    @Override
    public void close() {
        Thread threadToJoin;
        synchronized (this) {
            if (!running.getAndSet(false) && watchdogThread == null) {
                return;
            }
            threadToJoin = watchdogThread;
            watchdogThread = null;
        }
        if (threadToJoin != null) {
            threadToJoin.interrupt();
            try {
                threadToJoin.join(2_000L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void watchLoop() {
        while (running.get()) {
            try {
                pollOnce();
                Thread.sleep(pollIntervalMillis);
            } catch (InterruptedException e) {
                if (!running.get()) {
                    return;
                }
                Thread.currentThread().interrupt();
                return;
            } catch (Throwable t) {
                logger.error(LOG_CATEGORY, "Unerwarteter Fehler im Watchdog-Zyklus", t);
            }
        }
    }

    private long[] findDeadlockedThreadIds() {
        if (threadMxBean.isSynchronizerUsageSupported()) {
            return threadMxBean.findDeadlockedThreads();
        }
        return threadMxBean.findMonitorDeadlockedThreads();
    }

    private boolean isCooldownElapsed(long lastDumpNanos, long nowNanos) {
        return lastDumpNanos == Long.MIN_VALUE || (nowNanos - lastDumpNanos) >= dumpCooldownNanos;
    }

    private DiagnosticDump emitDump(TriggerKind kind, String summary, List<Long> affectedIds) {
        Instant now = Instant.now();
        String dumpText = buildFullThreadDump(now, kind, summary, affectedIds);
        Path dumpFile = writeDumpFile(now, kind, dumpText);
        DiagnosticDump dump = new DiagnosticDump(now, kind, summary, affectedIds, dumpText, dumpFile);
        dumps.add(dump);
        logger.error(LOG_CATEGORY, summary + (dumpFile != null ? " -> " + dumpFile : ""));
        if (listener != null) {
            try {
                listener.accept(dump);
            } catch (Throwable t) {
                logger.warn(LOG_CATEGORY, "Watchdog-Listener warf Ausnahme: " + t.getMessage());
            }
        }
        return dump;
    }

    private Path writeDumpFile(Instant timestamp, TriggerKind kind, String dumpText) {
        if (dumpDirectory == null) {
            return null;
        }
        try {
            Files.createDirectories(dumpDirectory);
            long seq = dumpSequence.incrementAndGet();
            String fileName = "watchdog-" + kind.name().toLowerCase(Locale.ROOT)
                    + "-" + FILE_TIMESTAMP.format(timestamp) + "-" + seq + ".txt";
            Path target = dumpDirectory.resolve(fileName);
            Files.writeString(target, dumpText, StandardCharsets.UTF_8);
            return target;
        } catch (IOException e) {
            logger.warn(LOG_CATEGORY, "Diagnose-Dump konnte nicht geschrieben werden: " + e.getMessage());
            return null;
        }
    }

    private String buildFullThreadDump(
            Instant timestamp,
            TriggerKind kind,
            String summary,
            List<Long> affectedIds
    ) {
        StringBuilder sb = new StringBuilder(4096);
        sb.append("=== KAGAYAKI RuntimeWatchdog Diagnostic Dump ===\n");
        sb.append("Timestamp: ").append(timestamp).append('\n');
        sb.append("Trigger: ").append(kind).append('\n');
        sb.append("Summary: ").append(summary).append('\n');
        sb.append("AffectedThreadIds: ").append(affectedIds).append('\n');
        sb.append("MonitoredRoles:\n");
        long nowNanos = System.nanoTime();
        for (MonitoredThread entry : monitored.values()) {
            double silentSec = (nowNanos - entry.lastHeartbeatNanos) / 1_000_000_000.0;
            sb.append("  - ").append(entry.role)
                    .append(" -> ").append(entry.thread.getName())
                    .append(" (id=").append(entry.thread.threadId())
                    .append(", alive=").append(entry.thread.isAlive())
                    .append(", silent=").append(String.format(Locale.ROOT, "%.3f s", silentSec))
                    .append(")\n");
        }
        sb.append('\n');

        boolean monitors = threadMxBean.isObjectMonitorUsageSupported();
        boolean synchronizers = threadMxBean.isSynchronizerUsageSupported();
        ThreadInfo[] allThreads = threadMxBean.dumpAllThreads(monitors, synchronizers);
        for (ThreadInfo info : allThreads) {
            appendThreadInfo(sb, info);
        }
        return sb.toString();
    }

    private static void appendThreadInfo(StringBuilder sb, ThreadInfo info) {
        sb.append('"').append(info.getThreadName()).append('"')
                .append(" #").append(info.getThreadId())
                .append(" daemon=").append(info.isDaemon())
                .append(" prio=").append(info.getPriority())
                .append(" state=").append(info.getThreadState());
        if (info.isSuspended()) {
            sb.append(" (suspended)");
        }
        if (info.isInNative()) {
            sb.append(" (in native)");
        }
        if (info.getLockName() != null) {
            sb.append(" on ").append(info.getLockName());
        }
        if (info.getLockOwnerName() != null) {
            sb.append(" owned by \"").append(info.getLockOwnerName())
                    .append("\" #").append(info.getLockOwnerId());
        }
        sb.append('\n');

        StackTraceElement[] stack = info.getStackTrace();
        MonitorInfo[] lockedMonitors = info.getLockedMonitors();
        for (int i = 0; i < stack.length; i++) {
            sb.append("    at ").append(stack[i]).append('\n');
            if (i == 0 && info.getLockInfo() != null) {
                Thread.State state = info.getThreadState();
                String verb = switch (state) {
                    case BLOCKED -> "waiting to lock";
                    case WAITING, TIMED_WAITING -> "waiting on";
                    default -> "locked";
                };
                sb.append("    - ").append(verb).append(" <").append(info.getLockInfo()).append(">\n");
            }
            for (MonitorInfo monitor : lockedMonitors) {
                if (monitor.getLockedStackDepth() == i) {
                    sb.append("    - locked <").append(monitor).append(">\n");
                }
            }
        }
        LockInfo[] lockedSynchronizers = info.getLockedSynchronizers();
        if (lockedSynchronizers.length > 0) {
            sb.append("    Locked ownable synchronizers:\n");
            for (LockInfo sync : lockedSynchronizers) {
                sb.append("    - <").append(sync).append(">\n");
            }
        }
        sb.append('\n');
    }
}
