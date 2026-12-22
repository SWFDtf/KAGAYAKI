package de.swfdtf.lsp;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rechtschreibprüfung nur für Dialog- und Erzähltext ({@code #5318}) mit Hunspell-Wörterbüchern je Sprache und einem
 * Projekt-Wörterbuch. Namen deklarierter Variablen und Charaktere gelten nie als Tippfehler.
 */
final class DialogueSpellChecker {

    /** Diagnosecode für ein unbekanntes Wort. */
    static final String CODE = "SPELL_UNKNOWN_WORD";

    private static final Pattern DECLARED =
            Pattern.compile("(?m)^\\s*(?:default\\s+|define\\s+|\\$\\s*|let\\s+|var\\s+)([A-Za-z_][\\w.]*)");

    private final Map<String, HunspellDictionary> dictionaries;
    private final Set<String> projectWords;
    private final String sourceLanguage;

    /**
     * Erzeugt den Prüfer.
     *
     * @param dictionaries   Wörterbuch je Sprache
     * @param projectWords   Wörter des Projekt-Wörterbuchs
     * @param sourceLanguage Sprache der Texte außerhalb von {@code translate}-Blöcken
     */
    DialogueSpellChecker(Map<String, HunspellDictionary> dictionaries, Set<String> projectWords,
                         String sourceLanguage) {
        this.dictionaries = Map.copyOf(dictionaries);
        this.projectWords = Set.copyOf(projectWords);
        this.sourceLanguage = sourceLanguage;
    }

    /**
     * Sammelt die Namen, die ein Skript als Variablen oder Definitionen einführt (auch Teile von {@code a.b}).
     *
     * @param script Skripttext
     * @return Namen
     */
    static Set<String> declaredNames(String script) {
        Set<String> out = new HashSet<>();
        Matcher m = DECLARED.matcher(script);
        while (m.find()) {
            out.add(m.group(1));
            out.addAll(List.of(m.group(1).split("\\.")));
        }
        return out;
    }

    /**
     * Prüft Textzeilen.
     *
     * @param lines Dialog- und Erzählzeilen
     * @param names Variablen- und Charakternamen des Projekts
     * @return Diagnosen; Sprachen ohne Wörterbuch werden übersprungen
     */
    List<AnalysisDatabase.Diagnostic> check(List<DialogueLines.Line> lines, Set<String> names) {
        List<AnalysisDatabase.Diagnostic> out = new ArrayList<>();
        for (DialogueLines.Line line : lines) {
            String language = line.language().isEmpty() ? sourceLanguage : line.language();
            HunspellDictionary dictionary = dictionaries.get(language);
            if (dictionary == null) {
                continue;
            }
            for (DialogueLines.Word word : DialogueLines.words(line)) {
                if (!accepted(word.text(), dictionary, names)) {
                    out.add(new AnalysisDatabase.Diagnostic(AnalysisDatabase.Severity.WARNING, CODE,
                            "Unbekanntes Wort (" + language + "): " + word.text(), word.line() + 1,
                            word.column() + 1));
                }
            }
        }
        return out;
    }

    private boolean accepted(String word, HunspellDictionary dictionary, Set<String> names) {
        for (String v : HunspellDictionary.variants(word)) {
            if (names.contains(v) || projectWords.contains(v)) {
                return true;
            }
        }
        if (dictionary.contains(word)) {
            return true;
        }
        if (word.indexOf('-') < 0) {
            return false;
        }
        for (String part : word.split("-")) {
            if (!accepted(part, dictionary, names)) {
                return false;
            }
        }
        return true;
    }
}
