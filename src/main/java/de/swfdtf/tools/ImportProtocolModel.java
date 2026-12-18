package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Datenmodell des Import-Protokolls ({@code #5641}): je Asset Importdauer, Artefaktgröße, Warnungen und Fehler.
 *
 * <p>Die Ansicht ist zeilenweise: Jedes Asset ergibt eine Zeile {@link Severity#OK} ohne Befunde, sonst je Warnung
 * bzw. Fehler eine eigene Zeile. {@link #visibleRows()} wendet Schweregrad-Filter und Pfadfilter an;
 * {@link #activate(int)} liefert für eine Warnungs- oder Fehlerzeile die Anfrage, die betroffene Datei im
 * Asset-Inspector zu öffnen. Nicht thread-sicher.</p>
 */
public final class ImportProtocolModel {

    /** Schweregrad einer Protokollzeile. */
    public enum Severity {
        /** Asset ohne Befunde. */
        OK,
        /** Warnung. */
        WARNING,
        /** Fehler. */
        ERROR
    }

    /** Schweregrad-Filter der Ansicht. */
    public enum Filter {
        /** Alle Zeilen. */
        ALL,
        /** Nur Warnungen. */
        WARNINGS,
        /** Nur Fehler. */
        ERRORS
    }

    /**
     * Protokolleintrag eines Assets.
     *
     * @param path relativer Quellpfad
     * @param importerId Importer-ID (leer, wenn keiner gefunden wurde)
     * @param durationNanos Importdauer in Nanosekunden
     * @param artifactBytes Summe der Artefaktgrößen in Bytes
     * @param warnings Warnungen
     * @param errors Fehler
     */
    public record Entry(String path, String importerId, long durationNanos, long artifactBytes,
            List<String> warnings, List<String> errors) {

        /** Prüft Pflichtfelder und kopiert Listen. */
        public Entry {
            Objects.requireNonNull(path, "path");
            Objects.requireNonNull(importerId, "importerId");
            warnings = List.copyOf(Objects.requireNonNull(warnings, "warnings"));
            errors = List.copyOf(Objects.requireNonNull(errors, "errors"));
        }
    }

    /**
     * Zeile der Ansicht.
     *
     * @param path relativer Quellpfad
     * @param severity Schweregrad
     * @param message Befundtext (leer bei {@link Severity#OK})
     * @param durationNanos Importdauer des Assets in Nanosekunden
     * @param artifactBytes Artefaktgröße des Assets in Bytes
     */
    public record Row(String path, Severity severity, String message, long durationNanos, long artifactBytes) {
    }

    /**
     * Anfrage an den Asset-Inspector, die betroffene Datei zu öffnen.
     *
     * @param path relativer Quellpfad
     * @param severity Schweregrad des Befunds
     * @param message Befundtext
     */
    public record InspectorRequest(String path, Severity severity, String message) {
    }

    private final List<Entry> entries = new ArrayList<>();
    private Filter filter = Filter.ALL;
    private String pathFilter = "";

    /**
     * Erzeugt ein leeres Protokoll.
     */
    public ImportProtocolModel() {
        // Leerer Startzustand.
    }

    /**
     * Hängt einen Eintrag an.
     *
     * @param entry Eintrag
     */
    public void record(Entry entry) {
        entries.add(Objects.requireNonNull(entry, "entry"));
    }

    /**
     * Anzahl der Einträge (Assets).
     *
     * @return Anzahl
     */
    public int size() {
        return entries.size();
    }

    /**
     * Setzt den Schweregrad-Filter.
     *
     * @param filter Filter
     */
    public void setFilter(Filter filter) {
        this.filter = Objects.requireNonNull(filter, "filter");
    }

    /**
     * Setzt den Pfadfilter (Teilstring ohne Groß-/Kleinschreibung); {@code null} oder leer hebt ihn auf.
     *
     * @param text Teilstring
     */
    public void setPathFilter(String text) {
        pathFilter = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Liefert die sichtbaren Zeilen in Eingabereihenfolge unter Anwendung der Filter.
     *
     * @return unveränderliche Zeilenliste
     */
    public List<Row> visibleRows() {
        List<Row> rows = new ArrayList<>();
        for (Entry entry : entries) {
            if (!pathFilter.isEmpty() && !entry.path().toLowerCase(Locale.ROOT).contains(pathFilter)) {
                continue;
            }
            if (entry.warnings().isEmpty() && entry.errors().isEmpty()) {
                addIfVisible(rows, new Row(entry.path(), Severity.OK, "", entry.durationNanos(),
                        entry.artifactBytes()));
                continue;
            }
            for (String error : entry.errors()) {
                addIfVisible(rows, new Row(entry.path(), Severity.ERROR, error, entry.durationNanos(),
                        entry.artifactBytes()));
            }
            for (String warning : entry.warnings()) {
                addIfVisible(rows, new Row(entry.path(), Severity.WARNING, warning, entry.durationNanos(),
                        entry.artifactBytes()));
            }
        }
        return List.copyOf(rows);
    }

    /**
     * Aktiviert eine sichtbare Zeile (z. B. per Doppelklick). Nur Warnungs- und Fehlerzeilen liefern eine Anfrage.
     *
     * @param visibleRow Index in {@link #visibleRows()}
     * @return Anfrage an den Asset-Inspector oder leer
     * @throws IndexOutOfBoundsException bei ungültigem Index
     */
    public Optional<InspectorRequest> activate(int visibleRow) {
        Row row = visibleRows().get(visibleRow);
        if (row.severity() == Severity.OK) {
            return Optional.empty();
        }
        return Optional.of(new InspectorRequest(row.path(), row.severity(), row.message()));
    }

    private void addIfVisible(List<Row> rows, Row row) {
        boolean visible = switch (filter) {
            case ALL -> true;
            case WARNINGS -> row.severity() == Severity.WARNING;
            case ERRORS -> row.severity() == Severity.ERROR;
        };
        if (visible) {
            rows.add(row);
        }
    }
}
