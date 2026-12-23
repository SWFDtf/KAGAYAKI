package de.swfdtf.parser;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.Locale;

/**
 * Misst eine Funktion direkt aus Java heraus: Warmup, Median- und p99-Latenz sowie Allokation je Aufruf
 * (Ziel {@code #1174}). Die Messung nutzt {@link System#nanoTime()} und den Thread-Allokationszähler der JVM.
 */
final class VJavaBenchmark {

    private VJavaBenchmark() {
    }

    /**
     * Ergebnis eines Benchmarklaufs.
     *
     * @param name Name des Benchmarks
     * @param invocations Anzahl gemessener Aufrufe
     * @param medianNanos Median der Einzellatenz in Nanosekunden (oberer Median bei geradzahliger Anzahl)
     * @param p99Nanos 99-Perzentil der Einzellatenz in Nanosekunden
     * @param allocatedBytesPerInvocation Allokation je Aufruf in Byte, {@code -1} wenn die JVM nicht zählt
     */
    record Result(String name, int invocations, long medianNanos, long p99Nanos,
                  double allocatedBytesPerInvocation) {

        /**
         * Formatiert das Ergebnis als eine strukturierte Zeile mit Semikolon-Trennung.
         *
         * @return Zeile der Form {@code name;median_ns=…;p99_ns=…;alloc_bytes_per_op=…}
         */
        String toLine() {
            return String.format(Locale.ROOT, "%s;median_ns=%d;p99_ns=%d;alloc_bytes_per_op=%.1f",
                    name, medianNanos, p99Nanos, allocatedBytesPerInvocation);
        }
    }

    /**
     * Führt Warmup und anschließend die gemessenen Aufrufe aus.
     *
     * @param name Name für die Ausgabe
     * @param body zu messende Funktion
     * @param warmup Anzahl ungemessener Aufrufe
     * @param invocations Anzahl gemessener Aufrufe, mindestens 1
     * @return Messergebnis
     */
    static Result run(String name, Runnable body, int warmup, int invocations) {
        if (invocations < 1) {
            throw new IllegalArgumentException("invocations muss mindestens 1 sein");
        }
        for (int i = 0; i < warmup; i++) {
            body.run();
        }
        com.sun.management.ThreadMXBean threads =
                (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        boolean counting = threads.isThreadAllocatedMemorySupported();
        long threadId = Thread.currentThread().threadId();
        long[] samples = new long[invocations];
        long allocatedBefore = counting ? threads.getThreadAllocatedBytes(threadId) : 0L;
        for (int i = 0; i < invocations; i++) {
            long start = System.nanoTime();
            body.run();
            samples[i] = System.nanoTime() - start;
        }
        long allocated = counting ? threads.getThreadAllocatedBytes(threadId) - allocatedBefore : -1L;
        Arrays.sort(samples);
        long median = samples[invocations / 2];
        int p99Index = Math.min(invocations - 1, (int) Math.ceil(invocations * 0.99) - 1);
        double perInvocation = counting ? allocated / (double) invocations : -1.0;
        return new Result(name, invocations, median, samples[p99Index], perInvocation);
    }
}
