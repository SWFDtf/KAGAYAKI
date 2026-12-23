package de.swfdtf.ui;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Typisierte CSV-Tabelle (RFC 4180) für Item-, Quest- und Statistik-Daten ({@code #1350}). Ungültige Eingaben bleiben
 * sichtbar in der Zelle, {@link #save()} schreibt dann nichts.
 */
public final class CsvTableModel implements DataTableWidget.Model {

    /** Spaltentyp. */
    public enum CellType {
        /** Beliebiger Text. */
        TEXT,
        /** Ganzzahl im 64-Bit-Bereich. */
        INTEGER,
        /** Endliche Dezimalzahl mit Punkt. */
        DECIMAL
    }

    private final Path file;
    private final List<String> header;
    private final List<CellType> types;
    private final List<String[]> rows = new ArrayList<>();
    private Consumer<Path> reloadListener = path -> { };

    private CsvTableModel(Path file, List<String> header, List<CellType> types) {
        this.file = file;
        this.header = header;
        this.types = types;
    }

    /**
     * Lädt eine CSV-Datei mit Kopfzeile.
     *
     * @param file  Datei (UTF-8)
     * @param types Typ je Spalte; fehlende Spalten gelten als {@link CellType#TEXT}
     * @return Modell
     * @throws IOException bei Lesefehlern oder leerer Datei
     */
    public static CsvTableModel load(Path file, List<CellType> types) throws IOException {
        List<List<String>> records = parse(Files.readString(file, StandardCharsets.UTF_8));
        if (records.isEmpty()) {
            throw new IOException("CSV ohne Kopfzeile: " + file);
        }
        List<String> header = List.copyOf(records.get(0));
        List<CellType> columnTypes = new ArrayList<>(header.size());
        for (int i = 0; i < header.size(); i++) {
            columnTypes.add(i < types.size() ? types.get(i) : CellType.TEXT);
        }
        CsvTableModel model = new CsvTableModel(file, header, columnTypes);
        for (List<String> record : records.subList(1, records.size())) {
            if (record.size() > header.size()) {
                throw new IOException("Zeile mit mehr Feldern als die Kopfzeile: " + record);
            }
            String[] cells = new String[header.size()];
            for (int i = 0; i < cells.length; i++) {
                cells[i] = i < record.size() ? record.get(i) : "";
            }
            model.rows.add(cells);
        }
        return model;
    }

    /**
     * Zerlegt CSV-Text in Datensätze.
     *
     * @param text Inhalt
     * @return Datensätze; eine abschließende Leerzeile zählt nicht
     */
    static List<List<String>> parse(String text) {
        List<List<String>> records = new ArrayList<>();
        List<String> record = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = text.startsWith("\uFEFF") ? 1 : 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c != '"') {
                    field.append(c);
                } else if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                    field.append('"');
                    i++;
                } else {
                    quoted = false;
                }
            } else if (c == '"' && field.length() == 0) {
                quoted = true;
            } else if (c == ',') {
                record.add(field.toString());
                field.setLength(0);
            } else if (c == '\n') {
                record.add(field.toString());
                field.setLength(0);
                records.add(record);
                record = new ArrayList<>();
            } else if (c != '\r') {
                field.append(c);
            }
        }
        if (field.length() > 0 || !record.isEmpty()) {
            record.add(field.toString());
            records.add(record);
        }
        return records;
    }

    /**
     * Liefert die Spaltennamen.
     *
     * @return Kopfzeile
     */
    public List<String> header() {
        return header;
    }

    /**
     * Liefert den Spaltentyp.
     *
     * @param column Spalte
     * @return Typ
     */
    public CellType type(int column) {
        return types.get(column);
    }

    @Override
    public int rowCount() {
        return rows.size();
    }

    @Override
    public double number(int row, int column) {
        String value = rows.get(row)[column].trim();
        return isValid(row, column) ? Double.parseDouble(value) : Double.NaN;
    }

    @Override
    public String text(int row, int column) {
        return rows.get(row)[column];
    }

    /**
     * Setzt den Rohtext einer Zelle.
     *
     * @param row    Zeile
     * @param column Spalte
     * @param value  Eingabe
     */
    public void set(int row, int column, String value) {
        rows.get(row)[column] = Objects.requireNonNull(value, "value");
    }

    /**
     * Prüft eine Zelle gegen ihren Spaltentyp.
     *
     * @param row    Zeile
     * @param column Spalte
     * @return {@code true}, wenn der Wert gültig ist
     */
    public boolean isValid(int row, int column) {
        String value = rows.get(row)[column].trim();
        try {
            return switch (types.get(column)) {
                case TEXT -> true;
                case INTEGER -> {
                    Long.parseLong(value);
                    yield true;
                }
                case DECIMAL -> value.matches("[+-]?(\\d+(\\.\\d*)?|\\.\\d+)([eE][+-]?\\d+)?")
                        && Double.isFinite(Double.parseDouble(value));
            };
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    /**
     * Liefert, ob alle Zellen gültig sind.
     *
     * @return {@code true}, wenn gespeichert werden darf
     */
    public boolean isValid() {
        for (int row = 0; row < rows.size(); row++) {
            for (int column = 0; column < header.size(); column++) {
                if (!isValid(row, column)) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Registriert den Empfänger für erfolgreiche Speicherungen (Live-Reload in Fenster B).
     *
     * @param listener erhält den geschriebenen Pfad
     */
    public void onSaved(Consumer<Path> listener) {
        this.reloadListener = Objects.requireNonNull(listener, "listener");
    }

    /**
     * Schreibt die Tabelle atomar, sofern alle Zellen gültig sind.
     *
     * @return {@code false}, wenn ungültige Zellen das Speichern verhindern
     * @throws UncheckedIOException bei Schreibfehlern
     */
    public boolean save() {
        if (!isValid()) {
            return false;
        }
        StringBuilder out = new StringBuilder();
        appendRecord(out, header.toArray(String[]::new));
        rows.forEach(row -> appendRecord(out, row));
        try {
            Path temp = Files.createTempFile(file.toAbsolutePath().getParent(), ".csv", ".tmp");
            Files.writeString(temp, out, StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        reloadListener.accept(file);
        return true;
    }

    private static void appendRecord(StringBuilder out, String[] cells) {
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                out.append(',');
            }
            String cell = cells[i];
            boolean quote = cell.indexOf(',') >= 0 || cell.indexOf('"') >= 0 || cell.indexOf('\n') >= 0
                    || cell.indexOf('\r') >= 0 || cells.length == 1 && cell.isEmpty();
            out.append(quote ? "\"" + cell.replace("\"", "\"\"") + "\"" : cell);
        }
        out.append('\n');
    }
}
