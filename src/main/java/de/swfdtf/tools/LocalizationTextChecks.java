package de.swfdtf.tools;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import de.swfdtf.parser.IcuMessageCompiler;
import de.swfdtf.parser.IcuMessageExtractor;
import de.swfdtf.parser.VJavaAst;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Textprüfungen des Linters für Lokalisierung: geschützte Token ({@code #2678}), Zeilenumbrüche und
 * Randleerzeichen ({@code #2677}), BiDi-Isolate ({@code #2676}), gemischte Schriftsysteme ({@code #2711})
 * und zusammengesetzte Sätze ({@code #2675}).
 */
public final class LocalizationTextChecks {

    private static final Pattern PLACEHOLDER = Pattern.compile("(?<!\\[)\\[(?!\\[)[^\\[\\]]+]");
    private static final Pattern WAIT_TAG = Pattern.compile("\\{(?:pause|w|p|nw)(?:=[^}]*)?}");
    private static final Pattern URL = Pattern.compile("https?://[^\\s\"'<>{}\\[\\]]*[^\\s\"'<>{}\\[\\].,;:!?)]");
    private static final Pattern MARKUP = Pattern.compile("\\{[^{}]*}|\\[[^\\[\\]]*]");
    private static final Pattern SIGNED_OR_RANGE = Pattern.compile(
            "[+\\-−]\\d+|\\d+\\s*[-–]\\s*\\d+|\\d+(?:[.,]\\d+)?\\s?%");
    private static final Pattern WORDY_LITERAL = Pattern.compile(
            "\"[^\"\\n]*\\p{L}{2,}[^\"\\n]*\\s\"\\s*\\+\\s*[A-Za-z_]"
                    + "|[A-Za-z_0-9)\\]]\\s*\\+\\s*\"\\s[^\"\\n]*\\p{L}{2,}");

    private LocalizationTextChecks() {
    }

    static void lint(VJavaAst.ProjectAst project, boolean strictI18n, List<VJavaLinter.LintIssue> issues) {
        List<Pattern> guards = loadGuards(project.projectRoot(), issues);
        boolean convertCurrency = flag(project.projectRoot(), "convertCurrencySymbol");
        Map<String, Double> badges = badges(project.projectRoot());
        for (VJavaAst.LabelNode label : project.labels().values()) {
            lintStatements(label.statements(), strictI18n, issues);
        }
        for (VJavaAst.TranslateBlock block : project.translations()) {
            String where = "Block '" + block.id() + "' (" + block.language() + ")";
            for (VJavaAst.TranslateEntry entry : block.entries()) {
                String source = entry.originalText();
                String target = entry.translatedText();
                if (target == null || target.isEmpty()) {
                    continue;
                }
                checkScripts(target, block.sourceFile(), block.lineNumber(), issues);
                checkBidi(target, where, block.sourceFile(), block.lineNumber(), issues);
                if (source == null || source.isEmpty()) {
                    continue;
                }
                checkProtected(source, target, guards, where, block, issues);
                if (convertCurrency && !block.language().toLowerCase(Locale.ROOT).startsWith("en")) {
                    checkLocale(source, target, where, block, issues);
                }
                checkRedundantIcu(target, where, block, issues);
                checkEdges(source, target, where, block, issues);
                checkTags(source, target, where, block, issues);
                checkBadge(badges.get(source), target, where, block, issues);
            }
        }
    }

    private static final Pattern TAG = Pattern.compile("\\{\\{|\\{(/?)([A-Za-z_]+)[^{}]*}");
    private static final Set<String> PAIRED = Set.of("b", "i", "u", "s", "color", "size", "font", "a", "ruby",
            "shake", "wave", "table", "tr", "td");

    /** Unvollständige Auszeichnung in der Übersetzung, mit Position ({@code #2789}). */
    private static void checkTags(String source, String target, String where, VJavaAst.TranslateBlock block,
                                  List<VJavaLinter.LintIssue> issues) {
        String defect = tagDefect(target);
        if (defect != null && tagDefect(source) == null) {
            issues.add(new VJavaLinter.LintIssue(VJavaLinter.Severity.ERROR, "TAG_UNBALANCED",
                    where + ": " + defect, block.sourceFile(), block.lineNumber()));
        }
    }

    private static String tagDefect(String text) {
        List<Matcher> open = new ArrayList<>();
        Matcher m = TAG.matcher(text);
        while (m.find()) {
            String name = m.group(2);
            if (name == null) {
                continue;
            }
            if (!m.group(1).isEmpty()) {
                if (open.isEmpty() || !open.get(open.size() - 1).group(2).equals(name)) {
                    return "{/" + name + "} an Position " + (m.start() + 1) + " passt zu keinem offenen Tag";
                }
                open.remove(open.size() - 1);
            } else if (PAIRED.contains(name)) {
                Matcher copy = TAG.matcher(text);
                copy.find(m.start());
                open.add(copy);
            }
        }
        return open.isEmpty() ? null : open.get(0).group() + " an Position " + (open.get(0).start() + 1)
                + " wird nicht geschlossen";
    }

    private static final Pattern DOLLAR_OR_US_DATE = Pattern.compile(
            "\\$\\s?\\d+(?:[.,]\\d+)?|\\b(?:0?[1-9]|1[0-2])/(?:1[3-9]|2\\d|3[01])/\\d{4}\\b");

    // Geschätzte Breite je Zeichen einer 14-px-Badge-Schrift in Versalien.
    private static final double BADGE_CHAR_PX = 8.4;

    /** {@code "badges": {"SKIP": 60}} aus der Lint-Konfiguration: Quelltext und Breite in px. */
    private static Map<String, Double> badges(Path root) {
        Path config = root == null ? null : root.resolve(VJavaLinter.LINT_CONFIG_FILE);
        Map<String, Double> result = new HashMap<>();
        if (config == null || !Files.isRegularFile(config)) {
            return result;
        }
        try {
            JsonParser.parseString(Files.readString(config)).getAsJsonObject().getAsJsonObject("badges")
                    .entrySet().forEach(e -> result.put(e.getKey(), e.getValue().getAsDouble()));
        } catch (IOException | RuntimeException invalid) {
            result.clear();
        }
        return result;
    }

    /** Übersetzung, die nicht in eine kurze Fläche passt ({@code #2770}). */
    private static void checkBadge(Double width, String target, String where, VJavaAst.TranslateBlock block,
                                   List<VJavaLinter.LintIssue> issues) {
        if (width == null) {
            return;
        }
        String visible = MARKUP.matcher(target).replaceAll("");
        long needed = Math.round(visible.codePointCount(0, visible.length()) * BADGE_CHAR_PX);
        if (needed > width) {
            issues.add(new VJavaLinter.LintIssue(VJavaLinter.Severity.WARNING, "BADGE_OVERFLOW",
                    where + ": '" + visible + "' braucht etwa " + needed + " px, die Badge hat "
                            + Math.round(width) + " px", block.sourceFile(), block.lineNumber()));
        }
    }

    private static boolean flag(Path root, String name) {
        Path config = root == null ? null : root.resolve(VJavaLinter.LINT_CONFIG_FILE);
        if (config == null || !Files.isRegularFile(config)) {
            return false;
        }
        try {
            JsonElement parsed = JsonParser.parseString(Files.readString(config));
            return parsed.isJsonObject() && parsed.getAsJsonObject().has(name)
                    && parsed.getAsJsonObject().get(name).getAsBoolean();
        } catch (IOException | RuntimeException invalid) {
            return false;
        }
    }

    /** US-Datum oder Dollarbetrag unverändert in der Übersetzung ({@code #2746}). */
    private static void checkLocale(String source, String target, String where, VJavaAst.TranslateBlock block,
                                    List<VJavaLinter.LintIssue> issues) {
        Matcher m = DOLLAR_OR_US_DATE.matcher(target);
        while (m.find()) {
            if (source.contains(m.group())) {
                issues.add(new VJavaLinter.LintIssue(VJavaLinter.Severity.WARNING, "LOC_UNCONVERTED_FORMAT",
                        where + ": '" + m.group() + "' steht unverändert in der Übersetzung",
                        block.sourceFile(), block.lineNumber()));
            }
        }
    }

    /** ICU-Ausdruck, dessen Zweige alle gleich lauten ({@code #2787}). */
    private static void checkRedundantIcu(String target, String where, VJavaAst.TranslateBlock block,
                                          List<VJavaLinter.LintIssue> issues) {
        for (IcuMessageExtractor.Expression expression : IcuMessageExtractor.findExpressions(target)) {
            try {
                Object node = IcuMessageCompiler.compile(expression.text(), Locale.ENGLISH).nodes().get(0);
                Map<?, List<IcuMessageCompiler.Node>> cases = null;
                if (node instanceof IcuMessageCompiler.PluralArg plural && plural.exact().isEmpty()) {
                    cases = plural.cases();
                } else if (node instanceof IcuMessageCompiler.SelectArg select) {
                    cases = select.cases();
                }
                if (cases != null && cases.size() > 1
                        && cases.values().stream().map(IcuMessageExtractor::renderPlain).distinct().count() == 1) {
                    issues.add(new VJavaLinter.LintIssue(VJavaLinter.Severity.INFO, "REDUNDANT_ICU_BRANCHES",
                            where + ": alle Zweige von " + expression.text() + " sind gleich",
                            block.sourceFile(), block.lineNumber()));
                }
            } catch (IllegalArgumentException invalid) {
                // Syntaxfehler meldet die ICU-Prüfung selbst.
            }
        }
    }

    private static void lintStatements(List<VJavaAst.Statement> statements, boolean strictI18n,
                                       List<VJavaLinter.LintIssue> issues) {
        for (VJavaAst.Statement stmt : statements) {
            if (stmt instanceof VJavaAst.SayStatement say) {
                checkScripts(say.text(), say.sourceFile(), say.lineNumber(), issues);
            } else if (stmt instanceof VJavaAst.MenuStatement menu) {
                for (VJavaAst.MenuChoice choice : menu.choices()) {
                    checkScripts(choice.text(), choice.sourceFile(), choice.lineNumber(), issues);
                }
            } else if (strictI18n && stmt instanceof VJavaAst.SetVarStatement set && set.expression() != null
                    && WORDY_LITERAL.matcher(set.expression()).find()) {
                issues.add(new VJavaLinter.LintIssue(VJavaLinter.Severity.WARNING, "LOC_CONCAT_ANTIPATTERN",
                        "Satz wird mit '+' zusammengesetzt: " + set.expression()
                                + ". Besser ein ganzer Satz mit Platzhalter, z. B. \"" + suggestion(set.expression())
                                + "\".", set.sourceFile(), set.lineNumber()));
            }
            for (List<VJavaAst.Statement> child : VJavaLinter.childStatementLists(stmt)) {
                lintStatements(child, strictI18n, issues);
            }
        }
    }

    /** Baut aus {@code "a " + x + " b"} den Vorschlag {@code a [x] b}. */
    static String suggestion(String expression) {
        StringBuilder out = new StringBuilder();
        Matcher part = Pattern.compile("\"([^\"]*)\"|([^+\"]+)").matcher(expression);
        while (part.find()) {
            if (part.group(1) != null) {
                out.append(part.group(1));
            } else if (!part.group(2).isBlank()) {
                out.append('[').append(part.group(2).trim()).append(']');
            }
        }
        return out.toString();
    }

    private static List<Pattern> loadGuards(Path root, List<VJavaLinter.LintIssue> issues) {
        List<Pattern> guards = new ArrayList<>(List.of(WAIT_TAG, URL));
        Path config = root == null ? null : root.resolve(VJavaLinter.LINT_CONFIG_FILE);
        if (config == null || !Files.isRegularFile(config)) {
            return guards;
        }
        try {
            JsonElement parsed = JsonParser.parseString(Files.readString(config));
            if (parsed.isJsonObject() && parsed.getAsJsonObject().has("doNotTranslate")) {
                for (JsonElement item : parsed.getAsJsonObject().getAsJsonArray("doNotTranslate")) {
                    guards.add(Pattern.compile(item.getAsString()));
                }
            }
        } catch (IOException | JsonParseException | PatternSyntaxException | ClassCastException ex) {
            issues.add(new VJavaLinter.LintIssue(VJavaLinter.Severity.ERROR, "INVALID_LINT_CONFIG",
                    "doNotTranslate: " + ex.getMessage(), VJavaLinter.LINT_CONFIG_FILE, 1));
        }
        return guards;
    }

    private static Set<String> matches(Pattern pattern, String text) {
        Set<String> found = new LinkedHashSet<>();
        Matcher m = pattern.matcher(text);
        while (m.find()) {
            found.add(m.group());
        }
        return found;
    }

    private static void checkProtected(String source, String target, List<Pattern> guards, String where,
                                       VJavaAst.TranslateBlock block, List<VJavaLinter.LintIssue> issues) {
        List<String> changed = new ArrayList<>();
        // Platzhalter: geänderte Schreibweise ist ein Fehler, fehlende meldet TRANSLATION_PLACEHOLDER_MISMATCH.
        Set<String> targetNames = matches(PLACEHOLDER, target);
        for (String token : matches(PLACEHOLDER, source)) {
            if (!targetNames.contains(token)
                    && targetNames.stream().anyMatch(t -> t.equalsIgnoreCase(token))) {
                changed.add(token);
            }
        }
        for (Pattern guard : guards) {
            for (String token : matches(guard, source)) {
                if (!target.contains(token)) {
                    changed.add(token);
                }
            }
        }
        if (!changed.isEmpty()) {
            issues.add(new VJavaLinter.LintIssue(VJavaLinter.Severity.ERROR, "PROTECTED_TOKEN_CHANGED",
                    where + " verändert geschützte Token: " + String.join(", ", changed),
                    block.sourceFile(), block.lineNumber()));
        }
    }

    private static void checkEdges(String source, String target, String where, VJavaAst.TranslateBlock block,
                                   List<VJavaLinter.LintIssue> issues) {
        if (source.endsWith("\n") != target.endsWith("\n")) {
            issues.add(new VJavaLinter.LintIssue(VJavaLinter.Severity.WARNING, "TRAILING_NEWLINE_MISMATCH",
                    where + ": Zeilenumbruch am Ende nur in " + (target.endsWith("\n") ? "der Übersetzung"
                            : "der Quelle"), block.sourceFile(), block.lineNumber()));
        } else if (Character.isWhitespace(source.charAt(0)) != Character.isWhitespace(target.charAt(0))
                || Character.isWhitespace(source.charAt(source.length() - 1))
                != Character.isWhitespace(target.charAt(target.length() - 1))) {
            issues.add(new VJavaLinter.LintIssue(VJavaLinter.Severity.WARNING, "EDGE_WHITESPACE_MISMATCH",
                    where + ": Leerzeichen am Rand weichen von der Quelle ab",
                    block.sourceFile(), block.lineNumber()));
        }
    }

    private static void checkBidi(String target, String where, String file, int line,
                                  List<VJavaLinter.LintIssue> issues) {
        List<Integer> open = new ArrayList<>();
        boolean rtl = false;
        StringBuilder outside = new StringBuilder(target.length());
        for (int i = 0; i < target.length(); i++) {
            char c = target.charAt(i);
            byte direction = Character.getDirectionality(c);
            rtl |= direction == Character.DIRECTIONALITY_RIGHT_TO_LEFT
                    || direction == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC;
            if (c >= '\u2066' && c <= '\u2068') {
                open.add(i);
            } else if (c == '\u2069') {
                if (open.isEmpty()) {
                    bidiIssue(where + ": PDI ohne öffnendes Isolat an Offset " + i, file, line, issues);
                } else {
                    open.remove(open.size() - 1);
                }
                continue;
            }
            outside.append(open.isEmpty() ? c : ' ');
        }
        for (int offset : open) {
            bidiIssue(where + ": Isolat " + String.format(Locale.ROOT, "U+%04X", (int) target.charAt(offset))
                    + " an Offset " + offset + " wird nicht mit PDI geschlossen", file, line, issues);
        }
        if (rtl) {
            Matcher number = SIGNED_OR_RANGE.matcher(MARKUP.matcher(outside).replaceAll(" "));
            if (number.find()) {
                issues.add(new VJavaLinter.LintIssue(VJavaLinter.Severity.WARNING, "BIDI_UNISOLATED_NUMBER",
                        where + ": '" + number.group() + "' steht ohne LRI…PDI in einem RTL-Satz", file, line));
            }
        }
    }

    private static void bidiIssue(String message, String file, int line, List<VJavaLinter.LintIssue> issues) {
        issues.add(new VJavaLinter.LintIssue(VJavaLinter.Severity.ERROR, "BIDI_ISOLATE_UNBALANCED", message, file,
                line));
    }

    private static void checkScripts(String text, String file, int line, List<VJavaLinter.LintIssue> issues) {
        if (text == null) {
            return;
        }
        for (String word : MARKUP.matcher(text).replaceAll(" ").split("[^\\p{L}\\p{M}]+")) {
            boolean latin = false;
            int foreign = -1;
            for (int cp : word.codePoints().toArray()) {
                Character.UnicodeScript script = Character.UnicodeScript.of(cp);
                latin |= script == Character.UnicodeScript.LATIN;
                if (script == Character.UnicodeScript.CYRILLIC || script == Character.UnicodeScript.GREEK) {
                    foreign = cp;
                }
            }
            if (latin && foreign >= 0) {
                issues.add(new VJavaLinter.LintIssue(VJavaLinter.Severity.WARNING, "MIXED_SCRIPT_HOMOGRAPH",
                        "Wort '" + word + "' mischt Schriftsysteme (" + String.format(Locale.ROOT, "U+%04X", foreign)
                                + ")", file, line));
            }
        }
    }
}
