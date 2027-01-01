package de.swfdtf.tools;

import de.swfdtf.graphics.UnicodeLineBreaker;
import de.swfdtf.parser.IcuMessageCompiler;
import de.swfdtf.parser.IcuMessageExtractor;
import de.swfdtf.parser.VJavaAst;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Text-Schnappschüsse der Übersetzungen ({@code #2710}): Umbruch bei fester Breite und ICU-Ausgaben für
 * Beispielwerte. Ändert sich eine Regel, zeigt {@link #diff} die betroffenen Zeilen.
 */
public final class LocSnapshotSuite {

    private static final int[] COUNTS = {0, 1, 2, 5};

    private LocSnapshotSuite() {
    }

    /**
     * Hält Umbruch und ICU-Ausgaben eines Projekts fest.
     *
     * @param project Projekt
     * @param columns Zeilenbreite in Zeichen
     * @return eine Zeile je Übersetzung und Beispielwert
     */
    public static List<String> snapshot(VJavaAst.ProjectAst project, int columns) {
        List<String> out = new ArrayList<>();
        for (VJavaAst.TranslateBlock block : project.translations()) {
            for (VJavaAst.TranslateEntry entry : block.entries()) {
                for (int count : COUNTS) {
                    String text = resolve(entry.translatedText(), block.language(), count);
                    String lines = String.join("|", UnicodeLineBreaker.wrap(text, columns,
                            s -> s.codePointCount(0, s.length())));
                    String row = block.language() + " " + block.id() + " " + entry.originalText() + " => " + lines;
                    if (text.equals(entry.translatedText())) {
                        out.add(row.replace("\n", "\\n"));
                        break;
                    }
                    out.add((row + " (n=" + count + ")").replace("\n", "\\n"));
                }
            }
        }
        return out;
    }

    private static String resolve(String text, String language, int count) {
        String result = text;
        for (IcuMessageExtractor.Expression expression : IcuMessageExtractor.findExpressions(text)) {
            try {
                IcuMessageCompiler.CompiledMessage message = IcuMessageCompiler.compile(expression.text(),
                        language.startsWith("en") ? Locale.ENGLISH : Locale.GERMAN);
                Map<String, Object> args = new LinkedHashMap<>();
                message.argumentTypes().forEach((name, type) ->
                        args.put(name, type == IcuMessageCompiler.ArgType.NUMBER ? count : "other"));
                result = result.replace(expression.text(), message.format(args));
            } catch (IllegalArgumentException invalid) {
                return text;
            }
        }
        return result;
    }

    /**
     * Vergleicht zwei Schnappschüsse.
     *
     * @param expected gespeicherter Schnappschuss
     * @param actual aktueller Schnappschuss
     * @return {@code -} entfallene und {@code +} neue Zeilen, leer bei Gleichstand
     */
    public static List<String> diff(List<String> expected, List<String> actual) {
        List<String> out = new ArrayList<>();
        expected.stream().filter(line -> !actual.contains(line)).forEach(line -> out.add("- " + line));
        actual.stream().filter(line -> !expected.contains(line)).forEach(line -> out.add("+ " + line));
        return out;
    }
}
