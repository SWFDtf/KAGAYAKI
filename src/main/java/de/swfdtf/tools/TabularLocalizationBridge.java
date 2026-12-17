package de.swfdtf.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * CSV/TSV- und XLSX-Lokalisierungsbrücke mit Spaltenschutz ({@code #2646}).
 *
 * <p>Tabellenaufbau: {@code id}, {@code context}, {@code original}, {@code comment}, danach eine Spalte je
 * Sprache. {@code id}, {@code context} und {@code original} sind schreibgeschützt. Beim Import gelten
 * die Werte aus der Referenz (dem Projektstand), nicht die Datei. Geänderte Kontext- oder Originalspalten
 * werden ignoriert und mit {@link #CODE_READONLY_CHANGED} gemeldet. Zellen mit Formel (Text beginnt mit
 * {@code =} oder XLSX-Formelzelle) werden ignoriert ({@link #CODE_FORMULA_IGNORED}). Eine ungültige oder
 * unbekannte ID verwirft die Zeile und meldet {@link #CODE_CORRUPT_ROW_ID} mit der Zeilennummer
 * (bei CSV/TSV die physische Zeile des Datensatzes, bei XLSX die Excel-Zeile).
 *
 * <p>CSV und TSV werden als UTF-8 mit BOM geschrieben; das BOM zählt nicht als Zeile. Kommentare
 * sind eine eigene Spalte ({@code comment}) und keine Excel-Notizen.
 */
public final class TabularLocalizationBridge {

    /** Diagnosecode für ungültige oder unbekannte Zeilen-IDs. */
    public static final String CODE_CORRUPT_ROW_ID = "CORRUPT_ROW_ID";
    /** Diagnosecode für geänderte, ignorierte schreibgeschützte Spalten. */
    public static final String CODE_READONLY_CHANGED = "READONLY_COLUMN_CHANGED";
    /** Diagnosecode für ignorierte Formelzellen. */
    public static final String CODE_FORMULA_IGNORED = "FORMULA_CELL_IGNORED";

    /** Feste Kopfzeilen vor den Sprachspalten. */
    static final List<String> FIXED_HEADERS = List.of("id", "context", "original", "comment");
    private static final Pattern ID_PATTERN = Pattern.compile("[A-Za-z0-9_.\\-]{1,128}");
    private static final boolean[] EDITABLE_PREFIX = {false, false, false, true};

    /** Unterstützte Dateiformate. */
    public enum Format {
        /** Komma-getrennt, UTF-8 mit BOM. */
        CSV,
        /** Tab-getrennt, UTF-8 mit BOM. */
        TSV,
        /** Office Open XML, erstes Arbeitsblatt. */
        XLSX
    }

    /**
     * Eine Übersetzungszeile.
     *
     * @param id eindeutige Zeilen-ID
     * @param context Kontext (schreibgeschützt)
     * @param original Originaltext (schreibgeschützt)
     * @param comment Kommentar des Übersetzers
     * @param translations Übersetzungen je Sprachkürzel
     */
    public record LocRow(
            String id,
            String context,
            String original,
            String comment,
            Map<String, String> translations) {

        /**
         * Prüft Pflichtfelder und kopiert die Übersetzungen.
         *
         * @param id ID
         * @param context Kontext
         * @param original Originaltext
         * @param comment Kommentar
         * @param translations Übersetzungen
         * @throws NullPointerException wenn ein Feld {@code null} ist
         */
        public LocRow {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(context, "context");
            Objects.requireNonNull(original, "original");
            Objects.requireNonNull(comment, "comment");
            translations = Map.copyOf(Objects.requireNonNull(translations, "translations"));
        }
    }

    /**
     * Ein Befund beim Import.
     *
     * @param rowNumber Zeilennummer (CSV/TSV: physische Zeile, XLSX: Excel-Zeile)
     * @param code Diagnosecode
     * @param message Beschreibung
     */
    public record Issue(int rowNumber, String code, String message) {

        /**
         * Prüft die Felder.
         *
         * @param rowNumber Zeilennummer
         * @param code Diagnosecode
         * @param message Beschreibung
         * @throws NullPointerException wenn {@code code} oder {@code message} {@code null} ist
         */
        public Issue {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(message, "message");
        }
    }

    /**
     * Ergebnis eines Imports.
     *
     * @param rows übernommene Zeilen mit Referenzwerten für geschützte Spalten
     * @param issues Befunde in Dateireihenfolge
     * @param languages Sprachkürzel aus der Kopfzeile
     */
    public record ImportResult(List<LocRow> rows, List<Issue> issues, List<String> languages) {

        /**
         * Erzeugt ein unveränderliches Ergebnis.
         *
         * @param rows übernommene Zeilen
         * @param issues Befunde
         * @param languages Sprachkürzel
         * @throws NullPointerException wenn ein Argument {@code null} ist
         */
        public ImportResult {
            rows = List.copyOf(rows);
            issues = List.copyOf(issues);
            languages = List.copyOf(languages);
        }
    }

    /**
     * Erstellt eine {@code TabularLocalizationBridge}; die Klasse besitzt nur statische Methoden.
     */
    public TabularLocalizationBridge() {
    }

    /**
     * Exportiert Zeilen als Tabelle im gewünschten Format.
     *
     * @param rows Übersetzungszeilen
     * @param languages Sprachkürzel in Spaltenreihenfolge
     * @param format Zielformat
     * @return Dateiinhalt als Bytes
     * @throws IOException bei Fehlern beim XLSX-Schreiben
     * @throws NullPointerException wenn ein Argument {@code null} ist
     */
    public static byte[] export(List<LocRow> rows, List<String> languages, Format format) throws IOException {
        Objects.requireNonNull(rows, "rows");
        Objects.requireNonNull(languages, "languages");
        Objects.requireNonNull(format, "format");
        List<List<String>> table = new ArrayList<>();
        List<String> header = new ArrayList<>(FIXED_HEADERS);
        header.addAll(languages);
        table.add(header);
        for (LocRow row : rows) {
            List<String> line = new ArrayList<>(List.of(row.id(), row.context(), row.original(), row.comment()));
            for (String lang : languages) {
                line.add(row.translations().getOrDefault(lang, ""));
            }
            table.add(line);
        }
        if (format == Format.XLSX) {
            boolean[] editable = new boolean[header.size()];
            for (int i = 0; i < editable.length; i++) {
                editable[i] = i < EDITABLE_PREFIX.length ? EDITABLE_PREFIX[i] : true;
            }
            return XlsxSheetCodec.write(table, editable);
        }
        char sep = format == Format.TSV ? '\t' : ',';
        StringBuilder text = new StringBuilder("﻿");
        for (List<String> line : table) {
            for (int i = 0; i < line.size(); i++) {
                if (i > 0) {
                    text.append(sep);
                }
                text.append(quote(line.get(i), sep));
            }
            text.append('\n');
        }
        return text.toString().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Importiert eine exportierte Tabelle gegen den Projektstand.
     *
     * @param data Dateiinhalt
     * @param format Format der Datei
     * @param reference Referenzzeilen (Projektstand) je ID; bestimmen Kontext und Original
     * @return übernommene Zeilen und Befunde
     * @throws IOException bei ungültiger Kopfzeile, ungültigem XLSX oder unlesbarer Datei
     * @throws NullPointerException wenn ein Argument {@code null} ist
     */
    public static ImportResult importTable(byte[] data, Format format, List<LocRow> reference) throws IOException {
        Objects.requireNonNull(data, "data");
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(reference, "reference");
        Map<String, LocRow> byId = new LinkedHashMap<>();
        for (LocRow row : reference) {
            if (byId.put(row.id(), row) != null) {
                throw new IllegalArgumentException("Doppelte Referenz-ID: " + row.id());
            }
        }
        List<XlsxSheetCodec.Row> raw;
        if (format == Format.XLSX) {
            raw = XlsxSheetCodec.read(data);
        } else {
            String text = new String(data, StandardCharsets.UTF_8);
            raw = parseDelimited(text, format == Format.TSV ? '\t' : ',');
        }
        return interpret(raw, byId);
    }

    private static ImportResult interpret(List<XlsxSheetCodec.Row> raw, Map<String, LocRow> byId) throws IOException {
        if (raw.isEmpty()) {
            throw new IOException("Tabelle ist leer");
        }
        List<String> header = values(raw.get(0));
        if (header.size() < FIXED_HEADERS.size() || !header.subList(0, FIXED_HEADERS.size()).equals(FIXED_HEADERS)) {
            throw new IOException("Kopfzeile muss mit " + FIXED_HEADERS + " beginnen, war: " + header);
        }
        List<String> languages = new ArrayList<>(header.subList(FIXED_HEADERS.size(), header.size()));
        List<LocRow> rows = new ArrayList<>();
        List<Issue> issues = new ArrayList<>();
        for (XlsxSheetCodec.Row line : raw.subList(1, raw.size())) {
            int rowNumber = line.rowNumber();
            XlsxSheetCodec.Cell idCell = cell(line, 0);
            String id = idCell.value().strip();
            if (idCell.formula()) {
                issues.add(new Issue(rowNumber, CODE_CORRUPT_ROW_ID, "Formelzelle in der ID-Spalte"));
                continue;
            }
            if (!ID_PATTERN.matcher(id).matches()) {
                issues.add(new Issue(rowNumber, CODE_CORRUPT_ROW_ID, "ungültige ID '" + id + "'"));
                continue;
            }
            LocRow ref = byId.get(id);
            if (ref == null) {
                issues.add(new Issue(rowNumber, CODE_CORRUPT_ROW_ID, "unbekannte ID '" + id + "'"));
                continue;
            }
            checkReadOnly(rowNumber, "context", cell(line, 1), ref.context(), issues);
            checkReadOnly(rowNumber, "original", cell(line, 2), ref.original(), issues);
            String comment = readCell(rowNumber, "comment", cell(line, 3), ref.comment(), issues);
            Map<String, String> translations = new LinkedHashMap<>();
            for (int i = 0; i < languages.size(); i++) {
                String lang = languages.get(i);
                String fallback = ref.translations().getOrDefault(lang, "");
                translations.put(lang, readCell(rowNumber, lang, cell(line, FIXED_HEADERS.size() + i), fallback,
                        issues));
            }
            rows.add(new LocRow(id, ref.context(), ref.original(), comment, translations));
        }
        return new ImportResult(rows, issues, languages);
    }

    private static void checkReadOnly(int rowNumber, String column, XlsxSheetCodec.Cell cell, String expected,
            List<Issue> issues) {
        if (cell.formula()) {
            issues.add(new Issue(rowNumber, CODE_READONLY_CHANGED,
                    "Formel in geschützter Spalte " + column + " ignoriert"));
        } else if (!cell.value().equals(expected)) {
            issues.add(new Issue(rowNumber, CODE_READONLY_CHANGED,
                    "geschützte Spalte " + column + " geändert, Referenzwert übernommen"));
        }
    }

    private static String readCell(int rowNumber, String column, XlsxSheetCodec.Cell cell, String fallback,
            List<Issue> issues) {
        if (cell.formula()) {
            issues.add(new Issue(rowNumber, CODE_FORMULA_IGNORED,
                    "Formel in Spalte " + column + " ignoriert, bisheriger Wert übernommen"));
            return fallback;
        }
        return cell.value();
    }

    private static XlsxSheetCodec.Cell cell(XlsxSheetCodec.Row line, int index) {
        return index < line.cells().size() ? line.cells().get(index) : new XlsxSheetCodec.Cell("", false);
    }

    private static List<String> values(XlsxSheetCodec.Row line) {
        List<String> out = new ArrayList<>();
        for (XlsxSheetCodec.Cell cell : line.cells()) {
            out.add(cell.value());
        }
        return out;
    }

    /**
     * Parst CSV/TSV in Datensätze mit physischer Startzeile. Quotes werden nach RFC 4180 behandelt, eine
     * Zeile mit Zeilenumbruch in Anführungszeichen zählt für die Zeilennummern mit.
     *
     * @param text Dateitext ohne BOM-Pflicht
     * @param sep Trennzeichen
     * @return Datensätze ohne reine Leerzeilen
     */
    static List<XlsxSheetCodec.Row> parseDelimited(String text, char sep) {
        List<XlsxSheetCodec.Row> rows = new ArrayList<>();
        int start = text.startsWith("﻿") ? 1 : 0;
        List<XlsxSheetCodec.Cell> cells = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        boolean quoted = false;
        int line = 1;
        int recordLine = 1;
        for (int i = start; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    if (c == '\n') {
                        line++;
                    }
                    field.append(c);
                }
            } else if (c == '"' && field.length() == 0 && !quoted) {
                inQuotes = true;
                quoted = true;
            } else if (c == sep) {
                cells.add(cellOf(field));
                field.setLength(0);
                quoted = false;
            } else if (c == '\n' || (c == '\r' && (i + 1 >= text.length() || text.charAt(i + 1) != '\n'))) {
                cells.add(cellOf(field));
                addRecord(rows, recordLine, cells);
                cells = new ArrayList<>();
                field.setLength(0);
                quoted = false;
                line++;
                recordLine = line;
            } else if (c != '\r') {
                field.append(c);
            }
        }
        if (field.length() > 0 || quoted || !cells.isEmpty()) {
            cells.add(cellOf(field));
            addRecord(rows, recordLine, cells);
        }
        return rows;
    }

    private static void addRecord(List<XlsxSheetCodec.Row> rows, int recordLine,
            List<XlsxSheetCodec.Cell> cells) {
        boolean blank = cells.size() == 1 && cells.get(0).value().isEmpty() && !cells.get(0).formula();
        if (!blank) {
            rows.add(new XlsxSheetCodec.Row(recordLine, new ArrayList<>(cells)));
        }
    }

    private static XlsxSheetCodec.Cell cellOf(StringBuilder field) {
        String value = field.toString();
        return new XlsxSheetCodec.Cell(value, value.startsWith("="));
    }

    private static String quote(String value, char sep) {
        boolean needs = value.indexOf(sep) >= 0 || value.indexOf('"') >= 0 || value.indexOf('\n') >= 0
                || value.indexOf('\r') >= 0;
        if (!needs) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
