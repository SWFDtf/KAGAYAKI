package de.swfdtf.core;

import java.lang.management.ManagementFactory;
import java.util.Locale;

/**
 * Geräteklassen-Einstufung ({@code #5540}): ordnet ein Gerät anhand der GPU-Kennung, des physischen
 * Arbeitsspeichers und eines Kurzbenchmarks in {@link Tier#LOW}, {@link Tier#MID} oder {@link Tier#HIGH} ein.
 *
 * <p>Die Einstufung ist die Minimalklasse aller drei Merkmale: eine schwache Komponente senkt das Gerät, eine starke
 * hebt es nicht über die schwächste hinaus. {@link #classify(Profile, double)} ist eine reine Funktion und liefert für
 * gleiche Eingaben immer dasselbe Ergebnis; der Kurzbenchmark {@link #cpuBenchmark()} nimmt das Bestwert-Ergebnis aus
 * drei Läufen, damit einzelne Störungen die Klasse nicht verschieben.</p>
 */
public final class DeviceTierClassifier {

    /** Physischer Speicher unterhalb dieser Grenze begrenzt das Gerät auf {@link Tier#LOW}. */
    static final long LOW_MEMORY_BYTES = 4L << 30;

    /** Physischer Speicher unterhalb dieser Grenze begrenzt das Gerät auf {@link Tier#MID}. */
    static final long MID_MEMORY_BYTES = 8L << 30;

    /**
     * Benchmark-Durchsatz (Iterationen pro Sekunde) unterhalb dieser Grenze begrenzt auf {@link Tier#LOW}.
     * Kalibriert auf einem Apple M3 (rund 6,6e8 Iterationen/s), mit Abstand zur Grenze, damit die
     * Einstufung dort stabil bleibt.
     */
    static final double LOW_CPU_SCORE = 1.5e8;

    /** Benchmark-Durchsatz (Iterationen pro Sekunde) unterhalb dieser Grenze begrenzt auf {@link Tier#MID}. */
    static final double MID_CPU_SCORE = 3.0e8;

    private static final int BENCHMARK_ITERATIONS = 20_000_000;
    private static final int BENCHMARK_REPEATS = 3;

    /** Senke für das Benchmark-Ergebnis, damit die JIT die Schleife nicht entfernt. */
    private static volatile long benchmarkSink;

    private DeviceTierClassifier() {
    }

    /** Leistungsklassen eines Geräts, von schwach nach stark. */
    public enum Tier {
        /** Schwaches Gerät: integrierte Grafik, wenig Speicher oder langsame CPU. */
        LOW,
        /** Mittleres Gerät. */
        MID,
        /** Starkes Gerät: dedizierte oder moderne Unified-Memory-Grafik, viel Speicher, schnelle CPU. */
        HIGH
    }

    /**
     * Gemessene Gerätemerkmale.
     *
     * @param gpuRenderer    {@code GL_RENDERER}-Kennung, leer wenn unbekannt
     * @param physicalMemory physischer Arbeitsspeicher in Byte, {@code 0} wenn unbekannt
     * @param cpuCores       Anzahl logischer CPU-Kerne
     */
    public record Profile(String gpuRenderer, long physicalMemory, int cpuCores) {

        /** Normalisiert eine fehlende GPU-Kennung zu einer leeren Zeichenkette. */
        public Profile {
            gpuRenderer = gpuRenderer != null ? gpuRenderer : "";
        }
    }

    /**
     * Stuft ein Gerät anhand seiner Merkmale und des Benchmark-Ergebnisses ein.
     *
     * @param profile  gemessene Gerätemerkmale
     * @param cpuScore Benchmark-Durchsatz aus {@link #cpuBenchmark()} (Iterationen pro Sekunde)
     * @return Leistungsklasse, die kleinste der Einzelklassen
     */
    public static Tier classify(Profile profile, double cpuScore) {
        Tier tier = gpuTier(profile.gpuRenderer());
        tier = min(tier, memoryTier(profile.physicalMemory()));
        return min(tier, cpuTier(cpuScore));
    }

    /**
     * Misst das Gerät vollständig (Kennung übergeben, Speicher und CPU selbst gemessen) und liefert die Klasse.
     *
     * @param gpuRenderer {@code GL_RENDERER} der aktiven GPU oder {@code null}
     * @return Leistungsklasse
     */
    public static Tier classifyDevice(String gpuRenderer) {
        Profile profile = new Profile(gpuRenderer, physicalMemory(), Runtime.getRuntime().availableProcessors());
        return classify(profile, cpuBenchmark());
    }

    /**
     * Liefert den Durchsatz des Kurzbenchmarks (fester Ganzzahl-Workload, bester Lauf aus drei).
     *
     * @return Iterationen pro Sekunde
     */
    public static double cpuBenchmark() {
        long best = Long.MAX_VALUE;
        for (int repeat = 0; repeat < BENCHMARK_REPEATS; repeat++) {
            long start = System.nanoTime();
            benchmarkSink = workload(BENCHMARK_ITERATIONS);
            best = Math.min(best, System.nanoTime() - start);
        }
        return BENCHMARK_ITERATIONS / (best / 1.0e9);
    }

    /**
     * Liefert den physischen Arbeitsspeicher des Systems.
     *
     * @return Speicher in Byte, {@code 0} wenn die Plattform ihn nicht meldet
     */
    static long physicalMemory() {
        var os = ManagementFactory.getOperatingSystemMXBean();
        if (os instanceof com.sun.management.OperatingSystemMXBean sun) {
            return sun.getTotalMemorySize();
        }
        return 0L;
    }

    /**
     * Ordnet die GPU-Kennung einer Klasse zu; unbekannte Kennungen gelten als {@link Tier#LOW} (konservativ).
     *
     * @param renderer {@code GL_RENDERER}
     * @return Klasse der GPU
     */
    static Tier gpuTier(String renderer) {
        String name = renderer == null ? "" : renderer.toLowerCase(Locale.ROOT);
        if (name.isBlank()) {
            return Tier.LOW;
        }
        if (name.contains("software") || name.contains("llvmpipe") || name.contains("swiftshader")
                || name.contains("mali") || name.contains("adreno") || name.contains("powervr")
                || name.contains("intel hd") || name.contains("intel(r) hd") || name.contains("intel uhd")
                || name.contains("uhd graphics")) {
            return Tier.LOW;
        }
        if (name.contains("apple m") || name.contains("nvidia") || name.contains("geforce")
                || name.contains("rtx") || name.contains("radeon rx")) {
            return Tier.HIGH;
        }
        return Tier.MID;
    }

    static Tier memoryTier(long physicalMemory) {
        if (physicalMemory <= 0L) {
            return Tier.LOW;
        }
        if (physicalMemory < LOW_MEMORY_BYTES) {
            return Tier.LOW;
        }
        return physicalMemory < MID_MEMORY_BYTES ? Tier.MID : Tier.HIGH;
    }

    static Tier cpuTier(double cpuScore) {
        if (cpuScore < LOW_CPU_SCORE) {
            return Tier.LOW;
        }
        return cpuScore < MID_CPU_SCORE ? Tier.MID : Tier.HIGH;
    }

    private static Tier min(Tier a, Tier b) {
        return a.ordinal() <= b.ordinal() ? a : b;
    }

    private static long workload(int iterations) {
        long acc = 1L;
        for (int i = 0; i < iterations; i++) {
            acc = (acc * 2654435761L) ^ (acc >>> 7) ^ i;
        }
        return acc;
    }
}
