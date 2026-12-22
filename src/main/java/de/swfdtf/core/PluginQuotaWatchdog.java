package de.swfdtf.core;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Ressourcen-Quota-Wächter für Sandbox-Plugins ({@code #2839}): führt jeden Plugin-Tick (bzw. Event-Handler) auf
 * einem eigenen Worker-Thread des Plugins aus, misst CPU-Zeit und Heap-Allokationen per {@link ThreadMXBean}
 * ({@code com.sun.management}-Erweiterung, falls vorhanden) und suspendiert Plugins, die ihr Budget überschreiten.
 *
 * <p>Der aufrufende Thread (Renderloop) wartet höchstens das CPU-Budget (Standard 16 ms) auf einen Tick. Läuft
 * der Tick länger, wird der Worker unterbrochen ({@link Thread#interrupt()}), das Plugin {@link Status#SUSPENDED}
 * und alle weiteren Ticks sofort übersprungen; der Renderloop blockiert also nie länger als ein Budget.
 * Allokationsbudget: Ein Tick, dessen Thread mehr als das Heap-Budget allokiert, suspendiert das Plugin nach
 * Tick-Ende.</p>
 *
 * <p>Einschränkung: Java 21 kann Threads nicht erzwungen beenden ({@code Thread.stop} wirft
 * {@link UnsupportedOperationException}). Eine Schleife, die das Unterbrechungsflag ignoriert, rechnet auf dem
 * verwaisten Daemon-Worker weiter (mit minimaler Priorität), blockiert aber weder den Renderloop noch andere
 * Plugins.</p>
 */
public final class PluginQuotaWatchdog implements AutoCloseable {

    /** Standard-CPU-Budget pro Tick: 16 ms (ein 60-Hz-Frame). */
    public static final long DEFAULT_CPU_BUDGET_NANOS = 16_000_000L;

    /** Standard-Allokationsbudget pro Tick: 8 MiB. */
    public static final long DEFAULT_HEAP_BUDGET_BYTES = 8L << 20;

    private static final String LOG_CATEGORY = "PluginQuota";

    /** Zustand eines überwachten Plugins. */
    public enum Status {
        /** Tickt normal. */
        ACTIVE,
        /** Wegen Budgetverletzung oder Fehler angehalten. */
        SUSPENDED
    }

    /** Ergebnis eines Ticks. */
    public enum Outcome {
        /** Innerhalb aller Budgets beendet. */
        COMPLETED,
        /** Zeitbudget überschritten; Worker unterbrochen, Plugin suspendiert. */
        CPU_BUDGET_EXCEEDED,
        /** Allokationsbudget überschritten; Plugin suspendiert. */
        HEAP_BUDGET_EXCEEDED,
        /** Handler warf eine Ausnahme; Plugin suspendiert. */
        FAILED,
        /** Plugin ist suspendiert; Tick wurde nicht ausgeführt. */
        SKIPPED_SUSPENDED
    }

    /**
     * Messwerte eines Ticks.
     *
     * @param pluginId       Plugin-Kennung
     * @param outcome        Ergebnis
     * @param wallNanos      Wartezeit des Aufrufers in ns
     * @param cpuNanos       CPU-Zeit des Workers in ns ({@code -1}, falls nicht messbar)
     * @param allocatedBytes allokierte Bytes des Workers ({@code -1}, falls nicht messbar oder abgebrochen)
     * @param error          Ausnahme des Handlers oder {@code null}
     */
    public record TickReport(String pluginId, Outcome outcome, long wallNanos, long cpuNanos, long allocatedBytes,
                             Throwable error) {
    }

    private record Measurement(long cpuNanos, long allocatedBytes) {
    }

    private record Task(Runnable handler, CompletableFuture<Measurement> result) {
    }

    private final EngineLogger logger;
    private final long cpuBudgetNanos;
    private final long heapBudgetBytes;
    private final ThreadMXBean threads = ManagementFactory.getThreadMXBean();
    private final Map<String, Worker> workers = new LinkedHashMap<>();

    /**
     * Erzeugt einen Wächter mit Standardbudgets (16 ms CPU, 8 MiB Allokation pro Tick).
     *
     * @param logger Log für Suspendierungen
     */
    public PluginQuotaWatchdog(EngineLogger logger) {
        this(logger, DEFAULT_CPU_BUDGET_NANOS, DEFAULT_HEAP_BUDGET_BYTES);
    }

    /**
     * Erzeugt einen Wächter.
     *
     * @param logger          Log für Suspendierungen
     * @param cpuBudgetNanos  Zeitbudget pro Tick in ns (&gt; 0)
     * @param heapBudgetBytes Allokationsbudget pro Tick in Bytes (&gt; 0)
     * @throws IllegalArgumentException bei nicht positiven Budgets
     */
    public PluginQuotaWatchdog(EngineLogger logger, long cpuBudgetNanos, long heapBudgetBytes) {
        if (cpuBudgetNanos <= 0 || heapBudgetBytes <= 0) {
            throw new IllegalArgumentException("Budgets müssen positiv sein");
        }
        this.logger = Objects.requireNonNull(logger, "logger");
        this.cpuBudgetNanos = cpuBudgetNanos;
        this.heapBudgetBytes = heapBudgetBytes;
        if (threads.isThreadCpuTimeSupported() && !threads.isThreadCpuTimeEnabled()) {
            threads.setThreadCpuTimeEnabled(true);
        }
    }

    /**
     * Führt einen Tick des Plugins unter Quota-Überwachung aus. Blockiert höchstens das CPU-Budget.
     *
     * @param pluginId Plugin-Kennung (Worker wird bei Bedarf angelegt)
     * @param handler  Tick- bzw. Event-Handler des Plugins
     * @return Messwerte und Ergebnis
     */
    public TickReport tick(String pluginId, Runnable handler) {
        Objects.requireNonNull(pluginId, "pluginId");
        Objects.requireNonNull(handler, "handler");
        Worker worker;
        synchronized (this) {
            worker = workers.computeIfAbsent(pluginId, Worker::new);
        }
        if (worker.status == Status.SUSPENDED) {
            return new TickReport(pluginId, Outcome.SKIPPED_SUSPENDED, 0, 0, 0, null);
        }
        long start = System.nanoTime();
        CompletableFuture<Measurement> result = new CompletableFuture<>();
        worker.queue.add(new Task(handler, result));
        try {
            Measurement m = result.get(cpuBudgetNanos, TimeUnit.NANOSECONDS);
            long wall = System.nanoTime() - start;
            if (m.allocatedBytes() > heapBudgetBytes) {
                suspend(worker, "Allokationsbudget überschritten: " + m.allocatedBytes() + " B > "
                        + heapBudgetBytes + " B");
                return new TickReport(pluginId, Outcome.HEAP_BUDGET_EXCEEDED, wall, m.cpuNanos(),
                        m.allocatedBytes(), null);
            }
            return new TickReport(pluginId, Outcome.COMPLETED, wall, m.cpuNanos(), m.allocatedBytes(), null);
        } catch (TimeoutException ex) {
            long cpu = worker.runningCpuNanos();
            worker.thread.interrupt();
            worker.thread.setPriority(Thread.MIN_PRIORITY);
            long wall = System.nanoTime() - start;
            suspend(worker, String.format(Locale.ROOT,
                    "Zeitbudget überschritten: %.2f ms Wartezeit, %.2f ms CPU (Budget %.2f ms)"
                    + " – Worker unterbrochen", wall / 1e6, cpu / 1e6, cpuBudgetNanos / 1e6));
            return new TickReport(pluginId, Outcome.CPU_BUDGET_EXCEEDED, wall, cpu, -1, null);
        } catch (ExecutionException ex) {
            suspend(worker, "Handler fehlgeschlagen: " + ex.getCause());
            return new TickReport(pluginId, Outcome.FAILED, System.nanoTime() - start, -1, -1, ex.getCause());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return new TickReport(pluginId, Outcome.SKIPPED_SUSPENDED, System.nanoTime() - start, -1, -1, ex);
        }
    }

    /**
     * Status eines Plugins ({@link Status#ACTIVE}, wenn es noch nie tickte).
     *
     * @param pluginId Plugin-Kennung
     * @return Status
     */
    public synchronized Status status(String pluginId) {
        Worker worker = workers.get(pluginId);
        return worker == null ? Status.ACTIVE : worker.status;
    }

    /**
     * Wartet, bis der Worker-Thread eines Plugins beendet ist (z. B. nach Unterbrechung).
     *
     * @param pluginId Plugin-Kennung
     * @param timeoutMillis maximale Wartezeit in ms
     * @return {@code true}, wenn kein Worker (mehr) läuft
     * @throws InterruptedException wenn der Aufrufer unterbrochen wird
     */
    public boolean awaitWorkerTermination(String pluginId, long timeoutMillis) throws InterruptedException {
        Worker worker;
        synchronized (this) {
            worker = workers.get(pluginId);
        }
        if (worker == null) {
            return true;
        }
        worker.thread.join(timeoutMillis);
        return !worker.thread.isAlive();
    }

    /** Unterbricht alle Worker. */
    @Override
    public synchronized void close() {
        for (Worker worker : workers.values()) {
            worker.status = Status.SUSPENDED;
            worker.thread.interrupt();
        }
        workers.clear();
    }

    private void suspend(Worker worker, String reason) {
        worker.status = Status.SUSPENDED;
        worker.thread.interrupt();
        logger.warn(LOG_CATEGORY, "Plugin '" + worker.pluginId + "' suspendiert: " + reason);
    }

    private long currentThreadAllocatedBytes() {
        if (threads instanceof com.sun.management.ThreadMXBean ext && ext.isThreadAllocatedMemorySupported()) {
            if (!ext.isThreadAllocatedMemoryEnabled()) {
                ext.setThreadAllocatedMemoryEnabled(true);
            }
            return ext.getCurrentThreadAllocatedBytes();
        }
        return -1;
    }

    /** Worker-Thread eines Plugins. */
    private final class Worker implements Runnable {

        private final String pluginId;
        private final LinkedBlockingQueue<Task> queue = new LinkedBlockingQueue<>();
        private final Thread thread;
        private volatile Status status = Status.ACTIVE;
        private volatile long taskCpuStart = -1;

        Worker(String pluginId) {
            this.pluginId = pluginId;
            this.thread = new Thread(this, "plugin-quota-" + pluginId);
            thread.setDaemon(true);
            thread.start();
        }

        long runningCpuNanos() {
            long start = taskCpuStart;
            long now = threads.isThreadCpuTimeSupported() ? threads.getThreadCpuTime(thread.threadId()) : -1;
            return start < 0 || now < 0 ? -1 : now - start;
        }

        @Override
        public void run() {
            while (status == Status.ACTIVE) {
                Task task;
                try {
                    task = queue.take();
                } catch (InterruptedException ex) {
                    return;
                }
                long cpu0 = threads.isThreadCpuTimeSupported() ? threads.getCurrentThreadCpuTime() : -1;
                long alloc0 = currentThreadAllocatedBytes();
                taskCpuStart = cpu0;
                try {
                    task.handler().run();
                    long cpu = cpu0 < 0 ? -1 : threads.getCurrentThreadCpuTime() - cpu0;
                    long alloc = alloc0 < 0 ? -1 : currentThreadAllocatedBytes() - alloc0;
                    task.result().complete(new Measurement(cpu, alloc));
                } catch (Throwable ex) {
                    task.result().completeExceptionally(ex);
                } finally {
                    taskCpuStart = -1;
                }
            }
        }
    }
}
