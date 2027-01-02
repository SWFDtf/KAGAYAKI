package de.swfdtf.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Status je Übersetzungszeile ({@code #2687}), als Textdatei {@code <id><TAB><Status>} neben den Übersetzungen.
 * Gesperrte Zeilen überschreibt {@link TranslationExportService#importCsv} nicht.
 */
public final class TranslationStatusStore {

    /** Leerer Bestand. */
    public TranslationStatusStore() {
    }

    /** Dateiname neben der Übersetzungsdatei. */
    public static final String FILE_NAME = "status.tsv";

    /** Bearbeitungsstand. */
    public enum Status {
        /** Entwurf. */
        DRAFT,
        /** Übersetzt. */
        TRANSLATED,
        /** Geprüft. */
        LQA_CHECKED,
        /** Gesperrt. */
        LOCKED
    }

    private final Map<String, Status> states = new TreeMap<>();

    /**
     * Lädt den Bearbeitungsstand.
     *
     * @param file Statusdatei, darf fehlen
     * @return geladener Stand
     * @throws IOException bei Lesefehlern
     */
    public static TranslationStatusStore load(Path file) throws IOException {
        TranslationStatusStore store = new TranslationStatusStore();
        if (Files.isRegularFile(file)) {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                int tab = line.indexOf('\t');
                if (tab > 0) {
                    try {
                        store.states.put(line.substring(0, tab), Status.valueOf(line.substring(tab + 1).trim()));
                    } catch (IllegalArgumentException unknown) {
                        // Nicht überspringen: sonst ginge etwa eine vertippte Sperre beim Speichern verloren.
                        throw new IOException("Unbekannter Status in " + file + ": " + line, unknown);
                    }
                }
            }
        }
        return store;
    }

    /**
     * Setzt den Stand einer Zeile.
     *
     * @param id Zeilen-ID
     * @param status neuer Stand
     */
    public void set(String id, Status status) {
        states.put(id, status);
    }

    /**
     * Liefert den Stand einer Zeile.
     *
     * @param id Zeilen-ID
     * @return Stand, ohne Eintrag {@link Status#DRAFT}
     */
    public Status get(String id) {
        return states.getOrDefault(id, Status.DRAFT);
    }

    /**
     * Speichert den Stand.
     *
     * @param file Zieldatei
     * @throws IOException bei Schreibfehlern
     */
    public void save(Path file) throws IOException {
        List<String> lines = new ArrayList<>();
        states.forEach((id, status) -> lines.add(id + "\t" + status));
        Files.write(file, lines, StandardCharsets.UTF_8);
    }
}
