package de.swfdtf.tools;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import de.swfdtf.parser.IcuMessageExtractor;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;

import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Vollständigkeits- und Platzhalter-Audit für Lokalisierungsdateien ({@code #3262}).
 *
 * <p>Vergleicht alle gefundenen Zielsprachen in {@link VJavaAst.ProjectAst#translations()} gegen die
 * Basis-Locale (Dialogzeilen, Menütexte, Eingabeaufforderungen und Basis-Übersetzungsblöcke) auf:</p>
 * <ul>
 *   <li>fehlende Übersetzungsschlüssel ({@link IssueKind#MISSING_KEY}),</li>
 *   <li>verwaiste Einträge ohne Gegenstück in der Basis-Locale ({@link IssueKind#ORPHAN_KEY}),</li>
 *   <li>fehlende/zusätzliche Format-Platzhalter ({@link IssueKind#PLACEHOLDER_MISSING},
 *       {@link IssueKind#PLACEHOLDER_EXTRA}),</li>
 *   <li>Typfehler in Format-Platzhaltern ({@link IssueKind#PLACEHOLDER_TYPE_MISMATCH}) sowie</li>
 *   <li>ungültige ICU-MessageFormat-Ausdrücke ({@link IssueKind#ICU_ERROR}).</li>
 * </ul>
 */
public final class LocalizationAudit {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Pattern PRINTF_PATTERN =
            Pattern.compile("%(?:(\\d+)\\$)?[-#+ 0,(]*(?:\\d+)?(?:\\.(\\d+))?([bBhHsScCdoxXeEfgGaA%])");

    /** Art eines Audit-Befunds. */
    public enum IssueKind {
        /** Schlüssel aus der Basis-Locale fehlt oder ist leer. */
        MISSING_KEY,
        /** Eintrag in der Zielsprache existiert nicht in der Basis-Locale. */
        ORPHAN_KEY,
        /** Platzhalter aus der Quelle fehlt in der Übersetzung. */
        PLACEHOLDER_MISSING,
        /** Übersetzung enthält einen zusätzlichen Platzhalter ohne Quelle. */
        PLACEHOLDER_EXTRA,
        /** Format- oder ICU-Typ eines Platzhalters weicht von der Quelle ab. */
        PLACEHOLDER_TYPE_MISMATCH,
        /** Ungültige ICU-Syntax in der Übersetzung. */
        ICU_ERROR
    }

    /**
     * Einzelner Audit-Befund.
     *
     * @param kind       Befundart
     * @param language   Zielsprache
     * @param key        betroffener Schlüssel bzw. Quelltext
     * @param sourceFile Quelldatei (leer falls projektweit)
     * @param lineNumber 1-basierte Zeilennummer ({@code <= 0} falls unbekannt)
     * @param message    menschenlesbare Beschreibung
     */
    public record Finding(
            IssueKind kind,
            String language,
            String key,
            String sourceFile,
            int lineNumber,
            String message
    ) {
        /** Prüft Pflichtfelder und normalisiert Texte. */
        public Finding {
            Objects.requireNonNull(kind, "kind must not be null");
            language = language != null ? language : "";
            key = key != null ? key : "";
            sourceFile = sourceFile != null ? sourceFile : "";
            message = message != null ? message : "";
        }
    }

    /**
     * Zusammenfassung für eine einzelne Zielsprache.
     *
     * @param language          Sprachkennung
     * @param baseKeys          Anzahl der Basisschlüssel
     * @param targetKeys        Anzahl der übersetzten Schlüssel
     * @param missingKeys       Anzahl fehlender Schlüssel
     * @param orphanKeys        Anzahl verwaister Einträge
     * @param placeholderErrors Anzahl Platzhalter-/ICU-Fehler
     */
    public record LanguageSummary(
            String language,
            int baseKeys,
            int targetKeys,
            int missingKeys,
            int orphanKeys,
            int placeholderErrors
    ) {
    }

    /**
     * Gesamtergebnis eines Lokalisierungs-Audits.
     *
     * @param baseLanguage Basis-Locale
     * @param baseKeyCount Anzahl eindeutiger Schlüssel in der Basis-Locale
     * @param languages    Zusammenfassungen je Zielsprache
     * @param findings     alle Befunde
     */
    public record AuditReport(
            String baseLanguage,
            int baseKeyCount,
            List<LanguageSummary> languages,
            List<Finding> findings
    ) {
        /** Kopiert Listen unveränderlich. */
        public AuditReport {
            baseLanguage = baseLanguage != null ? baseLanguage : "default";
            languages = languages != null ? List.copyOf(languages) : List.of();
            findings = findings != null ? List.copyOf(findings) : List.of();
        }

        /**
         * Anzahl fehlender Übersetzungsschlüssel über alle Zielsprachen.
         *
         * @return Anzahl {@link IssueKind#MISSING_KEY}
         */
        public int missingKeyCount() {
            return (int) findings.stream().filter(f -> f.kind() == IssueKind.MISSING_KEY).count();
        }

        /**
         * Anzahl verwaister Einträge über alle Zielsprachen.
         *
         * @return Anzahl {@link IssueKind#ORPHAN_KEY}
         */
        public int orphanKeyCount() {
            return (int) findings.stream().filter(f -> f.kind() == IssueKind.ORPHAN_KEY).count();
        }

        /**
         * Anzahl inkonsistenter oder fehlerhafter Platzhalter und ICU-Ausdrücke.
         *
         * @return Anzahl Platzhalter-/ICU-Befunde
         */
        public int placeholderErrorCount() {
            return (int) findings.stream().filter(f -> f.kind() != IssueKind.MISSING_KEY
                    && f.kind() != IssueKind.ORPHAN_KEY).count();
        }

        /**
         * Liefert {@code true}, wenn keine fehlenden Schlüssel und keine Platzhalter-/ICU-Fehler vorliegen.
         *
         * @return {@code true} bei bestandenem Audit
         */
        public boolean passed() {
            return missingKeyCount() == 0 && placeholderErrorCount() == 0;
        }

        /**
         * Serialisiert den Bericht als JSON.
         *
         * @return formatiertes JSON
         */
        public String toJson() {
            return GSON.toJson(this);
        }
    }

    private record BaseEntry(String sourceFile, int lineNumber) {
    }

    private record TargetEntry(String text, String sourceFile, int lineNumber) {
    }

    private LocalizationAudit() {
    }

    /**
     * Scannt und prüft ein Projektverzeichnis.
     *
     * @param projectDir Projektwurzel
     * @return Audit-Bericht
     */
    public static AuditReport audit(Path projectDir) {
        Objects.requireNonNull(projectDir, "projectDir must not be null");
        Path root = projectDir.toAbsolutePath().normalize();
        if (!Files.isDirectory(root)) {
            throw new IllegalArgumentException("Projektverzeichnis nicht gefunden: " + root);
        }
        return audit(ProjectScanner.scan(root));
    }

    /**
     * Prüft einen bereits gescannten Projekt-AST.
     *
     * @param project Projekt-AST
     * @return Audit-Bericht
     */
    public static AuditReport audit(VJavaAst.ProjectAst project) {
        Objects.requireNonNull(project, "project must not be null");
        String baseLanguage = resolveBaseLanguage(project);
        String baseNorm = baseLanguage.toLowerCase(Locale.ROOT);

        Map<String, BaseEntry> baseKeys = new LinkedHashMap<>();
        for (VJavaAst.LabelNode label : project.labels().values()) {
            collectBaseStrings(label.statements(), baseKeys);
        }
        for (VJavaAst.TranslateBlock block : project.translations()) {
            if (block.language() == null) {
                continue;
            }
            if (block.language().trim().toLowerCase(Locale.ROOT).equals(baseNorm)) {
                for (VJavaAst.TranslateEntry entry : block.entries()) {
                    if (entry.originalText() != null && !entry.originalText().isEmpty()) {
                        baseKeys.putIfAbsent(entry.originalText(),
                                new BaseEntry(block.sourceFile(), block.lineNumber()));
                    }
                }
            }
        }

        Map<String, String> displayNames = new TreeMap<>();
        Map<String, Map<String, TargetEntry>> targets = new TreeMap<>();
        for (VJavaAst.TranslateBlock block : project.translations()) {
            if (block.language() == null || block.language().isBlank()) {
                continue;
            }
            String display = block.language().trim();
            String norm = display.toLowerCase(Locale.ROOT);
            if (norm.equals(baseNorm)) {
                continue;
            }
            displayNames.putIfAbsent(norm, display);
            Map<String, TargetEntry> map = targets.computeIfAbsent(norm, ignored -> new LinkedHashMap<>());
            for (VJavaAst.TranslateEntry entry : block.entries()) {
                if (entry.originalText() != null && !entry.originalText().isEmpty()) {
                    map.put(entry.originalText(), new TargetEntry(
                            entry.translatedText(), block.sourceFile(), block.lineNumber()));
                }
            }
        }

        List<Finding> findings = new ArrayList<>();
        List<LanguageSummary> summaries = new ArrayList<>();

        for (Map.Entry<String, String> langEntry : displayNames.entrySet()) {
            String norm = langEntry.getKey();
            String display = langEntry.getValue();
            Map<String, TargetEntry> targetMap = targets.getOrDefault(norm, Map.of());

            int missing = 0;
            int orphans = 0;
            int placeholderErrors = 0;

            for (Map.Entry<String, BaseEntry> base : baseKeys.entrySet()) {
                String sourceText = base.getKey();
                BaseEntry meta = base.getValue();
                TargetEntry translated = targetMap.get(sourceText);
                if (translated == null || translated.text() == null || translated.text().isBlank()) {
                    missing++;
                    findings.add(new Finding(IssueKind.MISSING_KEY, display, sourceText,
                            meta.sourceFile(), meta.lineNumber(),
                            "Fehlende Übersetzung für Sprache '" + display + "'."));
                    continue;
                }
                List<Finding> phIssues = checkPlaceholders(display, sourceText, translated);
                placeholderErrors += phIssues.size();
                findings.addAll(phIssues);
            }

            for (Map.Entry<String, TargetEntry> entry : targetMap.entrySet()) {
                if (!baseKeys.containsKey(entry.getKey())) {
                    orphans++;
                    TargetEntry te = entry.getValue();
                    findings.add(new Finding(IssueKind.ORPHAN_KEY, display, entry.getKey(),
                            te.sourceFile(), te.lineNumber(),
                            "Verwaister Übersetzungseintrag ohne Basis-Schlüssel."));
                }
            }

            summaries.add(new LanguageSummary(display, baseKeys.size(), targetMap.size(),
                    missing, orphans, placeholderErrors));
        }

        return new AuditReport(baseLanguage, baseKeys.size(), summaries, findings);
    }

    /**
     * CLI-Einstieg ohne {@link System#exit(int)}.
     *
     * @param args {@code <projectDir> [--json]}
     * @param out  Standardausgabe
     * @param err  Fehlerausgabe
     * @return Exit-Code ({@code 0} bestanden, {@code 1} Befunde, {@code 2} falscher Aufruf)
     */
    public static int runCli(String[] args, PrintStream out, PrintStream err) {
        Objects.requireNonNull(out, "out must not be null");
        Objects.requireNonNull(err, "err must not be null");
        if (args == null || args.length == 0 || args.length > 2) {
            err.println("Aufruf: LocalizationAudit <projectDir> [--json]");
            return 2;
        }
        boolean json = false;
        Path projectDir = null;
        for (String arg : args) {
            if ("--json".equals(arg)) {
                json = true;
            } else if (projectDir == null) {
                projectDir = Path.of(arg);
            } else {
                err.println("Aufruf: LocalizationAudit <projectDir> [--json]");
                return 2;
            }
        }
        if (projectDir == null) {
            err.println("Aufruf: LocalizationAudit <projectDir> [--json]");
            return 2;
        }
        try {
            AuditReport report = audit(projectDir);
            if (json) {
                out.println(report.toJson());
            } else {
                out.println("LocalizationAudit: base=" + report.baseLanguage()
                        + " keys=" + report.baseKeyCount()
                        + " missing=" + report.missingKeyCount()
                        + " orphans=" + report.orphanKeyCount()
                        + " placeholderErrors=" + report.placeholderErrorCount());
                for (Finding f : report.findings()) {
                    out.println("[" + f.kind() + "] (" + f.language() + ") " + f.sourceFile()
                            + ":" + f.lineNumber() + " " + f.message() + " -> " + f.key());
                }
            }
            return report.passed() ? 0 : 1;
        } catch (RuntimeException ex) {
            err.println("LocalizationAudit fehlgeschlagen: " + ex.getMessage());
            return 2;
        }
    }

    /**
     * Einstieg für Gradle-Task {@code auditLocalization}.
     *
     * @param args {@code <projectDir> [--json]}
     */
    public static void main(String[] args) {
        int code = runCli(args, System.out, System.err);
        if (code != 0) {
            System.exit(code);
        }
    }

    private static String resolveBaseLanguage(VJavaAst.ProjectAst project) {
        if (project.descriptor() != null && project.descriptor().getDefaultLanguage() != null
                && !project.descriptor().getDefaultLanguage().isBlank()) {
            return project.descriptor().getDefaultLanguage().trim();
        }
        return "deutsch";
    }

    private static void collectBaseStrings(List<VJavaAst.Statement> statements, Map<String, BaseEntry> out) {
        for (VJavaAst.Statement stmt : statements) {
            if (stmt instanceof VJavaAst.SayStatement say) {
                if (say.text() != null && !say.text().isEmpty()) {
                    out.putIfAbsent(say.text(), new BaseEntry(say.sourceFile(), say.lineNumber()));
                }
            } else if (stmt instanceof VJavaAst.MenuStatement menu) {
                if (menu.caption() != null && !menu.caption().isEmpty()) {
                    out.putIfAbsent(menu.caption(), new BaseEntry(menu.sourceFile(), menu.lineNumber()));
                }
                for (VJavaAst.MenuChoice choice : menu.choices()) {
                    if (choice.text() != null && !choice.text().isEmpty()) {
                        out.putIfAbsent(choice.text(), new BaseEntry(choice.sourceFile(), choice.lineNumber()));
                    }
                    collectBaseStrings(choice.body(), out);
                }
            } else if (stmt instanceof VJavaAst.InputStatement input) {
                if (input.prompt() != null && !input.prompt().isEmpty()) {
                    out.putIfAbsent(input.prompt(), new BaseEntry(input.sourceFile(), input.lineNumber()));
                }
            } else if (stmt instanceof VJavaAst.IfStatement ifs) {
                for (VJavaAst.IfBranch branch : ifs.branches()) {
                    collectBaseStrings(branch.body(), out);
                }
            } else if (stmt instanceof VJavaAst.MatchStatement ms) {
                for (VJavaAst.MatchCase mc : ms.cases()) {
                    collectBaseStrings(mc.body(), out);
                }
                if (ms.defaultBody() != null) {
                    collectBaseStrings(ms.defaultBody(), out);
                }
            } else if (stmt instanceof VJavaAst.RepeatStatement rs) {
                collectBaseStrings(rs.body(), out);
            } else if (stmt instanceof VJavaAst.WhileStatement ws) {
                collectBaseStrings(ws.body(), out);
            } else if (stmt instanceof VJavaAst.ParallelStatement ps) {
                collectBaseStrings(ps.statements(), out);
            } else if (stmt instanceof VJavaAst.RandomStatement rnd) {
                for (VJavaAst.RandomBranch rb : rnd.branches()) {
                    collectBaseStrings(rb.body(), out);
                }
            }
        }
    }

    private static List<Finding> checkPlaceholders(String language, String sourceText, TargetEntry target) {
        List<Finding> issues = new ArrayList<>();
        String translated = target.text();
        String file = target.sourceFile();
        int line = target.lineNumber();

        Map<String, String> srcBrackets = extractBracketSpecTypes(sourceText);
        Map<String, String> tgtBrackets = extractBracketSpecTypes(translated);
        for (Map.Entry<String, String> e : srcBrackets.entrySet()) {
            String name = e.getKey();
            if (!tgtBrackets.containsKey(name)) {
                issues.add(new Finding(IssueKind.PLACEHOLDER_MISSING, language, sourceText, file, line,
                        "Fehlender Platzhalter [" + name + "]."));
            } else if (!e.getValue().equals(tgtBrackets.get(name))) {
                issues.add(new Finding(IssueKind.PLACEHOLDER_TYPE_MISMATCH, language, sourceText, file, line,
                        "Platzhalter-Typabweichung für [" + name + "]: Quelle=" + e.getValue()
                                + ", Übersetzung=" + tgtBrackets.get(name) + "."));
            }
        }
        for (String name : tgtBrackets.keySet()) {
            if (!srcBrackets.containsKey(name)) {
                issues.add(new Finding(IssueKind.PLACEHOLDER_EXTRA, language, sourceText, file, line,
                        "Zusätzlicher Platzhalter [" + name + "] ohne Gegenstück in der Quelle."));
            }
        }

        Map<String, String> srcPrintf = extractPrintfTypes(sourceText);
        Map<String, String> tgtPrintf = extractPrintfTypes(translated);
        for (Map.Entry<String, String> e : srcPrintf.entrySet()) {
            String slot = e.getKey();
            if (!tgtPrintf.containsKey(slot)) {
                issues.add(new Finding(IssueKind.PLACEHOLDER_MISSING, language, sourceText, file, line,
                        "Fehlender Format-Platzhalter %" + slot + " (" + e.getValue() + ")."));
            } else if (!e.getValue().equals(tgtPrintf.get(slot))) {
                issues.add(new Finding(IssueKind.PLACEHOLDER_TYPE_MISMATCH, language, sourceText, file, line,
                        "Format-Typabweichung für Platzhalter %" + slot + ": Quelle=" + e.getValue()
                                + ", Übersetzung=" + tgtPrintf.get(slot) + "."));
            }
        }
        for (String slot : tgtPrintf.keySet()) {
            if (!srcPrintf.containsKey(slot)) {
                issues.add(new Finding(IssueKind.PLACEHOLDER_EXTRA, language, sourceText, file, line,
                        "Zusätzlicher Format-Platzhalter %" + slot + " ohne Gegenstück in der Quelle."));
            }
        }

        checkIcuPlaceholders(language, sourceText, translated, file, line, issues);
        checkStyleTags(language, sourceText, translated, file, line, issues);
        return issues;
    }

    private static void checkIcuPlaceholders(
            String language, String sourceText, String translated, String file, int line, List<Finding> issues) {
        Map<String, String> srcIcu = collectIcuKinds(language, sourceText, sourceText, file, line, null);
        Map<String, String> tgtIcu = collectIcuKinds(language, sourceText, translated, file, line, issues);
        for (Map.Entry<String, String> e : srcIcu.entrySet()) {
            if (!tgtIcu.containsKey(e.getKey())) {
                issues.add(new Finding(IssueKind.PLACEHOLDER_MISSING, language, sourceText, file, line,
                        "Fehlendes ICU-Argument {" + e.getKey() + ", " + e.getValue() + "}."));
            } else if (!e.getValue().equals(tgtIcu.get(e.getKey()))) {
                issues.add(new Finding(IssueKind.PLACEHOLDER_TYPE_MISMATCH, language, sourceText, file, line,
                        "ICU-Typabweichung für {" + e.getKey() + "}: Quelle=" + e.getValue()
                                + ", Übersetzung=" + tgtIcu.get(e.getKey()) + "."));
            }
        }
    }

    private static Map<String, String> collectIcuKinds(
            String language, String key, String text, String file, int line, List<Finding> errors) {
        Map<String, String> kinds = new LinkedHashMap<>();
        for (IcuMessageExtractor.Expression expr : IcuMessageExtractor.findExpressions(text)) {
            try {
                for (IcuMessageExtractor.Argument arg : IcuMessageExtractor.arguments(expr.text())) {
                    kinds.put(arg.name(), arg.kind().name().toLowerCase(Locale.ROOT));
                }
            } catch (IllegalArgumentException ex) {
                if (errors != null) {
                    errors.add(new Finding(IssueKind.ICU_ERROR, language, key, file, line,
                            "Ungültiger ICU-Ausdruck: " + ex.getMessage()));
                }
            }
        }
        return kinds;
    }

    private static void checkStyleTags(
            String language, String sourceText, String translated, String file, int line, List<Finding> issues) {
        Set<String> srcTags = extractStyleTags(sourceText);
        Set<String> tgtTags = extractStyleTags(translated);
        for (String tag : srcTags) {
            if (!tgtTags.contains(tag)) {
                issues.add(new Finding(IssueKind.PLACEHOLDER_MISSING, language, sourceText, file, line,
                        "Fehlendes Stil-Tag {" + tag + "}."));
            }
        }
    }

    private static Map<String, String> extractBracketSpecTypes(String text) {
        Map<String, String> out = new LinkedHashMap<>();
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '[' && i + 1 < text.length() && text.charAt(i + 1) == '[') {
                i += 2;
                continue;
            }
            if (c == '[') {
                int close = text.indexOf(']', i + 1);
                if (close > i + 1) {
                    String inner = text.substring(i + 1, close).trim();
                    if (!inner.isEmpty()) {
                        int colon = inner.indexOf(':');
                        String name = colon >= 0 ? inner.substring(0, colon).trim() : inner;
                        String spec = colon >= 0 ? inner.substring(colon + 1).trim() : "";
                        out.put(name, classifyFormatSpec(spec));
                    }
                    i = close + 1;
                    continue;
                }
            }
            i++;
        }
        return out;
    }

    private static String classifyFormatSpec(String spec) {
        if (spec.isEmpty()) {
            return "any";
        }
        char last = spec.charAt(spec.length() - 1);
        return switch (Character.toLowerCase(last)) {
            case 'f', 'e', 'g' -> "float";
            case 'd', 'x', 'o', 'b' -> "int";
            case 's' -> "string";
            case '%' -> "percent";
            default -> spec;
        };
    }

    private static Map<String, String> extractPrintfTypes(String text) {
        Map<String, String> out = new LinkedHashMap<>();
        Matcher matcher = PRINTF_PATTERN.matcher(text);
        int seq = 0;
        while (matcher.find()) {
            String conv = matcher.group(3);
            if ("%".equals(conv)) {
                continue;
            }
            seq++;
            String pos = matcher.group(1) != null ? matcher.group(1) : String.valueOf(seq);
            String type = switch (Character.toLowerCase(conv.charAt(0))) {
                case 'd', 'o', 'x' -> "int";
                case 'f', 'e', 'g', 'a' -> "float";
                case 'b' -> "bool";
                case 'c' -> "char";
                default -> "string";
            };
            out.put(pos, type);
        }
        return out;
    }

    private static Set<String> extractStyleTags(String text) {
        Set<String> tags = new LinkedHashSet<>();
        int i = 0;
        while (i < text.length()) {
            if (text.charAt(i) == '{' && i + 1 < text.length() && text.charAt(i + 1) == '{') {
                i += 2;
                continue;
            }
            if (text.charAt(i) == '{') {
                int close = findMatchingBrace(text, i);
                if (close > i + 1) {
                    String inner = text.substring(i + 1, close).trim();
                    if (!inner.isEmpty() && !IcuMessageExtractor.containsIcu("{" + inner + "}")) {
                        tags.add(inner.toLowerCase(Locale.ROOT));
                    }
                    i = close + 1;
                    continue;
                }
            }
            i++;
        }
        return tags;
    }

    private static int findMatchingBrace(String text, int open) {
        int depth = 0;
        for (int i = open; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }
}
