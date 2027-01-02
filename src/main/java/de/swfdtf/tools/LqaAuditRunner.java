package de.swfdtf.tools;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * LQA-Audit nach MQM/DQF mit gewichtetem Release-Score ({@code #2650}).
 *
 * <p>Automatische Checks und ihre MQM-Kategorie: Tag-/Platzhalter-Mismatch (Design, major), Längenüberschreitung
 * (Design, minor), Glossar-Verstoß über {@link GlossaryVerifier} (Terminology, major), ungeprüftes Fuzzy
 * (Accuracy, major), leere Übersetzung (Accuracy, critical), doppelte Leerzeichen/Wörter (Fluency, minor).
 * Score = 100 − 100 · Σ(Schweregrad · Kategoriegewicht) / Quellwörter, mindestens 0.</p>
 *
 * <p>Projekt-Konfiguration {@value #CONFIG_FILE} (alle Felder optional): {@code threshold} (98.0),
 * {@code maxLengthRatio} (1.3), {@code glossary} (TBX-Pfad im Projekt), {@code language} (Glossarsprache),
 * {@code weights} (Kategorie → Faktor). Fuzzy-Status kommt aus {@code #, fuzzy}-Einträgen der {@code .po}-Dateien
 * des Projekts. {@code backTranslations} nennt eine JSON-Datei
 * {@code {"Übersetzung": "Rückübersetzung"}};
 * Abweichungen bei Zahlen, Einheiten und Verneinungen sind kritisch ({@code #2684}). {@link StandaloneBuilder}
 * bricht einen Release-Build unter der Schwelle ab, sobald die Datei
 * existiert.</p>
 */
public final class LqaAuditRunner {

    /** Konfigurationsdatei im Projektverzeichnis. */
    public static final String CONFIG_FILE = "lqa.json";

    /** Standard-Schwelle für Releases. */
    public static final double DEFAULT_THRESHOLD = 98.0;

    private static final double DEFAULT_LENGTH_RATIO = 1.3;
    private static final int MIN_LENGTH_CHECK = 10;
    private static final long MAX_FILE = 8L << 20;
    private static final Pattern MARKUP = Pattern.compile("\\{[^{}]*}|\\[[^\\[\\]]*]|%[sd]");
    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+");
    private static final Pattern DOUBLED = Pattern.compile("\\S {2,}\\S|(?U)\\b(\\p{L}{3,}) \\1\\b");
    private static final Pattern PO_STRING = Pattern.compile("\"(.*)\"");

    /** MQM-Kategorie. */
    public enum Category {
        /** Inhaltliche Treue. */
        ACCURACY,
        /** Sprachfluss. */
        FLUENCY,
        /** Fachbegriffe. */
        TERMINOLOGY,
        /** Markup und Layout. */
        DESIGN
    }

    /** MQM-Schweregrad. */
    public enum Severity {
        /** Geringfügig. */
        MINOR(1),
        /** Erheblich. */
        MAJOR(5),
        /** Kritisch. */
        CRITICAL(10);

        private final int penalty;

        Severity(int penalty) {
            this.penalty = penalty;
        }
    }

    /**
     * Eine zu prüfende Übersetzung.
     *
     * @param id              Fundstelle
     * @param source          Quelltext
     * @param target          Übersetzung
     * @param fuzzyUnreviewed Fuzzy-Treffer ohne Prüfung
     */
    public record Segment(String id, String source, String target, boolean fuzzyUnreviewed) {
    }

    /**
     * Ein Befund.
     *
     * @param segment  Fundstelle
     * @param category MQM-Kategorie
     * @param severity Schweregrad
     * @param check    Kennung des Checks
     * @param message  Beschreibung
     */
    public record Issue(String segment, Category category, Severity severity, String check, String message) {
    }

    /**
     * Ergebnis eines Audits.
     *
     * @param score     Release-Score 0..100
     * @param threshold geforderte Mindestpunktzahl
     * @param words     Quellwörter
     * @param penalties gewichtete Strafpunkte je Kategorie
     * @param issues    Befunde
     */
    public record Report(double score, double threshold, int words, Map<Category, Double> penalties,
                         List<Issue> issues) {

        /**
         * Prüft die Schwelle.
         *
         * @return {@code true}, wenn der Score die Schwelle erreicht
         */
        public boolean passed() {
            return score >= threshold;
        }

        /**
         * Serialisiert den Bericht maschinenlesbar.
         *
         * @return Bericht als JSON
         */
        public String toJson() {
            Map<String, Object> json = new java.util.LinkedHashMap<>();
            json.put("score", score);
            json.put("threshold", threshold);
            json.put("passed", passed());
            json.put("words", words);
            json.put("penalties", penalties);
            json.put("issues", issues);
            return new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(json);
        }

        /**
         * Erzeugt den lesbaren Bericht; alle Texte sind maskiert.
         *
         * @return eigenständiger HTML-Bericht
         */
        public String toHtml() {
            StringBuilder html = new StringBuilder("<!DOCTYPE html>\n<html lang=\"de\"><head><meta charset=\"utf-8\">"
                    + "<title>LQA-Bericht</title></head><body>\n<h1>LQA-Bericht (MQM)</h1>\n");
            html.append(String.format(Locale.ROOT, "<p>Score %.2f / Schwelle %.2f: <strong>%s</strong> (%d Wörter)"
                    + "</p>%n", score, threshold, passed() ? "bestanden" : "blockiert", words));
            html.append("<table><tr><th>Kategorie</th><th>Strafpunkte</th></tr>\n");
            penalties.forEach((category, value) -> html.append("<tr><td>").append(category).append("</td><td>")
                    .append(value).append("</td></tr>\n"));
            html.append("</table>\n<table><tr><th>Segment</th><th>Kategorie</th><th>Schwere</th>"
                    + "<th>Meldung</th></tr>\n");
            for (Issue issue : issues) {
                html.append("<tr><td>").append(escape(issue.segment())).append("</td><td>").append(issue.category())
                        .append("</td><td>").append(issue.severity()).append("</td><td>")
                        .append(escape(issue.message())).append("</td></tr>\n");
            }
            return html.append("</table>\n</body></html>\n").toString();
        }
    }

    private final double threshold;
    private final double maxLengthRatio;
    private final GlossaryVerifier glossary;
    private final Map<Category, Double> weights;

    /**
     * Erzeugt einen Runner.
     *
     * @param threshold      Mindestpunktzahl
     * @param maxLengthRatio maximales Längenverhältnis Ziel/Quelle
     * @param glossary       Glossarprüfung oder {@code null}
     * @param weights        Faktor je Kategorie (fehlende = 1)
     */
    public LqaAuditRunner(double threshold, double maxLengthRatio, GlossaryVerifier glossary,
                          Map<Category, Double> weights) {
        this.threshold = threshold;
        this.maxLengthRatio = maxLengthRatio;
        this.glossary = glossary;
        this.weights = Objects.requireNonNull(weights, "weights");
    }

    /**
     * Prüft Segmente.
     *
     * @param segments Übersetzungen
     * @return Bericht
     */
    public Report audit(List<Segment> segments) {
        List<Issue> issues = new ArrayList<>();
        int words = 0;
        for (Segment segment : segments) {
            Matcher matcher = WORD.matcher(MARKUP.matcher(segment.source()).replaceAll(" "));
            while (matcher.find()) {
                words++;
            }
            check(segment, issues);
        }
        Map<Category, Double> penalties = new EnumMap<>(Category.class);
        for (Category category : Category.values()) {
            penalties.put(category, 0.0);
        }
        for (Issue issue : issues) {
            penalties.merge(issue.category(),
                    issue.severity().penalty * weights.getOrDefault(issue.category(), 1.0), Double::sum);
        }
        double total = penalties.values().stream().mapToDouble(Double::doubleValue).sum();
        double score = Math.max(0.0, 100.0 - 100.0 * total / Math.max(1, words));
        return new Report(score, threshold, words, penalties, List.copyOf(issues));
    }

    private void check(Segment s, List<Issue> issues) {
        if (s.target().isBlank()) {
            issues.add(new Issue(s.id(), Category.ACCURACY, Severity.CRITICAL, "empty", "Übersetzung fehlt"));
            return;
        }
        List<String> expected = markup(s.source());
        List<String> actual = markup(s.target());
        if (!expected.equals(actual)) {
            issues.add(new Issue(s.id(), Category.DESIGN, Severity.MAJOR, "tag-mismatch",
                    "Tags/Platzhalter " + expected + " erwartet, " + actual + " gefunden"));
        }
        int sourceLength = MARKUP.matcher(s.source()).replaceAll("").length();
        int targetLength = MARKUP.matcher(s.target()).replaceAll("").length();
        if (targetLength > Math.max(sourceLength, MIN_LENGTH_CHECK) * maxLengthRatio) {
            issues.add(new Issue(s.id(), Category.DESIGN, Severity.MINOR, "length",
                    "Länge " + targetLength + " statt " + sourceLength));
        }
        if (s.fuzzyUnreviewed()) {
            issues.add(new Issue(s.id(), Category.ACCURACY, Severity.MAJOR, "fuzzy-unreviewed",
                    "Fuzzy-Übersetzung nicht geprüft: " + s.target()));
        }
        if (DOUBLED.matcher(s.target()).find()) {
            issues.add(new Issue(s.id(), Category.FLUENCY, Severity.MINOR, "doubled", "Doppeltes Wort/Leerzeichen"));
        }
        if (glossary != null) {
            for (GlossaryVerifier.Finding finding : glossary.verify(s.target())) {
                issues.add(new Issue(s.id(), Category.TERMINOLOGY, Severity.MAJOR, "glossary",
                        finding.found() + " → " + finding.suggestion()));
            }
        }
    }

    private static List<String> markup(String text) {
        List<String> tags = new ArrayList<>();
        Matcher matcher = MARKUP.matcher(text);
        while (matcher.find()) {
            tags.add(matcher.group());
        }
        tags.sort(null);
        return tags;
    }

    /**
     * Prüft die Übersetzungsblöcke eines Projekts mit dessen {@value #CONFIG_FILE}.
     *
     * @param projectDir Projektwurzel
     * @return Bericht
     * @throws IOException bei unlesbarer oder ungültiger Konfiguration
     */
    public static Report auditProject(Path projectDir) throws IOException {
        Path root = projectDir.toAbsolutePath().normalize();
        JsonObject config = new JsonObject();
        Path configFile = root.resolve(CONFIG_FILE);
        try {
            if (Files.isRegularFile(configFile)) {
                config = JsonParser.parseString(readLimited(configFile)).getAsJsonObject();
            }
            GlossaryVerifier verifier = null;
            if (config.has("glossary")) {
                Path file = root.resolve(config.get("glossary").getAsString()).normalize();
                if (!file.startsWith(root)) {
                    throw new IOException("Glossar außerhalb des Projekts: " + file);
                }
                verifier = new GlossaryVerifier(TbxGlossary.load(file),
                        config.has("language") ? config.get("language").getAsString() : "en");
            }
            Map<Category, Double> weights = new EnumMap<>(Category.class);
            if (config.has("weights")) {
                for (Map.Entry<String, com.google.gson.JsonElement> e : config.getAsJsonObject("weights").entrySet()) {
                    weights.put(Category.valueOf(e.getKey().toUpperCase(Locale.ROOT)), e.getValue().getAsDouble());
                }
            }
            LqaAuditRunner runner = new LqaAuditRunner(
                    config.has("threshold") ? config.get("threshold").getAsDouble() : DEFAULT_THRESHOLD,
                    config.has("maxLengthRatio") ? config.get("maxLengthRatio").getAsDouble() : DEFAULT_LENGTH_RATIO,
                    verifier, weights);
            Set<String> fuzzy = fuzzySources(root);
            List<Segment> segments = new ArrayList<>();
            for (VJavaAst.TranslateBlock block : ProjectScanner.scan(root).translations()) {
                for (VJavaAst.TranslateEntry entry : block.entries()) {
                    String source = Objects.requireNonNullElse(entry.originalText(), "");
                    segments.add(new Segment(block.sourceFile() + ":" + block.lineNumber() + " " + block.language(),
                            source, Objects.requireNonNullElse(entry.translatedText(), ""), fuzzy.contains(source)));
                }
            }
            return runner.withBackTranslations(runner.audit(segments), segments, backTranslations(root, config));
        } catch (JsonParseException | IllegalStateException | IllegalArgumentException
                | UnsupportedOperationException ex) {
            throw new IOException("LQA-Audit fehlgeschlagen: " + ex.getMessage(), ex);
        }
    }

    private static Map<String, String> backTranslations(Path root, JsonObject config) throws IOException {
        Map<String, String> result = new java.util.HashMap<>();
        if (config.has("backTranslations")) {
            Path file = root.resolve(config.get("backTranslations").getAsString()).normalize();
            if (!file.startsWith(root)) {
                throw new IOException("Rückübersetzungen außerhalb des Projekts: " + file);
            }
            JsonParser.parseString(readLimited(file)).getAsJsonObject().entrySet()
                    .forEach(e -> result.put(e.getKey(), e.getValue().getAsString()));
        }
        return result;
    }

    /** Sinnabweichungen laut Rückübersetzung ({@code #2684}) zählen als kritisch. */
    private Report withBackTranslations(Report report, List<Segment> segments, Map<String, String> back) {
        List<Issue> issues = new ArrayList<>(report.issues());
        for (Segment segment : segments) {
            String translated = back.get(segment.target());
            if (translated != null) {
                BackTranslationAudit.audit(segment.id(), segment.source(), segment.target(), ignored -> translated)
                        .forEach(f -> issues.add(new Issue(segment.id(), Category.ACCURACY, Severity.CRITICAL,
                                f.code(), f.message())));
            }
        }
        if (issues.size() == report.issues().size()) {
            return report;
        }
        Map<Category, Double> penalties = new EnumMap<>(report.penalties());
        for (Issue issue : issues.subList(report.issues().size(), issues.size())) {
            penalties.merge(issue.category(),
                    issue.severity().penalty * weights.getOrDefault(issue.category(), 1.0), Double::sum);
        }
        double total = penalties.values().stream().mapToDouble(Double::doubleValue).sum();
        double score = Math.max(0.0, 100.0 - 100.0 * total / Math.max(1, report.words()));
        return new Report(score, threshold, report.words(), penalties, List.copyOf(issues));
    }

    private static Set<String> fuzzySources(Path root) throws IOException {
        List<Path> catalogs;
        try (Stream<Path> walk = Files.walk(root, 8)) {
            catalogs = walk.filter(p -> p.toString().endsWith(".po") && Files.isRegularFile(p)).sorted().toList();
        }
        Set<String> fuzzy = new HashSet<>();
        for (Path catalog : catalogs) {
            boolean flagged = false;
            StringBuilder msgid = null;
            for (String line : readLimited(catalog).split("\n")) {
                String trimmed = line.strip();
                if (trimmed.startsWith("#,") && trimmed.contains("fuzzy")) {
                    flagged = true;
                } else if (trimmed.startsWith("msgid ") || msgid != null && trimmed.startsWith("\"")) {
                    Matcher matcher = PO_STRING.matcher(trimmed);
                    if (msgid == null) {
                        msgid = new StringBuilder();
                    }
                    if (matcher.find()) {
                        msgid.append(matcher.group(1).replace("\\n", "\n").replace("\\\"", "\"")
                                .replace("\\\\", "\\"));
                    }
                } else if (msgid != null) {
                    if (flagged) {
                        fuzzy.add(msgid.toString());
                    }
                    flagged = false;
                    msgid = null;
                }
            }
        }
        return fuzzy;
    }

    /**
     * Release-Gate: schreibt {@code lqa-report.json} und {@code lqa-report.html} und bricht unter der Schwelle ab.
     *
     * @param projectDir Projektwurzel
     * @param reportDir  Zielverzeichnis der Berichte
     * @return Bericht
     * @throws IOException           bei Lese- oder Schreibfehlern
     * @throws IllegalStateException wenn der Score unter der Schwelle liegt
     */
    public static Report enforceReleaseGate(Path projectDir, Path reportDir) throws IOException {
        Report report = auditProject(projectDir);
        Files.createDirectories(reportDir);
        Files.writeString(reportDir.resolve("lqa-report.json"), report.toJson(), StandardCharsets.UTF_8);
        Files.writeString(reportDir.resolve("lqa-report.html"), report.toHtml(), StandardCharsets.UTF_8);
        if (!report.passed()) {
            throw new IllegalStateException(String.format(Locale.ROOT,
                    "Release blockiert: LQA-Score %.2f unter Schwelle %.2f (%d Befunde, siehe %s)", report.score(),
                    report.threshold(), report.issues().size(), reportDir.resolve("lqa-report.html")));
        }
        return report;
    }

    private static String readLimited(Path file) throws IOException {
        if (Files.size(file) > MAX_FILE) {
            throw new IOException("Datei zu groß: " + file);
        }
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
