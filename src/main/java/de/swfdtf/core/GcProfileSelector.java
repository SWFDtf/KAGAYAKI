package de.swfdtf.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Wählt Garbage Collector und Heap-Grenzen anhand von Gerätespeicher, Kernzahl und Ziel ({@code #5525}).
 *
 * <p>Regeln: ein Kern oder weniger als 2 GiB (bzw. Web) ergibt Serial-GC; ab 3 GiB Generational ZGC (kurze Pausen);
 * dazwischen G1. Der Heap ist ein Viertel des Gerätespeichers, mobil höchstens 512 MiB, sonst höchstens 2 GiB.
 * Die Flags sind für die JVM des Spielstarts gedacht; zur Laufzeit lässt sich der Collector nicht wechseln.</p>
 */
public final class GcProfileSelector {

    private static final long MIB = 1024L * 1024L;
    private static final long GIB = 1024L * MIB;

    /** Zielplattform. */
    public enum Target {
        /** Desktop-Betriebssysteme. */
        DESKTOP,
        /** Mobilgeräte. */
        MOBILE,
        /** Browser. */
        WEB
    }

    /** Garbage Collector. */
    public enum Collector {
        /** Generational ZGC. */
        GENERATIONAL_ZGC,
        /** G1. */
        G1,
        /** Serial. */
        SERIAL
    }

    /**
     * Gewähltes Profil.
     *
     * @param collector     Collector
     * @param initialHeapMb {@code -Xms} in MiB
     * @param maxHeapMb     {@code -Xmx} in MiB
     * @param jvmFlags      vollständige JVM-Optionen
     */
    public record Profile(Collector collector, long initialHeapMb, long maxHeapMb, List<String> jvmFlags) {
    }

    private GcProfileSelector() {
    }

    /**
     * Wählt das Profil.
     *
     * @param deviceMemoryBytes physischer Speicher des Zielgeräts
     * @param processors        Kernzahl
     * @param target            Ziel
     * @param javaFeature       Java-Hauptversion der Ziel-JVM (z. B. 21)
     * @return Profil
     */
    public static Profile select(long deviceMemoryBytes, int processors, Target target, int javaFeature) {
        Objects.requireNonNull(target, "target");
        if (deviceMemoryBytes <= 0 || processors <= 0 || javaFeature < 21) {
            throw new IllegalArgumentException("Ungültiges Gerät: " + deviceMemoryBytes + " B, " + processors
                    + " Kerne, Java " + javaFeature);
        }
        Collector collector;
        if (target == Target.WEB || processors == 1 || deviceMemoryBytes < 2 * GIB) {
            collector = Collector.SERIAL;
        } else if (deviceMemoryBytes >= 3 * GIB) {
            collector = Collector.GENERATIONAL_ZGC;
        } else {
            collector = Collector.G1;
        }
        long cap = target == Target.MOBILE ? 512 : 2048;
        long max = Math.max(128, Math.min(cap, deviceMemoryBytes / 4 / MIB));
        long initial = Math.max(64, max / 4);
        List<String> flags = new ArrayList<>();
        switch (collector) {
            case GENERATIONAL_ZGC -> {
                flags.add("-XX:+UseZGC");
                // Ab Java 23 ist der generationelle Modus Standard und der Schalter abgekündigt.
                if (javaFeature < 23) {
                    flags.add("-XX:+ZGenerational");
                }
                initial = max;
            }
            case G1 -> {
                flags.add("-XX:+UseG1GC");
                flags.add("-XX:MaxGCPauseMillis=10");
            }
            case SERIAL -> flags.add("-XX:+UseSerialGC");
        }
        flags.add("-Xms" + initial + "m");
        flags.add("-Xmx" + max + "m");
        return new Profile(collector, initial, max, List.copyOf(flags));
    }
}
