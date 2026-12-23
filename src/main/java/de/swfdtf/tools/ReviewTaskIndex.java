package de.swfdtf.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Inkrementeller Index der Kommentar-Tags {@code TODO}, {@code FIXME} und {@code REVIEW} für das
 * Task-Panel ({@code #1292}).
 *
 * <p>Format: {@code # TAG(@name, P1): Text}; Bearbeiter und Priorität sind optional. Ändert sich eine Datei,
 * wird nur diese neu eingelesen.</p>
 */
public final class ReviewTaskIndex {

    /**
     * Eine offene Aufgabe.
     *
     * @param file     Datei
     * @param line     1-basierte Zeile
     * @param tag      {@code TODO}, {@code FIXME} oder {@code REVIEW}
     * @param assignee Bearbeiter ohne {@code @} oder {@code ""}
     * @param priority {@code P0}..{@code P5} oder {@code ""}
     * @param text     Beschreibung
     */
    public record Task(Path file, int line, String tag, String assignee, String priority, String text) {
    }

    private static final Pattern TAG = Pattern.compile("\\b(TODO|FIXME|REVIEW)\\b"
            + "(?:\\(\\s*(?:@([\\w.-]+))?\\s*,?\\s*(P[0-5])?\\s*\\))?\\s*:?\\s*(.*)");

    private final Map<Path, List<Task>> tasks = new ConcurrentHashMap<>();

    /** Erzeugt einen leeren Index. */
    public ReviewTaskIndex() {
    }

    /**
     * Indiziert alle {@code .vjava}-Dateien unterhalb von {@code root} neu.
     *
     * @param root Projektwurzel
     * @throws IOException bei Lesefehlern
     */
    public void indexProject(Path root) throws IOException {
        tasks.clear();
        List<Path> scripts;
        try (Stream<Path> walk = Files.walk(root)) {
            scripts = walk.filter(p -> p.toString().endsWith(".vjava") && Files.isRegularFile(p)).toList();
        }
        for (Path file : scripts) {
            refresh(file);
        }
    }

    /**
     * Liest eine geänderte, neue oder gelöschte Datei neu ein.
     *
     * @param file Datei
     * @throws IOException bei Lesefehlern
     */
    public void refresh(Path file) throws IOException {
        if (Files.isRegularFile(file)) {
            update(file, Files.readString(file, StandardCharsets.UTF_8));
        } else {
            tasks.remove(file);
        }
    }

    /**
     * Übernimmt den (ggf. ungespeicherten) Inhalt einer Datei.
     *
     * @param file    Datei
     * @param content Quelltext
     */
    public void update(Path file, String content) {
        VJavaSourceRegions.Region[] regions = VJavaSourceRegions.classify(content);
        List<Task> found = new ArrayList<>();
        Matcher matcher = TAG.matcher(content);
        int line = 1;
        int scanned = 0;
        while (matcher.find()) {
            VJavaSourceRegions.Region region = regions[matcher.start()];
            if (region != VJavaSourceRegions.Region.COMMENT && region != VJavaSourceRegions.Region.JAVA_COMMENT) {
                continue;
            }
            for (; scanned < matcher.start(); scanned++) {
                line += content.charAt(scanned) == '\n' ? 1 : 0;
            }
            found.add(new Task(file, line, matcher.group(1),
                    matcher.group(2) == null ? "" : matcher.group(2),
                    matcher.group(3) == null ? "" : matcher.group(3), matcher.group(4).strip()));
        }
        tasks.put(file, List.copyOf(found));
    }

    /**
     * Anzahl aller Aufgaben.
     *
     * @return Aufgabenzahl
     */
    public int count() {
        return tasks.values().stream().mapToInt(List::size).sum();
    }

    /**
     * Gefilterte Aufgaben, sortiert nach Priorität, Datei und Zeile. {@code null} oder {@code ""} filtert nicht.
     *
     * @param assignee Bearbeiter
     * @param priority Priorität
     * @param file     Teil des Dateipfads
     * @return Aufgabenliste
     */
    public List<Task> filter(String assignee, String priority, String file) {
        return tasks.values().stream().flatMap(List::stream)
                .filter(t -> assignee == null || assignee.isEmpty() || t.assignee().equals(assignee))
                .filter(t -> priority == null || priority.isEmpty() || t.priority().equals(priority))
                .filter(t -> file == null || file.isEmpty() || t.file().toString().contains(file))
                .sorted(Comparator.comparing((Task t) -> t.priority().isEmpty() ? "P9" : t.priority())
                        .thenComparing(Task::file).thenComparingInt(Task::line))
                .toList();
    }
}
