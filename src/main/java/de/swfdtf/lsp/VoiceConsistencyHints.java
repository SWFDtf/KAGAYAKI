package de.swfdtf.lsp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Hinweise zur Stimmkonsistenz ({@code #5320}). Regeln stehen als Kommentare direkt über der Charakter-Definition:
 *
 * <pre>
 * # @voice siezt immer
 * # @voice duzt immer
 * # @voice endet "nya"
 * # @voice nie "okay"
 * define butler = Character("Butler")
 * </pre>
 */
final class VoiceConsistencyHints {

    /** Diagnosecode der falschen Anrede. */
    static final String ADDRESS = "VOICE_ADDRESS";
    /** Diagnosecode der fehlenden Satzendung. */
    static final String ENDING = "VOICE_ENDING";
    /** Diagnosecode eines ausgeschlossenen Wortes. */
    static final String FORBIDDEN = "VOICE_FORBIDDEN";

    /**
     * Eine Sprachregel.
     *
     * @param kind  {@code siezt}, {@code duzt}, {@code endet} oder {@code nie}
     * @param value Wort bei {@code endet} und {@code nie}, sonst leer
     */
    record Rule(String kind, String value) {
    }

    private static final Pattern RULE = Pattern.compile(
            "^(?:#|///)\\s*@voice\\s+(?:(siezt|duzt)(?:\\s+immer)?|(endet|nie)\\s+\"([^\"]+)\")\\s*$");
    private static final Set<String> INFORMAL = Set.of(
            "du", "dich", "dir", "dein", "deine", "deinen", "deinem", "deiner", "deines");
    private static final Set<String> FORMAL = Set.of(
            "Sie", "Ihnen", "Ihr", "Ihre", "Ihren", "Ihrem", "Ihrer", "Ihres");
    private static final Pattern SENTENCE = Pattern.compile("[^.!?…]+");

    private VoiceConsistencyHints() {
    }

    /**
     * Liest die Regeln über den Charakter-Definitionen einer Datei.
     *
     * @param idx Datei-Index
     * @return Regeln je Charakter
     */
    static Map<String, List<Rule>> rules(FileTokenIndex idx) {
        Map<String, List<Rule>> out = new HashMap<>();
        for (FileTokenIndex.Decl d : idx.decls()) {
            if (!d.kind().equals("character")) {
                continue;
            }
            for (int l = d.line() - 1; l >= 0; l--) {
                String text = idx.line(l).trim();
                if (!text.startsWith("#") && !text.startsWith("///")) {
                    break;
                }
                Matcher m = RULE.matcher(text);
                if (m.matches()) {
                    Rule rule = m.group(1) != null ? new Rule(m.group(1), "") : new Rule(m.group(2), m.group(3));
                    out.computeIfAbsent(d.name(), k -> new ArrayList<>()).add(rule);
                }
            }
        }
        return out;
    }

    /**
     * Prüft die Zeilen der Charaktere mit Regeln (nur Ausgangssprache).
     *
     * @param lines Dialogzeilen
     * @param rules Regeln je Charakter
     * @return Hinweise
     */
    static List<AnalysisDatabase.Diagnostic> check(List<DialogueLines.Line> lines, Map<String, List<Rule>> rules) {
        List<AnalysisDatabase.Diagnostic> out = new ArrayList<>();
        for (DialogueLines.Line line : lines) {
            if (!line.language().isEmpty()) {
                continue;
            }
            for (Rule rule : rules.getOrDefault(line.speaker(), List.of())) {
                apply(line, rule, out);
            }
        }
        return out;
    }

    private static void apply(DialogueLines.Line line, Rule rule, List<AnalysisDatabase.Diagnostic> out) {
        String who = "„" + line.speaker() + "“";
        if (rule.kind().equals("endet")) {
            Matcher m = SENTENCE.matcher(line.text());
            while (m.find()) {
                String sentence = m.group().stripTrailing();
                if (!sentence.isBlank() && !sentence.toLowerCase(Locale.ROOT)
                        .endsWith(rule.value().toLowerCase(Locale.ROOT))) {
                    out.add(hint(ENDING, who + " beendet Sätze mit „" + rule.value() + "“", line.line(),
                            line.column() + m.start()));
                }
            }
            return;
        }
        for (DialogueLines.Word word : DialogueLines.words(line)) {
            String lower = word.text().toLowerCase(Locale.ROOT);
            if (rule.kind().equals("siezt") && INFORMAL.contains(lower)) {
                out.add(hint(ADDRESS, who + " siezt immer, hier steht „" + word.text() + "“", word.line(),
                        word.column()));
            } else if (rule.kind().equals("duzt") && FORMAL.contains(word.text())
                    && !startsSentence(line.text(), word.column() - line.column())) {
                out.add(hint(ADDRESS, who + " duzt immer, hier steht „" + word.text() + "“", word.line(),
                        word.column()));
            } else if (rule.kind().equals("nie") && lower.equals(rule.value().toLowerCase(Locale.ROOT))) {
                out.add(hint(FORBIDDEN, who + " sagt nie „" + rule.value() + "“", word.line(), word.column()));
            }
        }
    }

    private static boolean startsSentence(String text, int at) {
        String before = text.substring(0, at).stripTrailing();
        return before.isEmpty() || ".!?…:„\"".indexOf(before.charAt(before.length() - 1)) >= 0;
    }

    private static AnalysisDatabase.Diagnostic hint(String code, String message, int line, int column) {
        return new AnalysisDatabase.Diagnostic(AnalysisDatabase.Severity.HINT, code, message, line + 1, column + 1);
    }
}
