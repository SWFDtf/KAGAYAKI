package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.state.TranslationEntry;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Gleicht ein als CSV exportiertes Google-Sheets- oder Airtable-Blatt mit {@code tl/<lang>/sheet.vjava} ab
 * ({@code #2681}). Die Spalten werden über ihre Überschrift gefunden: {@code key}, {@code source_de},
 * je Sprache eine Spalte, dazu wahlweise {@code lqa_status} und {@code notes}.
 *
 * <p>Aufruf: {@code SheetSyncBridge import|export <projekt> <blatt.csv> <spalte=sprache>...}, z. B.
 * {@code en=english ja=japanese}.</p>
 */
public final class SheetSyncBridge {

    private static final String FILE_NAME = "sheet.vjava";
    private static final Pattern KEY = Pattern.compile("[\\p{L}_][\\p{L}\\p{N}_.:-]*");
    private static final Pattern LANGUAGE = Pattern.compile("[A-Za-z_][A-Za-z0-9_-]*");

    private SheetSyncBridge() {
    }

    /**
     * Schreibt die Übersetzungen des Blatts ins Projekt; leere Zellen und gesperrte Zeilen bleiben unberührt.
     *
     * @param csv       Blatt
     * @param project   Projektordner
     * @param languages Spaltenüberschrift zu Sprachordner
     * @return Anzahl übernommener Zellen
     * @throws IOException bei Lese- oder Schreibfehlern oder fehlerhaftem Blatt
     */
    public static int importSheet(Path csv, Path project, Map<String, String> languages) throws IOException {
        List<Map<String, String>> rows = readRows(csv);
        Map<String, String> files = new LinkedHashMap<>();
        Map<Path, TranslationStatusStore> stores = new LinkedHashMap<>();
        int cells = 0;
        for (Map.Entry<String, String> column : languages.entrySet()) {
            String language = column.getValue();
            if (!LANGUAGE.matcher(language).matches()) {
                throw new IllegalArgumentException("Ungültige Sprache: " + language);
            }
            Path folder = project.resolve("tl").resolve(language);
            TranslationStatusStore states =
                    TranslationStatusStore.load(folder.resolve(TranslationStatusStore.FILE_NAME));
            Map<String, TranslationEntry> existing = entries(project, language);
            Map<String, TranslationEntry> result = new LinkedHashMap<>(existing);
            for (Map<String, String> row : rows) {
                String key = row.getOrDefault("key", "").strip();
                String text = row.getOrDefault(column.getKey(), "");
                if (key.isEmpty() || text.isEmpty()) {
                    continue;
                }
                if (!KEY.matcher(key).matches()) {
                    throw new IOException("Ungültiger Schlüssel im Blatt: " + key);
                }
                if (states.get(key) == TranslationStatusStore.Status.LOCKED && existing.containsKey(key)) {
                    continue;
                }
                result.put(key, new TranslationEntry(key, row.getOrDefault("source_de", ""), text, null, 0));
                String status = row.getOrDefault("lqa_status", "").strip();
                for (TranslationStatusStore.Status value : TranslationStatusStore.Status.values()) {
                    if (value.name().equalsIgnoreCase(status)) {
                        states.set(key, value);
                        stores.put(folder, states);
                    }
                }
                cells++;
            }
            StringBuilder out = new StringBuilder();
            result.forEach((key, entry) -> out.append("translate ").append(language).append(' ').append(key)
                    .append(":\n    # \"").append(TranslationExportService.escapeQuoted(entry.sourceText()))
                    .append("\"\n    \"").append(TranslationExportService.escapeQuoted(entry.translatedText()))
                    .append("\"\n\n"));
            files.put(language, out.toString());
        }
        for (Map.Entry<String, String> file : files.entrySet()) {
            Path folder = project.resolve("tl").resolve(file.getKey());
            Files.createDirectories(folder);
            Files.writeString(folder.resolve(FILE_NAME), file.getValue(), StandardCharsets.UTF_8);
        }
        for (Map.Entry<Path, TranslationStatusStore> store : stores.entrySet()) {
            Files.createDirectories(store.getKey());
            store.getValue().save(store.getKey().resolve(TranslationStatusStore.FILE_NAME));
        }
        return cells;
    }

    /**
     * Schreibt den Stand des Projekts zurück ins Blatt; Notizen einer vorhandenen Datei bleiben erhalten.
     *
     * @param project   Projektordner
     * @param csv       Blatt
     * @param languages Spaltenüberschrift zu Sprachordner
     * @throws IOException bei Lese- oder Schreibfehlern
     */
    public static void exportSheet(Path project, Path csv, Map<String, String> languages) throws IOException {
        Map<String, Map<String, String>> rows = new LinkedHashMap<>();
        if (Files.isRegularFile(csv)) {
            for (Map<String, String> row : readRows(csv)) {
                rows.put(row.getOrDefault("key", "").strip(), row);
            }
        }
        for (Map.Entry<String, String> column : languages.entrySet()) {
            TranslationStatusStore states = TranslationStatusStore.load(
                    project.resolve("tl").resolve(column.getValue()).resolve(TranslationStatusStore.FILE_NAME));
            entries(project, column.getValue()).forEach((key, entry) -> {
                Map<String, String> row = rows.computeIfAbsent(key, unused -> new LinkedHashMap<>());
                row.put("key", key);
                row.put("source_de", entry.sourceText());
                row.put(column.getKey(), entry.translatedText());
                if (states.get(key) != TranslationStatusStore.Status.DRAFT) {
                    row.put("lqa_status", states.get(key).name());
                }
            });
        }
        List<String> header = new ArrayList<>(List.of("key", "source_de"));
        header.addAll(languages.keySet());
        header.add("lqa_status");
        header.add("notes");
        rows.values().forEach(row -> row.keySet().stream().filter(name -> !header.contains(name)).toList()
                .forEach(header::add));
        StringBuilder out = new StringBuilder(String.join(",", header)).append('\n');
        for (Map<String, String> row : rows.values()) {
            out.append(String.join(",", header.stream()
                    .map(name -> TranslationExportService.escapeCsvField(row.get(name))).toList())).append('\n');
        }
        Files.writeString(csv, out.toString(), StandardCharsets.UTF_8);
    }

    private static List<Map<String, String>> readRows(Path csv) throws IOException {
        String raw = Files.readString(csv, StandardCharsets.UTF_8);
        List<List<String>> records = TranslationExportService.parseStrictCsv(
                raw.startsWith("\uFEFF") ? raw.substring(1) : raw);
        if (records.isEmpty() || !records.get(0).contains("key")) {
            throw new IOException("Blatt ohne Spalte 'key': " + csv);
        }
        List<String> header = records.get(0);
        List<Map<String, String>> rows = new ArrayList<>(records.size() - 1);
        for (List<String> record : records.subList(1, records.size())) {
            Map<String, String> row = new LinkedHashMap<>();
            for (int i = 0; i < Math.min(header.size(), record.size()); i++) {
                row.put(header.get(i), record.get(i));
            }
            rows.add(row);
        }
        return rows;
    }

    /** Einträge der von der Brücke verwalteten Datei einer Sprache, je Schlüssel. */
    private static Map<String, TranslationEntry> entries(Path project, String language) throws IOException {
        Map<String, TranslationEntry> found = new LinkedHashMap<>();
        Path own = Path.of("tl", language, FILE_NAME);
        if (!Files.isRegularFile(project.resolve(own))) {
            return found;
        }
        // Nur die eigene Datei: Blöcke aus anderen Dateien dürfen nicht dupliziert werden.
        for (VJavaAst.TranslateBlock block : ProjectScanner.scan(project).translations()) {
            if (block.language().equals(language) && block.id() != null && Path.of(block.sourceFile()).endsWith(own)) {
                for (VJavaAst.TranslateEntry entry : block.entries()) {
                    found.put(block.id(), new TranslationEntry(block.id(), entry.originalText(),
                            entry.translatedText(), entry.speaker(), 0));
                }
            }
        }
        return found;
    }

    /**
     * Kommandozeile.
     *
     * @param args siehe Klassenbeschreibung
     * @throws IOException bei Lese- oder Schreibfehlern
     */
    public static void main(String[] args) throws IOException {
        if (args.length < 4 || !(args[0].equals("import") || args[0].equals("export"))) {
            System.err.println("Aufruf: SheetSyncBridge import|export <projekt> <blatt.csv> <spalte=sprache>...");
            System.exit(2);
        }
        Map<String, String> languages = new LinkedHashMap<>();
        for (int i = 3; i < args.length; i++) {
            String[] pair = args[i].split("=", 2);
            languages.put(pair[0], pair[pair.length - 1]);
        }
        if (args[0].equals("import")) {
            System.out.println(importSheet(Path.of(args[2]), Path.of(args[1]), languages) + " Zellen übernommen");
        } else {
            exportSheet(Path.of(args[1]), Path.of(args[2]), languages);
        }
    }
}
