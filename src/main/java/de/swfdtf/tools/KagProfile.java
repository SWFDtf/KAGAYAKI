package de.swfdtf.tools;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Profiler-Aufzeichnung im komprimierten Binärformat {@code .kagprof} mit A/B-Vergleich ({@code #1288}).
 */
public final class KagProfile {

    private static final int MAGIC = 0x4B414750;
    private static final int VERSION = 1;
    private static final int MAX_ENTRIES = 1_000_000;

    /**
     * Zeiten eines Render-Passes in einem Frame.
     *
     * @param cpuNanos CPU-Zeit
     * @param gpuNanos GPU-Zeit
     */
    public record Pass(long cpuNanos, long gpuNanos) {
    }

    /**
     * Ein Frame.
     *
     * @param memoryBytes belegter Speicher
     * @param passes      Zeiten je Pass
     */
    public record Frame(long memoryBytes, Map<String, Pass> passes) {
        /** Kopiert die Map. */
        public Frame {
            passes = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(passes));
        }
    }

    /** Markierung einer Vergleichszeile. */
    public enum Highlight {
        /** Regression. */
        RED,
        /** Verbesserung. */
        GREEN,
        /** Unverändert. */
        NONE
    }

    /**
     * Eine Zeile der Differenz-Tabelle.
     *
     * @param metric    Messgröße, z. B. {@code shadow GPU ms}
     * @param baseline  Mittelwert der Basis
     * @param current   Mittelwert der aktuellen Sitzung
     * @param delta     absolute Differenz
     * @param percent   relative Differenz; unendlich bei Basis 0
     * @param highlight Markierung
     */
    public record Diff(String metric, double baseline, double current, double delta, double percent,
            Highlight highlight) {
    }

    private final List<Frame> frames = new ArrayList<>();

    /** Erzeugt eine leere Aufzeichnung. */
    public KagProfile() {
    }

    /**
     * Hängt einen Frame an.
     *
     * @param frame Frame
     */
    public void add(Frame frame) {
        frames.add(frame);
    }

    /**
     * Alle Frames.
     *
     * @return unveränderliche Kopie
     */
    public List<Frame> frames() {
        return List.copyOf(frames);
    }

    /**
     * Speichert die Aufzeichnung gzip-komprimiert.
     *
     * @param file Zieldatei ({@code .kagprof})
     * @throws IOException bei Schreibfehlern
     */
    public void save(Path file) throws IOException {
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(file)))) {
            out.writeInt(MAGIC);
            out.writeInt(VERSION);
            out.writeInt(frames.size());
            for (Frame frame : frames) {
                out.writeLong(frame.memoryBytes());
                out.writeInt(frame.passes().size());
                for (Map.Entry<String, Pass> entry : frame.passes().entrySet()) {
                    out.writeUTF(entry.getKey());
                    out.writeLong(entry.getValue().cpuNanos());
                    out.writeLong(entry.getValue().gpuNanos());
                }
            }
        }
    }

    /**
     * Lädt eine Aufzeichnung.
     *
     * @param file {@code .kagprof}-Datei
     * @return Aufzeichnung
     * @throws IOException bei Lesefehlern oder ungültigem Format
     */
    public static KagProfile load(Path file) throws IOException {
        try (DataInputStream in = new DataInputStream(new GZIPInputStream(Files.newInputStream(file)))) {
            if (in.readInt() != MAGIC || in.readInt() != VERSION) {
                throw new IOException("Kein .kagprof (Version " + VERSION + "): " + file);
            }
            KagProfile profile = new KagProfile();
            for (int f = checked(in.readInt()); f > 0; f--) {
                long memory = in.readLong();
                Map<String, Pass> passes = new LinkedHashMap<>();
                for (int p = checked(in.readInt()); p > 0; p--) {
                    passes.put(in.readUTF(), new Pass(in.readLong(), in.readLong()));
                }
                profile.add(new Frame(memory, passes));
            }
            return profile;
        }
    }

    /**
     * Vergleicht Mittelwerte je Pass (CPU, GPU) und den Speicher.
     *
     * @param baseline    Basisaufzeichnung
     * @param current     aktuelle Sitzung
     * @param thresholdMs ab dieser Differenz wird eine Zeit markiert (Speicher: ab 1 %)
     * @return Zeilen in Pass-Reihenfolge
     */
    public static List<Diff> compare(KagProfile baseline, KagProfile current, double thresholdMs) {
        Set<String> names = new LinkedHashSet<>();
        baseline.frames.forEach(f -> names.addAll(f.passes().keySet()));
        current.frames.forEach(f -> names.addAll(f.passes().keySet()));
        List<Diff> rows = new ArrayList<>();
        for (String name : names) {
            rows.add(diff(name + " CPU ms", baseline.meanMs(name, false), current.meanMs(name, false), thresholdMs));
            rows.add(diff(name + " GPU ms", baseline.meanMs(name, true), current.meanMs(name, true), thresholdMs));
        }
        double before = baseline.meanMemoryMib();
        rows.add(diff("Speicher MiB", before, current.meanMemoryMib(), Math.max(before * 0.01, 1e-9)));
        return rows;
    }

    /**
     * Formatiert die Differenz-Tabelle mit ANSI-Farben.
     *
     * @param rows Vergleichszeilen
     * @return Text
     */
    public static String render(List<Diff> rows) {
        StringBuilder out = new StringBuilder();
        for (Diff d : rows) {
            String color = d.highlight() == Highlight.RED ? "\u001B[31m"
                    : d.highlight() == Highlight.GREEN ? "\u001B[32m" : "";
            out.append(color).append(String.format(Locale.ROOT, "%s | %.3f | %.3f | %+.3f | %+.1f%%",
                    d.metric(), d.baseline(), d.current(), d.delta(), d.percent()))
                    .append(color.isEmpty() ? "" : "\u001B[0m").append('\n');
        }
        return out.toString();
    }

    private static Diff diff(String metric, double before, double after, double threshold) {
        double delta = after - before;
        double percent = before == 0 ? delta == 0 ? 0 : Double.POSITIVE_INFINITY : delta / before * 100;
        Highlight highlight = delta >= threshold ? Highlight.RED
                : delta <= -threshold ? Highlight.GREEN : Highlight.NONE;
        return new Diff(metric, before, after, delta, percent, highlight);
    }

    private double meanMs(String pass, boolean gpu) {
        return frames.stream().map(f -> f.passes().get(pass)).filter(java.util.Objects::nonNull)
                .mapToLong(p -> gpu ? p.gpuNanos() : p.cpuNanos()).average().orElse(0) / 1e6;
    }

    private double meanMemoryMib() {
        return frames.stream().mapToLong(Frame::memoryBytes).average().orElse(0) / (1024 * 1024);
    }

    private static int checked(int count) throws IOException {
        if (count < 0 || count > MAX_ENTRIES) {
            throw new IOException("Ungültige Elementzahl: " + count);
        }
        return count;
    }
}
