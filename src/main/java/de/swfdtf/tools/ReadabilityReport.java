package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Flesch-Index je Kapitel (Label) samt den fünf schwersten Dialogzeilen ({@code #2792}), deutsch nach Amstad.
 *
 * <p>Aufruf: {@code ReadabilityReport <projekt> de|en [<translate-sprache>]}.</p>
 */
public final class ReadabilityReport {

    private static final Pattern WORD = Pattern.compile("\\p{L}[\\p{L}\\p{M}'’-]*");
    private static final Pattern VOWELS = Pattern.compile("[aeiouyäöü]+");
    private static final Pattern SENTENCE_END = Pattern.compile("[.!?…]+");

    /**
     * Eine bewertete Zeile.
     *
     * @param text  Dialogtext ohne Tags
     * @param score Flesch-Index, höher ist leichter
     */
    public record Line(String text, double score) {
    }

    /**
     * Ergebnis eines Kapitels.
     *
     * @param label   Labelname
     * @param score   Flesch-Index über alle Zeilen
     * @param hardest bis zu fünf Zeilen, die schwerste zuerst
     */
    public record Chapter(String label, double score, List<Line> hardest) {
    }

    private ReadabilityReport() {
    }

    /**
     * Bewertet ein Projekt.
     *
     * @param project  Projekt
     * @param german   deutsche Formel, sonst englische
     * @param language Name des {@code translate}-Blocks oder leer für den Quelltext
     * @return Kapitel mit Text, in Skriptreihenfolge
     */
    public static List<Chapter> analyze(VJavaAst.ProjectAst project, boolean german, String language) {
        Map<String, String> translations = new HashMap<>();
        project.translations().stream().filter(b -> b.language().equals(language)).forEach(
                b -> b.entries().forEach(e -> translations.put(e.originalText(), e.translatedText())));
        List<Chapter> chapters = new ArrayList<>();
        for (VJavaAst.LabelNode label : project.labels().values()) {
            List<String> texts = new ArrayList<>();
            SayStatements.walk(label.statements(), statement -> {
                if (statement instanceof VJavaAst.SayStatement say) {
                    String text = language.isEmpty() ? say.text() : translations.get(say.text());
                    if (text != null) {
                        texts.add(ScriptWordCountAnalyzer.stripRichTextTags(text));
                    }
                }
            });
            int[] total = new int[3];
            List<Line> lines = new ArrayList<>();
            for (String text : texts) {
                int[] counts = count(text);
                if (counts[0] > 0) {
                    lines.add(new Line(text, score(counts, german)));
                    for (int i = 0; i < 3; i++) {
                        total[i] += counts[i];
                    }
                }
            }
            if (!lines.isEmpty()) {
                lines.sort(Comparator.comparingDouble(Line::score));
                chapters.add(new Chapter(label.name(), score(total, german),
                        List.copyOf(lines.subList(0, Math.min(5, lines.size())))));
            }
        }
        return chapters;
    }

    /** Wörter, Sätze, Silben. */
    private static int[] count(String text) {
        int[] counts = new int[3];
        for (String sentence : SENTENCE_END.split(text)) {
            var words = WORD.matcher(sentence);
            int before = counts[0];
            while (words.find()) {
                counts[0]++;
                counts[2] += syllables(words.group());
            }
            counts[1] += counts[0] > before ? 1 : 0;
        }
        return counts;
    }

    /** Silben als Vokalgruppen, mindestens eine. */
    private static int syllables(String word) {
        var vowels = VOWELS.matcher(word.toLowerCase(Locale.ROOT));
        int n = 0;
        while (vowels.find()) {
            n++;
        }
        return Math.max(1, n);
    }

    private static double score(int[] counts, boolean german) {
        double perSentence = (double) counts[0] / counts[1];
        double perWord = (double) counts[2] / counts[0];
        return german ? 180 - perSentence - 58.5 * perWord : 206.835 - 1.015 * perSentence - 84.6 * perWord;
    }

    /**
     * Kommandozeile.
     *
     * @param args siehe Klassenbeschreibung
     * @throws IOException wenn das Projekt nicht lesbar ist
     */
    public static void main(String[] args) throws IOException {
        if (args.length < 2 || args.length > 3) {
            System.err.println("Aufruf: ReadabilityReport <projekt> de|en [<translate-sprache>]");
            System.exit(2);
        }
        for (Chapter chapter : analyze(ProjectScanner.scan(Path.of(args[0])), args[1].equals("de"),
                args.length == 3 ? args[2] : "")) {
            System.out.printf(Locale.ROOT, "%s: %.0f%n", chapter.label(), chapter.score());
            chapter.hardest().forEach(l -> System.out.printf(Locale.ROOT, "  %.0f  %s%n", l.score(), l.text()));
        }
    }
}
