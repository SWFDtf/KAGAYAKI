package de.swfdtf.audio;

import de.swfdtf.core.ThreadAffinity;

import java.lang.management.ManagementFactory;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;

/**
 * Dedizierter High-Priority-Audio-Render-Thread für einen {@link CompiledAudioGraph} ({@code #2022}).
 *
 * <p>Pro Block werden zuerst alle Parameter-Updates aus dem {@link SpscParameterRing} übernommen,
 * dann der Plan gerendert und an die {@link AudioOutputSink} übergeben. Nach {@code prefillBlocks}
 * Vorlaufblöcken startet die (virtuelle) Gerätewiedergabe; Block {@code P + k} muss spätestens zum
 * Zeitpunkt {@code t0 + (P + k) * Blockperiode} fertig sein, sonst zählt ein Buffer-Underrun.
 * Im Modus {@code paced} wartet der Thread so, dass er genau {@code P} Blöcke vorausläuft (Echtzeit);
 * im Freewheel-Modus rendert er so schnell wie möglich (Lasttest schneller als Echtzeit).</p>
 *
 * <p>Die GC-Allokationen der Render-Schleife werden thread-lokal über
 * {@code com.sun.management.ThreadMXBean#getCurrentThreadAllocatedBytes()} gemessen
 * (ab dem ersten Block nach dem Vorlauf).</p>
 */
public final class AudioRenderThread implements AutoCloseable {

    /**
     * Ergebnis eines Render-Laufs.
     *
     * @param blocksRendered     gerenderte Blöcke nach dem Vorlauf
     * @param underruns          Blöcke, die nach ihrer Geräte-Deadline fertig wurden
     * @param allocatedBytes     auf dem Render-Thread allokierte Bytes (ohne Vorlauf), {@code -1} wenn
     *                           die JVM keine Messung unterstützt
     * @param maxBlockNanos      längste Renderzeit eines Blocks in Nanosekunden
     * @param parameterUpdates   angewendete Parameter-Updates
     */
    public record RenderStats(long blocksRendered, long underruns, long allocatedBytes, long maxBlockNanos,
            long parameterUpdates) {
    }

    private final CompiledAudioGraph graph;
    private final SpscParameterRing ring;
    private final AudioOutputSink sink;
    private final long periodNanos;
    private final int prefillBlocks;
    private volatile boolean stopRequested;
    private volatile RenderStats result;
    private volatile Throwable failure;
    private volatile ThreadAffinity.Result affinityResult;
    private Thread thread;

    /**
     * Erzeugt einen Render-Thread (noch nicht gestartet).
     *
     * @param graph         kompilierter Graph
     * @param ring          Parameter-Ring (Consumer-Seite)
     * @param sink          Ausgabegerät
     * @param sampleRate    Abtastrate in Hz
     * @param prefillBlocks Anzahl Vorlaufblöcke vor Wiedergabestart (&ge; 1)
     */
    public AudioRenderThread(CompiledAudioGraph graph, SpscParameterRing ring, AudioOutputSink sink,
            int sampleRate, int prefillBlocks) {
        this.graph = Objects.requireNonNull(graph, "graph must not be null");
        this.ring = Objects.requireNonNull(ring, "ring must not be null");
        this.sink = Objects.requireNonNull(sink, "sink must not be null");
        if (sampleRate <= 0 || prefillBlocks < 1) {
            throw new IllegalArgumentException("sampleRate > 0 and prefillBlocks >= 1 required");
        }
        this.periodNanos = Math.round(graph.blockFrames() * 1.0e9 / sampleRate);
        this.prefillBlocks = prefillBlocks;
    }

    /**
     * Startet den Render-Thread.
     *
     * @param blockLimit Anzahl zu rendernder Blöcke nach dem Vorlauf ({@code <= 0}: bis {@link #close()})
     * @param paced      {@code true} für Echtzeit-Taktung, {@code false} für Freewheel
     */
    public synchronized void start(long blockLimit, boolean paced) {
        if (thread != null) {
            throw new IllegalStateException("Render thread already started");
        }
        thread = new Thread(() -> runLoop(blockLimit, paced), "kagayaki-audio-render");
        thread.setPriority(Thread.MAX_PRIORITY);
        thread.setDaemon(true);
        thread.start();
    }

    private void runLoop(long blockLimit, boolean paced) {
        try {
            affinityResult = new ThreadAffinity().pinCurrentThread(ThreadAffinity.WorkerRole.AUDIO);
            com.sun.management.ThreadMXBean mx = threadMxBean();
            float[] block = new float[graph.blockFrames()];
            int frames = graph.blockFrames();
            long updates = 0;
            for (int i = 0; i < prefillBlocks; i++) {
                updates += ring.drainTo(graph);
                graph.renderBlock(block);
                sink.write(block, frames);
            }
            long allocBefore = mx != null ? mx.getCurrentThreadAllocatedBytes() : 0L;
            long t0 = System.nanoTime();
            long rendered = 0;
            long underruns = 0;
            long maxBlock = 0;
            while (!stopRequested && (blockLimit <= 0 || rendered < blockLimit)) {
                if (paced) {
                    long wake = t0 + rendered * periodNanos;
                    long now = System.nanoTime();
                    while (now < wake && !stopRequested) {
                        LockSupport.parkNanos(wake - now);
                        now = System.nanoTime();
                    }
                }
                long start = System.nanoTime();
                updates += ring.drainTo(graph);
                graph.renderBlock(block);
                sink.write(block, frames);
                long end = System.nanoTime();
                long dur = end - start;
                if (dur > maxBlock) {
                    maxBlock = dur;
                }
                if (end > t0 + (prefillBlocks + rendered) * periodNanos) {
                    underruns++;
                }
                rendered++;
            }
            long allocated = mx != null ? mx.getCurrentThreadAllocatedBytes() - allocBefore : -1L;
            result = new RenderStats(rendered, underruns, allocated, maxBlock, updates);
        } catch (Throwable t) {
            failure = t;
        }
    }

    private static com.sun.management.ThreadMXBean threadMxBean() {
        if (ManagementFactory.getThreadMXBean() instanceof com.sun.management.ThreadMXBean mx
                && mx.isThreadAllocatedMemorySupported()) {
            if (!mx.isThreadAllocatedMemoryEnabled()) {
                mx.setThreadAllocatedMemoryEnabled(true);
            }
            return mx;
        }
        return null;
    }

    /**
     * Wartet auf das Ende eines begrenzten Laufs.
     *
     * @param timeoutMillis maximale Wartezeit
     * @return Statistik des Laufs
     * @throws InterruptedException  bei Unterbrechung
     * @throws IllegalStateException bei Timeout oder Fehler im Render-Thread
     */
    public RenderStats awaitCompletion(long timeoutMillis) throws InterruptedException {
        Thread t;
        synchronized (this) {
            t = thread;
        }
        if (t == null) {
            throw new IllegalStateException("Render thread not started");
        }
        t.join(TimeUnit.MILLISECONDS.toMillis(timeoutMillis));
        if (t.isAlive()) {
            throw new IllegalStateException("Render thread did not finish within " + timeoutMillis + " ms");
        }
        if (failure != null) {
            throw new IllegalStateException("Render thread failed", failure);
        }
        return result;
    }

    /**
     * Ob der Thread läuft.
     *
     * @return {@code true}, solange gerendert wird
     */
    public synchronized boolean isRunning() {
        return thread != null && thread.isAlive();
    }

    /**
     * Blockperiode in Nanosekunden.
     *
     * @return Periode
     */
    public long periodNanos() {
        return periodNanos;
    }

    /**
     * Liefert das Ergebnis der Thread-Affinitäts-Zuordnung ({@code #3444}) oder {@code null} vor dem Start.
     *
     * @return Affinitäts-Ergebnis oder {@code null}
     */
    public ThreadAffinity.Result affinityResult() {
        return affinityResult;
    }

    /** Stoppt den Thread und wartet kurz auf sein Ende. */
    @Override
    public void close() {
        stopRequested = true;
        Thread t;
        synchronized (this) {
            t = thread;
        }
        if (t != null) {
            try {
                t.join(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
