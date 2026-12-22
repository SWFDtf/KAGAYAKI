package de.swfdtf.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lint-Lauf mit Regelkonfiguration, Schweregraden und Unterdrückung per Kommentar.
 *
 * <p>Regeln liefern {@link VJavaDiagnostic}s; die Standardregel {@link #defaultRules()} wandelt die Befunde des
 * {@link VJavaLinter} um. Eigene Regeln lassen sich als {@link LintRule} übergeben.
 *
 * <p>Konfiguration in {@value #CONFIG_FILE} im Projektwurzelverzeichnis:
 * <pre>
 * [rules]
 * unused = "off"
 * missing-jump-target = "error"
 * </pre>
 * Erlaubte Werte sind {@code error}, {@code warning}, {@code info} und {@code off}. Schlüssel sind Regelkennungen
 * oder Lint-Codes aus dem {@link DiagnosticCatalog}.
 *
 * <p>Unterdrückung: Ein Kommentar {@code vjlint:allow(regel)} auf derselben Zeile oder in einer reinen Kommentarzeile
 * direkt darüber unterdrückt genau die Diagnosen dieser Zeile, die zur Regel oder zum Code passen.
 */
public final class VJavaLintEngine {

    /** Name der Konfigurationsdatei im Projektwurzelverzeichnis. */
    public static final String CONFIG_FILE = ".vjavalint.toml";

    private static final Pattern ALLOW = Pattern.compile("vjlint:allow\\(([^)]*)\\)");
    private static final Pattern KEY = Pattern.compile("[A-Za-z0-9_-]+");

    /** Erweiterungspunkt: eine Lint-Regel liefert Diagnosen für ein Projekt. */
    @FunctionalInterface
    public interface LintRule {

        /**
         * Prüft das Projekt.
         *
         * @param projectRoot absolutes, normalisiertes Projektwurzelverzeichnis
         * @return gefundene Diagnosen; Dateipfade relativ zur Wurzel
         */
        List<VJavaDiagnostic> check(Path projectRoot);
    }

    /**
     * Regelkonfiguration.
     *
     * @param severities    überschriebene Schweregrade je Regelkennung
     * @param disabledRules deaktivierte Regelkennungen
     */
    public record Config(Map<String, VJavaLinter.Severity> severities, Set<String> disabledRules) {

        /** Konfiguration ohne Überschreibungen. */
        public static final Config DEFAULT = new Config(Map.of(), Set.of());

        /**
         * Kopiert die Sammlungen unveränderlich.
         *
         * @param severities    Schweregrade je Regel
         * @param disabledRules deaktivierte Regeln
         */
        public Config {
            severities = Map.copyOf(severities);
            disabledRules = Set.copyOf(disabledRules);
        }

        /**
         * Liest den Abschnitt {@code [rules]} aus dem Text einer {@value #CONFIG_FILE}-Datei.
         *
         * @param toml Dateiinhalt
         * @return Konfiguration
         * @throws IllegalArgumentException bei unbekannten Abschnitten, Schlüsseln oder Werten; die Meldung nennt die
         *                                  Zeile
         */
        public static Config parse(String toml) {
            Map<String, VJavaLinter.Severity> severities = new TreeMap<>();
            Set<String> disabled = new TreeSet<>();
            boolean inRules = false;
            String[] lines = toml.split("\\R", -1);
            for (int i = 0; i < lines.length; i++) {
                String line = lines[i].strip();
                int number = i + 1;
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                if (line.startsWith("[")) {
                    if (!"[rules]".equals(line)) {
                        throw new IllegalArgumentException("Zeile " + number + ": unbekannter Abschnitt " + line);
                    }
                    inRules = true;
                    continue;
                }
                if (!inRules) {
                    throw new IllegalArgumentException("Zeile " + number + ": Schlüssel außerhalb von [rules]");
                }
                int eq = line.indexOf('=');
                if (eq < 0) {
                    throw new IllegalArgumentException("Zeile " + number + ": erwartet Schlüssel = \"Wert\"");
                }
                String key = unquote(line.substring(0, eq).strip());
                if (!KEY.matcher(key).matches()) {
                    throw new IllegalArgumentException("Zeile " + number + ": ungültiger Schlüssel '" + key + "'");
                }
                String rule = ruleKey(key);
                String value = unquote(line.substring(eq + 1).strip()).toLowerCase(Locale.ROOT);
                switch (value) {
                    case "off" -> disabled.add(rule);
                    case "error" -> severities.put(rule, VJavaLinter.Severity.ERROR);
                    case "warning" -> severities.put(rule, VJavaLinter.Severity.WARNING);
                    case "info" -> severities.put(rule, VJavaLinter.Severity.INFO);
                    default -> throw new IllegalArgumentException("Zeile " + number + ": unbekannter Wert '" + value
                            + "' (erlaubt: error, warning, info, off)");
                }
            }
            return new Config(severities, disabled);
        }

        /**
         * Liest die Konfiguration aus dem Projektwurzelverzeichnis; fehlt die Datei, gilt {@link #DEFAULT}.
         *
         * @param projectRoot Projektwurzel
         * @return Konfiguration
         * @throws IOException bei Lesefehlern
         */
        public static Config load(Path projectRoot) throws IOException {
            Path file = projectRoot.resolve(CONFIG_FILE);
            if (!Files.isRegularFile(file)) {
                return DEFAULT;
            }
            return parse(Files.readString(file, StandardCharsets.UTF_8));
        }

        private static String unquote(String value) {
            if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
                return value.substring(1, value.length() - 1);
            }
            return value;
        }

        private static String ruleKey(String key) {
            Optional<DiagnosticCatalog.Entry> byLint = DiagnosticCatalog.byLintCode(key.toUpperCase(Locale.ROOT));
            return byLint.map(DiagnosticCatalog.Entry::ruleId).orElse(key.toLowerCase(Locale.ROOT));
        }
    }

    private VJavaLintEngine() {
    }

    /**
     * Liefert die Standardregel: alle Befunde des {@link VJavaLinter}.
     *
     * @return unveränderliche Regelliste
     */
    public static List<LintRule> defaultRules() {
        return List.of(VJavaLintEngine::linterDiagnostics);
    }

    /**
     * Lintet ein Projekt mit der Konfiguration aus {@value #CONFIG_FILE} und den Standardregeln.
     *
     * @param projectRoot Projektwurzel
     * @return sortierte, gefilterte Diagnosen
     * @throws IOException bei Lesefehlern der Konfiguration
     */
    public static List<VJavaDiagnostic> run(Path projectRoot) throws IOException {
        Path root = projectRoot.toAbsolutePath().normalize();
        return run(root, Config.load(root), defaultRules());
    }

    /**
     * Lintet ein Projekt mit expliziter Konfiguration und Regeln.
     *
     * @param projectRoot Projektwurzel
     * @param config      Regelkonfiguration
     * @param rules       auszuführende Regeln
     * @return sortierte, gefilterte Diagnosen
     */
    public static List<VJavaDiagnostic> run(Path projectRoot, Config config, List<LintRule> rules) {
        Objects.requireNonNull(config, "config");
        Path root = projectRoot.toAbsolutePath().normalize();
        Map<Path, List<String>> sources = new HashMap<>();
        List<VJavaDiagnostic> result = new ArrayList<>();
        for (LintRule rule : rules) {
            for (VJavaDiagnostic raw : rule.check(root)) {
                if (config.disabledRules().contains(raw.ruleId())) {
                    continue;
                }
                VJavaDiagnostic d = withSeverity(raw, config);
                if (!suppressed(d, root, sources)) {
                    result.add(d);
                }
            }
        }
        result.sort(Comparator.comparing(VJavaDiagnostic::file)
                .thenComparingInt(d -> d.span().startLine())
                .thenComparingInt(d -> d.span().startColumn())
                .thenComparing(VJavaDiagnostic::code));
        return result;
    }

    private static VJavaDiagnostic withSeverity(VJavaDiagnostic d, Config config) {
        VJavaLinter.Severity override = config.severities().get(d.ruleId());
        if (override == null) {
            return d;
        }
        return new VJavaDiagnostic(d.code(), d.ruleId(), override, d.message(), d.file(), d.span(), d.notes(),
                d.helps());
    }

    private static boolean suppressed(VJavaDiagnostic d, Path root, Map<Path, List<String>> sources) {
        List<String> lines = sources.computeIfAbsent(root.resolve(d.file()), VJavaLintEngine::readLines);
        int line = d.span().startLine();
        if (allows(lineAt(lines, line), d)) {
            return true;
        }
        String above = lineAt(lines, line - 1);
        return isCommentLine(above) && allows(above, d);
    }

    private static boolean allows(String text, VJavaDiagnostic d) {
        Matcher m = ALLOW.matcher(text);
        while (m.find()) {
            for (String token : m.group(1).split(",")) {
                String name = token.strip();
                if (name.equals(d.ruleId()) || name.equalsIgnoreCase(d.code())) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isCommentLine(String text) {
        String stripped = text.strip();
        return stripped.startsWith("#") || stripped.startsWith("//");
    }

    private static String lineAt(List<String> lines, int oneBased) {
        if (oneBased < 1 || oneBased > lines.size()) {
            return "";
        }
        return lines.get(oneBased - 1);
    }

    private static List<String> readLines(Path file) {
        if (!Files.isRegularFile(file)) {
            return List.of();
        }
        try {
            return Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException unreadable) {
            return List.of();
        }
    }

    private static List<VJavaDiagnostic> linterDiagnostics(Path root) {
        VJavaLinter.LintReport report = VJavaLinter.lint(root);
        List<VJavaDiagnostic> out = new ArrayList<>();
        for (VJavaLinter.LintIssue issue : report.issues()) {
            Optional<DiagnosticCatalog.Entry> entry = DiagnosticCatalog.byLintCode(issue.code());
            String code = entry.map(DiagnosticCatalog.Entry::code).orElse(issue.code());
            List<String> helps = entry.map(e -> List.of(e.solution())).orElse(List.of());
            out.add(new VJavaDiagnostic(code, DiagnosticCatalog.ruleIdFor(issue.code()), issue.severity(),
                    issue.message(), relative(root, issue.sourceFile()),
                    VJavaDiagnostic.Span.line(Math.max(1, issue.lineNumber())), List.of(), helps));
        }
        return out;
    }

    private static String relative(Path root, String sourceFile) {
        if (sourceFile == null || sourceFile.isEmpty()) {
            return "project.vjava.json";
        }
        Path file = Path.of(sourceFile);
        if (file.isAbsolute() && file.normalize().startsWith(root)) {
            return root.relativize(file.normalize()).toString().replace('\\', '/');
        }
        return sourceFile.replace('\\', '/');
    }
}
