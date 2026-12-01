package de.swfdtf.core;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OperationsPerInvocation;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.TearDown;
import org.openjdk.jmh.annotations.Warmup;

import java.util.concurrent.TimeUnit;

/**
 * JMH-Benchmark für {@code #3433}: Durchsatz des {@link SpscRingBuffer} im SPSC-Modus
 * (Ziel: &gt; 80 Mio. Transfers/s bei 0 {@code synchronized}-Blöcken).
 */
@State(Scope.Thread)
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.SECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(1)
public class LockFreeRingBufferBenchmark {

    private static final int BATCH = 8_192;
    private static final int RING_CAPACITY = 65_536;

    private SpscRingBuffer<Integer> twoThreadRing;
    private SpscRingBuffer<Integer> singleThreadRing;
    private Integer[] payload;
    private volatile boolean running;
    private Thread consumerThread;

    /** Initialisiert beide Ringpuffer sowie den dedizierten SPSC-Consumer-Thread. */
    @Setup(Level.Trial)
    public void setUp() {
        twoThreadRing = new SpscRingBuffer<>(RING_CAPACITY);
        singleThreadRing = new SpscRingBuffer<>(RING_CAPACITY);
        payload = new Integer[BATCH];
        for (int i = 0; i < BATCH; i++) {
            payload[i] = i;
        }
        running = true;
        consumerThread = new Thread(() -> {
            final SpscRingBuffer<Integer> ring = twoThreadRing;
            while (running) {
                if (ring.poll() == null) {
                    Thread.onSpinWait();
                }
            }
            while (ring.poll() != null) {
                // Restbestand leeren.
            }
        }, "jmh-spsc-consumer");
        consumerThread.setDaemon(true);
        consumerThread.start();
    }

    /** Beendet den SPSC-Consumer-Thread sauber nach dem Benchmark-Lauf. */
    @TearDown(Level.Trial)
    public void tearDown() throws InterruptedException {
        running = false;
        if (consumerThread != null) {
            consumerThread.join(2_000L);
        }
    }

    /**
     * Misst den 2-Thread-SPSC-Transferdurchsatz (Producer schreibt, separater Consumer-Thread liest).
     *
     * @return Anzahl durchgeführter Transfers dieses Aufrufs
     */
    @Benchmark
    @OperationsPerInvocation(BATCH)
    public int spscTwoThreadTransfer() {
        final SpscRingBuffer<Integer> ring = twoThreadRing;
        final Integer[] items = payload;
        for (int i = 0; i < BATCH; i++) {
            final Integer item = items[i];
            while (!ring.offer(item)) {
                Thread.onSpinWait();
            }
        }
        return BATCH;
    }

    /**
     * Referenzmessung im Ein-Thread-Burst (8 192 {@code offer} + {@code poll} ohne Thread-Wechsel).
     *
     * @return Summe als Dead-Code-Schutz
     */
    @Benchmark
    @OperationsPerInvocation(BATCH)
    public int spscSingleThreadBurst() {
        final SpscRingBuffer<Integer> ring = singleThreadRing;
        final Integer[] items = payload;
        for (int i = 0; i < BATCH; i++) {
            ring.offer(items[i]);
        }
        int sum = 0;
        for (int i = 0; i < BATCH; i++) {
            sum += ring.poll();
        }
        return sum;
    }
}
