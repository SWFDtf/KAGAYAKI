package de.swfdtf.lsp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Stil- und Lesbarkeitshinweise für Dialoge ({@code #5319}): Satzlänge, Wortwiederholung im Absatz und
 * Flesch-Index (deutsch nach Amstad, sonst englisch). Alle Befunde sind Hinweise.
 */
final class ProseStyleAnalyzer {

    /** Diagnosecode der Wortwiederholung. */
    static final String REPETITION = "STYLE_REPETITION";
    /** Diagnosecode eines langen Satzes. */
    static final String LONG_SENTENCE = "STYLE_LONG_SENTENCE";
    /** Diagnosecode schwerer Lesbarkeit. */
    static final String READABILITY = "STYLE_READABILITY";

    private static final int MAX_SENTENCE_WORDS = 30;
    private static final int MIN_INDEX_WORDS = 20;
    private static final double MIN_INDEX = 30;

    private static final Pattern SENTENCE = Pattern.compile("[^.!?…]+");
    private static final Pattern VOWELS = Pattern.compile("[aeiouyäöü]+");
    private static final Set<String> STOPWORDS = Set.of(
            "aber", "alle", "auch", "dann", "dass", "dein", "deine", "denn", "dich", "diese", "doch", "eine", "einen",
            "einem", "einer", "eines", "haben", "habe", "hast", "ihre", "immer", "jetzt", "kann", "mein", "meine",
            "mich", "nach", "nicht", "noch", "oder", "schon", "sehr", "sein", "seine", "sich", "sind", "über", "wenn",
            "wird", "with", "that", "this", "have", "from", "they", "your", "what", "there", "would", "about", "just",
            "then", "them", "will", "been", "were");

    private ProseStyleAnalyzer() {
    }

    /**
     * Analysiert Textzeilen.
     *
     * @param lines          Dialog- und Erzählzeilen
     * @param sourceLanguage Sprache außerhalb von {@code translate}-Blöcken
     * @return Hinweise
     */
    static List<AnalysisDatabase.Diagnostic> analyze(List<DialogueLines.Line> lines, String sourceLanguage) {
        Map<Integer, List<DialogueLines.Line>> paragraphs = new LinkedHashMap<>();
        lines.forEach(l -> paragraphs.computeIfAbsent(l.paragraph(), k -> new ArrayList<>()).add(l));
        List<AnalysisDatabase.Diagnostic> out = new ArrayList<>();
        for (List<DialogueLines.Line> paragraph : paragraphs.values()) {
            repetitions(paragraph, out);
            boolean german = language(paragraph.get(0), sourceLanguage).startsWith("de");
            int words = 0;
            int sentences = 0;
            int syllables = 0;
            for (DialogueLines.Line line : paragraph) {
                Matcher m = SENTENCE.matcher(line.text());
                while (m.find()) {
                    Matcher w = DialogueLines.WORD.matcher(m.group());
                    int count = 0;
                    while (w.find()) {
                        count++;
                        syllables += syllables(w.group());
                    }
                    if (count > MAX_SENTENCE_WORDS) {
                        out.add(hint(LONG_SENTENCE, "Langer Satz: " + count + " Wörter", line.line(),
                                line.column() + m.start()));
                    }
                    words += count;
                    sentences += count > 0 ? 1 : 0;
                }
            }
            if (words >= MIN_INDEX_WORDS) {
                double index = readability((double) words / sentences, (double) syllables / words, german);
                if (index < MIN_INDEX) {
                    DialogueLines.Line first = paragraph.get(0);
                    out.add(hint(READABILITY, "Schwer lesbar: Flesch-Index " + Math.round(index), first.line(),
                            first.column()));
                }
            }
        }
        return out;
    }

    private static String language(DialogueLines.Line line, String sourceLanguage) {
        return line.language().isEmpty() ? sourceLanguage : line.language();
    }

    /**
     * Flesch-Index.
     *
     * @param wordsPerSentence mittlere Satzlänge
     * @param syllablesPerWord mittlere Silbenzahl
     * @param german           deutsche Formel nach Amstad
     * @return Index, höher ist leichter
     */
    static double readability(double wordsPerSentence, double syllablesPerWord, boolean german) {
        return german ? 180 - wordsPerSentence - 58.5 * syllablesPerWord
                : 206.835 - 1.015 * wordsPerSentence - 84.6 * syllablesPerWord;
    }

    private static int syllables(String word) {
        Matcher m = VOWELS.matcher(word.toLowerCase(Locale.ROOT));
        int n = 0;
        while (m.find()) {
            n++;
        }
        return Math.max(1, n);
    }

    private static void repetitions(List<DialogueLines.Line> paragraph, List<AnalysisDatabase.Diagnostic> out) {
        Map<String, Integer> counts = new HashMap<>();
        String previous = "";
        int run = 0;
        for (DialogueLines.Line line : paragraph) {
            for (DialogueLines.Word word : DialogueLines.words(line)) {
                String key = word.text().toLowerCase(Locale.ROOT);
                run = key.equals(previous) ? run + 1 : 1;
                previous = key;
                boolean content = key.length() >= 4 && !STOPWORDS.contains(key);
                int count = counts.merge(key, 1, Integer::sum);
                if (content && count == 3 || !content && run == 3) {
                    out.add(hint(REPETITION, "Wortwiederholung: „" + word.text() + "“ dreimal im Absatz",
                            word.line(), word.column()));
                }
            }
        }
    }

    private static AnalysisDatabase.Diagnostic hint(String code, String message, int line, int column) {
        return new AnalysisDatabase.Diagnostic(AnalysisDatabase.Severity.HINT, code, message, line + 1, column + 1);
    }
}
