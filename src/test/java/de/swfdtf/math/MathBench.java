package de.swfdtf.math;

import java.lang.management.ManagementFactory;

/**
 * Minimaler Benchmark-Harness der P1-Welle 1 (statt JMH, keine neue Abhängigkeit): Aufwärmphase, danach
 * best-of-N in Nanosekunden sowie Erkennung einer ruhigen Messmaschine für harte Zeitgrenzen.
 */
final class MathBench {

    /** Einmal aufgelöst: {@code ManagementFactory.getThreadMXBean()} selbst allokiert pro Aufruf. */
    private static final com.sun.management.ThreadMXBean HOTSPOT_THREADS = resolveThreadBean();

    private MathBench() {
    }

    /**
     * Führt {@code work} erst {@code warmups}-mal, dann {@code runs}-mal gemessen aus.
     *
     * @param warmups Aufwärmläufe (JIT)
     * @param runs gemessene Läufe
     * @param work Arbeitsblock
     * @return beste Laufzeit in ns
     */
    static long bestOfNanos(int warmups, int runs, Runnable work) {
        for (int i = 0; i < warmups; i++) {
            work.run();
        }
        long best = Long.MAX_VALUE;
        for (int i = 0; i < runs; i++) {
            long t0 = System.nanoTime();
            work.run();
            best = Math.min(best, System.nanoTime() - t0);
        }
        return best;
    }

    /**
     * Harte CPU-Zeitgrenzen gelten nur auf Maschinen mit mindestens 8 Kernen und Load-Average unter 3/4 der Kerne.
     *
     * @return {@code true}, wenn Zeitgrenzen hart geprüft werden
     */
    static boolean quietMachine() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < cores * 0.75;
    }

    /**
     * Ob ein Coverage-Agent (JaCoCo) Bytecode instrumentiert; dessen Probes verfälschen Mikro-Zeitmessungen
     * enger Speicherschleifen um ein Mehrfaches.
     *
     * @return {@code true}, wenn {@code -javaagent:…jacoco…} aktiv ist
     */
    static boolean coverageAgentActive() {
        for (String arg : ManagementFactory.getRuntimeMXBean().getInputArguments()) {
            if (arg.startsWith("-javaagent:") && arg.contains("jacoco")) {
                return true;
            }
        }
        return false;
    }

    /**
     * Allokierte Heap-Bytes des aktuellen Threads (HotSpot-Erweiterung) oder {@code -1}, falls nicht verfügbar.
     *
     * @return Byte-Zähler
     */
    static long threadAllocatedBytes() {
        return HOTSPOT_THREADS != null ? HOTSPOT_THREADS.getCurrentThreadAllocatedBytes() : -1L;
    }

    private static com.sun.management.ThreadMXBean resolveThreadBean() {
        java.lang.management.ThreadMXBean bean = ManagementFactory.getThreadMXBean();
        if (bean instanceof com.sun.management.ThreadMXBean hotspot && hotspot.isThreadAllocatedMemorySupported()
                && hotspot.isThreadAllocatedMemoryEnabled()) {
            return hotspot;
        }
        return null;
    }
}
