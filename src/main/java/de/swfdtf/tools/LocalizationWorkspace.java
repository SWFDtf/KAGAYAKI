package de.swfdtf.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Arbeitsstand der Übersetzungs-Ansicht im Studio ({@code #2747}): Zeilen, Vorschläge, Glossar, Lektor-Hinweise
 * und Speichern nach {@code tl/}.
 */
public final class LocalizationWorkspace {

    /** Datei mit den Hinweisen externer Lektoren ({@code #2763}). */
    public static final String COMMENTS_FILE = "lqa-comments.json";

    private static final Pattern VARIABLE = Pattern.compile("\\{\\s*(\\w+)\\s*,\\s*(plural|selectordinal|select)\\b");

    /** Bearbeitungsstand einer Zeile. */
    public enum Status {
        /** Noch ohne Übersetzung. */
        OPEN,
        /** Übernommen oder geändert, noch zu prüfen. */
        DRAFT,
        /** Aus den Projektdateien. */
        DONE
    }

    /** Eine Zeile des Spiels. */
    public static final class Row {
        private final String id;
        private final String speaker;
        private final String source;
        private String target;
        private Status status;
        private final List<String> comments = new ArrayList<>();

        private Row(String id, String speaker, String source, String target) {
            this.id = id;
            this.speaker = speaker;
            this.source = source;
            this.target = target;
            this.status = target.isBlank() ? Status.OPEN : Status.DONE;
        }

        /** Zeilen-ID.
         * @return ID wie im Sprecher-Drehbuch */
        public String id() {
            return id;
        }

        /** Sprecher.
         * @return Anzeigename */
        public String speaker() {
            return speaker;
        }

        /** Quelltext.
         * @return Text mit Tags */
        public String source() {
            return source;
        }

        /** Übersetzung.
         * @return Text, leer wenn offen */
        public String target() {
            return target;
        }

        /** Stand.
         * @return Stand */
        public Status status() {
            return status;
        }

        /** Offene Hinweise von Lektoren.
         * @return Hinweise */
        public List<String> comments() {
            return List.copyOf(comments);
        }
    }

    private final Path root;
    private final String language;
    private final List<Row> rows = new ArrayList<>();
    private final TbxGlossary glossary;

    private LocalizationWorkspace(Path root, String language, TbxGlossary glossary) {
        this.root = root;
        this.language = language;
        this.glossary = glossary;
    }

    /**
     * Öffnet ein Projekt für eine Zielsprache.
     *
     * @param root Projektordner
     * @param language Name des {@code translate}-Blocks
     * @return Arbeitsstand
     * @throws IOException bei Lesefehlern
     */
    public static LocalizationWorkspace open(Path root, String language) throws IOException {
        Path glossaryFile = root.resolve("glossary.tbx");
        LocalizationWorkspace workspace = new LocalizationWorkspace(root, Objects.requireNonNull(language),
                Files.isRegularFile(glossaryFile) ? TbxGlossary.load(glossaryFile) : null);
        VJavaAst.ProjectAst project = ProjectScanner.scan(root);
        Map<String, String> translated = LocDeltaPackager.translations(project, language);
        List<VoiceScriptExporter.VoiceLine> ids = VoiceScriptExporter.collect(project);
        int[] index = {0};
        project.labels().values().forEach(label -> SayStatements.walk(label.statements(), statement -> {
            if (statement instanceof VJavaAst.SayStatement say) {
                VoiceScriptExporter.VoiceLine line = ids.get(index[0]++);
                workspace.rows.add(new Row(line.id(), line.speaker(), say.text(),
                        translated.getOrDefault(say.text(), "")));
            }
        }));
        workspace.loadComments();
        return workspace;
    }

    /** Zielsprache.
     * @return Name des {@code translate}-Blocks */
    public String language() {
        return language;
    }

    /** Alle Zeilen.
     * @return Zeilen in Skriptreihenfolge */
    public List<Row> rows() {
        return List.copyOf(rows);
    }

    /**
     * Nächste oder vorige Zeile ohne Übersetzung ({@code #2798}), am Ende von vorn.
     *
     * @param from Ausgangszeile
     * @param step {@code 1} oder {@code -1}
     * @return Index; {@code from}, wenn nichts offen ist
     */
    public int nextOpen(int from, int step) {
        int size = rows.size();
        for (int i = 1; i <= size; i++) {
            int at = Math.floorMod(from + step * i, size);
            if (rows.get(at).status == Status.OPEN) {
                return at;
            }
        }
        return from;
    }

    /**
     * Setzt die Übersetzung als Entwurf.
     *
     * @param index Zeile
     * @param text Übersetzung
     */
    public void edit(int index, String text) {
        Row row = rows.get(index);
        if (!row.target.equals(text)) {
            row.target = text;
            row.status = text.isBlank() ? Status.OPEN : Status.DRAFT;
        }
    }

    /**
     * Die drei besten Vorschläge aus den übrigen übersetzten Zeilen ({@code #2699}).
     *
     * @param index Zeile
     * @return Vorschläge, bester zuerst
     */
    public List<TranslationFuzzyIndex.Suggestion> suggestions(int index) {
        TranslationFuzzyIndex memory = new TranslationFuzzyIndex();
        for (int i = 0; i < rows.size(); i++) {
            if (i != index && !rows.get(i).target.isBlank()) {
                memory.add(rows.get(i).source, rows.get(i).target, rows.get(i).id);
            }
        }
        return memory.suggest(rows.get(index).source, null, 3);
    }

    /**
     * Glossarbegriffe der Zeile.
     *
     * @param index Zeile
     * @param sourceLanguage Sprachcode der Quelle
     * @param targetLanguage Sprachcode der Übersetzung
     * @return Quellbegriff auf Zielbegriff
     */
    public Map<String, String> terms(int index, String sourceLanguage, String targetLanguage) {
        return MtDraftAdapter.terms(glossary, rows.get(index).source, sourceLanguage, targetLanguage);
    }

    /** Variablen der ICU-Blöcke eines Texts und ihre Art ({@code #2751}).
     * @param text Text
     * @return Name auf {@code plural}, {@code selectordinal} oder {@code select} */
    public static Map<String, String> variables(String text) {
        Map<String, String> result = new java.util.LinkedHashMap<>();
        Matcher matcher = VARIABLE.matcher(text);
        while (matcher.find()) {
            result.putIfAbsent(matcher.group(1), matcher.group(2));
        }
        return result;
    }

    /**
     * Liest {@value #COMMENTS_FILE} neu; jeder Hinweis erscheint als Marke an seiner Zeile.
     *
     * @throws IOException bei unlesbarer Datei
     */
    public void loadComments() throws IOException {
        rows.forEach(row -> row.comments.clear());
        Path file = root.resolve(COMMENTS_FILE);
        if (!Files.isRegularFile(file)) {
            return;
        }
        Map<String, Row> byId = new HashMap<>();
        rows.forEach(row -> byId.put(row.id, row));
        try {
            for (JsonElement element : JsonParser.parseString(Files.readString(file)).getAsJsonArray()) {
                JsonObject comment = element.getAsJsonObject();
                Row row = byId.get(comment.get("id").getAsString());
                if (row != null) {
                    row.comments.add(comment.get("comment").getAsString());
                }
            }
        } catch (RuntimeException ex) {
            throw new IOException("Unlesbare Hinweisdatei: " + file, ex);
        }
    }

    /**
     * Übernimmt eine von einem Lektor heruntergeladene Datei in das Projekt.
     *
     * @param json Liste aus {@code {"id": …, "comment": …}}
     * @throws IOException bei ungültigem Inhalt
     */
    public void importComments(String json) throws IOException {
        JsonArray array;
        try {
            array = JsonParser.parseString(json).getAsJsonArray();
        } catch (RuntimeException ex) {
            throw new IOException("Keine Hinweisliste", ex);
        }
        Files.writeString(root.resolve(COMMENTS_FILE), array.toString(), StandardCharsets.UTF_8);
        loadComments();
    }

    /**
     * Schreibt Entwürfe nach {@code tl/}: vorhandene {@code new}-Zeilen werden ersetzt, neue Einträge stehen in
     * {@code tl/<sprache>/studio.vjava}.
     *
     * @return Zahl der geschriebenen Zeilen
     * @throws IOException bei Lese- oder Schreibfehlern
     */
    public int save() throws IOException {
        int written = 0;
        Path studio = root.resolve("tl").resolve(language).resolve("studio.vjava");
        StringBuilder added = new StringBuilder();
        for (Row row : rows) {
            if (row.status != Status.DRAFT) {
                continue;
            }
            if (!replaceExisting(row)) {
                added.append("    # draft\n    old ").append(LocDeltaPackager.quote(row.source)).append("\n    new ")
                        .append(LocDeltaPackager.quote(row.target)).append('\n');
            }
            written++;
        }
        if (!added.isEmpty()) {
            Files.createDirectories(studio.getParent());
            String header = Files.isRegularFile(studio) ? Files.readString(studio)
                    : "translate " + language + " strings:\n";
            Files.writeString(studio, header + added, StandardCharsets.UTF_8);
        }
        return written;
    }

    private boolean replaceExisting(Row row) throws IOException {
        String old = "old " + LocDeltaPackager.quote(row.source);
        List<Path> files;
        try (var walk = Files.walk(root)) {
            files = walk.filter(p -> p.toString().endsWith(".vjava") && Files.isRegularFile(p)).sorted().toList();
        }
        for (Path file : files) {
            List<String> lines = new ArrayList<>(Files.readAllLines(file));
            String block = null;
            for (int i = 0; i + 1 < lines.size(); i++) {
                String stripped = lines.get(i).strip();
                if (stripped.startsWith("translate ")) {
                    block = stripped;
                }
                if (block != null && block.startsWith("translate " + language + " ") && stripped.equals(old)
                        && lines.get(i + 1).strip().startsWith("new ")) {
                    String indent = lines.get(i + 1).substring(0, lines.get(i + 1).indexOf("new "));
                    lines.set(i + 1, indent + "new " + LocDeltaPackager.quote(row.target));
                    Files.write(file, lines, StandardCharsets.UTF_8);
                    return true;
                }
            }
        }
        return false;
    }
}
