package de.swfdtf.tools;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Färbt Dateien nach Git-Churn im gewählten Zeitfenster ein ({@code #1367}, Datenmodell).
 *
 * <p>Eingabe ist die Ausgabe von {@code git log --name-only --format=@%ct}: je Commit eine Zeile
 * {@code @<Unix-Sekunden>} gefolgt von den geänderten Pfaden und einer Leerzeile. Nur Dateien mit mindestens
 * einem Commit im Fenster {@code [now - window, now]} erhalten eine Stufe von 1 bis {@link #LEVELS}; alle
 * anderen fehlen in der Karte und bleiben ungefärbt.</p>
 */
public final class ChurnHeatMap {

    /** Höchste Heat-Stufe. */
    public static final int LEVELS = 4;

    private ChurnHeatMap() {
    }

    /**
     * Ein Commit mit Zeitpunkt und geänderten Pfaden.
     *
     * @param time  Commit-Zeitpunkt
     * @param files geänderte Pfade
     */
    public record Commit(Instant time, List<String> files) {

        /** Macht die Dateiliste unveränderlich. */
        public Commit {
            files = List.copyOf(files);
        }
    }

    /**
     * Heat-Eintrag einer Datei.
     *
     * @param commits Commits im Fenster
     * @param level   Stufe 1 bis {@link #LEVELS}, relativ zur aktivsten Datei im Fenster
     */
    public record Heat(int commits, int level) {
    }

    /**
     * Liest die Ausgabe von {@code git log --name-only --format=@%ct}.
     *
     * @param output Ausgabe des Git-Befehls
     * @return Commits in Eingabereihenfolge
     * @throws IllegalArgumentException wenn ein Pfad vor dem ersten Commit steht oder der Zeitstempel fehlt
     */
    public static List<Commit> parseGitLog(String output) {
        Objects.requireNonNull(output, "output");
        List<Commit> commits = new ArrayList<>();
        Instant time = null;
        List<String> files = new ArrayList<>();
        for (String raw : output.split("\\R", -1)) {
            String line = raw.strip();
            if (line.startsWith("@")) {
                if (time != null) {
                    commits.add(new Commit(time, files));
                    files = new ArrayList<>();
                }
                time = parseTimestamp(line.substring(1));
            } else if (!line.isEmpty()) {
                if (time == null) {
                    throw new IllegalArgumentException("Pfad vor dem ersten Commit: " + line);
                }
                files.add(line);
            }
        }
        if (time != null) {
            commits.add(new Commit(time, files));
        }
        return commits;
    }

    /**
     * Berechnet die Heat-Stufen aller Dateien mit Commits im Fenster.
     *
     * @param commits Commits, beliebige Reihenfolge
     * @param now     Bezugszeitpunkt (Fensterende)
     * @param window  Fensterlänge, etwa {@code Duration.ofDays(7)}
     * @return Heat je Datei; ohne Treffer leer
     */
    public static Map<String, Heat> heat(List<Commit> commits, Instant now, Duration window) {
        Objects.requireNonNull(commits, "commits");
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(window, "window");
        Instant from = now.minus(window);
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Commit commit : commits) {
            if (commit.time().isBefore(from) || commit.time().isAfter(now)) {
                continue;
            }
            for (String file : commit.files()) {
                counts.merge(file, 1, Integer::sum);
            }
        }
        int max = counts.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        Map<String, Heat> result = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            int level = (int) Math.ceil((double) LEVELS * entry.getValue() / max);
            result.put(entry.getKey(), new Heat(entry.getValue(), level));
        }
        return result;
    }

    private static Instant parseTimestamp(String epochSeconds) {
        try {
            return Instant.ofEpochSecond(Long.parseLong(epochSeconds.strip()));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Ungültiger Zeitstempel: " + epochSeconds, e);
        }
    }
}
