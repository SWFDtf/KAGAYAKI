package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Prüft Dialogtexte gegen eine {@code .kagdict}-Wortliste ({@code #1375}).
 *
 * <p>Format je Zeile (Leerzeilen und Zeilen mit {@code #} werden ignoriert):</p>
 * <ul>
 *   <li>{@code variant <Schreibweise> -> <Kanonisch>}: falsche Schreibweise, Auto-Fix ersetzt sie.</li>
 *   <li>{@code forbid <Wort>}: verbotener Anachronismus oder Begriff, ohne Auto-Fix, Groß-/Kleinschreibung
 *       egal.</li>
 * </ul>
 * <p>Treffer nur an Wortgrenzen, damit etwa {@code KAGAYAKIs} nicht eigenständig gewertet wird.</p>
 */
public final class KagdictChecker {

    private static final Pattern VARIANT_LINE = Pattern.compile("^variant\\s+(\\S.*?)\\s+->\\s+(\\S.*)$");
    private static final Pattern FORBID_LINE = Pattern.compile("^forbid\\s+(\\S.*)$");

    private final Map<String, String> variants;
    private final List<String> forbidden;

    private KagdictChecker(Map<String, String> variants, List<String> forbidden) {
        this.variants = variants;
        this.forbidden = forbidden;
    }

    /**
     * Stilwarnung mit Position (1-basiert) und optionalem Ersatztext.
     *
     * @param line        Zeile im Dialogtext (1-basiert)
     * @param column      Spalte im Dialogtext (1-basiert)
     * @param found       gefundener Text
     * @param message     Warntext
     * @param replacement Ersatz für den Auto-Fix, {@code null} wenn es keinen gibt
     */
    public record Finding(int line, int column, String found, String message, String replacement) {
    }

    /**
     * Liest eine Wortliste.
     *
     * @param dictionary Inhalt der {@code .kagdict}-Datei
     * @return Prüfer
     * @throws IllegalArgumentException bei einer unbekannten oder fehlerhaften Zeile
     */
    public static KagdictChecker parse(String dictionary) {
        Objects.requireNonNull(dictionary, "dictionary");
        Map<String, String> variants = new LinkedHashMap<>();
        List<String> forbidden = new ArrayList<>();
        int number = 0;
        for (String raw : dictionary.split("\\R")) {
            number++;
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            Matcher variant = VARIANT_LINE.matcher(line);
            Matcher forbid = FORBID_LINE.matcher(line);
            if (variant.matches()) {
                variants.put(variant.group(1), variant.group(2));
            } else if (forbid.matches()) {
                forbidden.add(forbid.group(1));
            } else {
                throw new IllegalArgumentException("Zeile " + number + " nicht lesbar: " + line);
            }
        }
        return new KagdictChecker(variants, List.copyOf(forbidden));
    }

    /**
     * Prüft einen Text.
     *
     * @param text Dialogtext
     * @return Warnungen in Textreihenfolge
     */
    public List<Finding> check(String text) {
        Objects.requireNonNull(text, "text");
        List<Finding> findings = new ArrayList<>();
        for (Map.Entry<String, String> entry : variants.entrySet()) {
            Matcher m = wordPattern(Pattern.quote(entry.getKey()), false).matcher(text);
            while (m.find()) {
                String message = "Schreibweise '" + entry.getKey() + "' statt '" + entry.getValue() + "'";
                findings.add(positioned(text, m.start(), m.group(), message, entry.getValue()));
            }
        }
        for (String word : forbidden) {
            Matcher m = wordPattern(Pattern.quote(word), true).matcher(text);
            while (m.find()) {
                findings.add(positioned(text, m.start(), m.group(), "Verbotener Begriff '" + word + "'", null));
            }
        }
        findings.sort((a, b) -> a.line() != b.line() ? Integer.compare(a.line(), b.line())
                : Integer.compare(a.column(), b.column()));
        return List.copyOf(findings);
    }

    /**
     * Wendet alle Auto-Fixes an. Die Ersetzungen laufen von hinten nach vorn, damit sich die Positionen davor
     * nicht verschieben.
     *
     * @param text     Originaltext
     * @param findings Ergebnis von {@link #check(String)} für denselben Text
     * @return korrigierter Text
     */
    public static String autoFix(String text, List<Finding> findings) {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(findings, "findings");
        String result = text;
        for (int i = findings.size() - 1; i >= 0; i--) {
            Finding f = findings.get(i);
            if (f.replacement() != null) {
                int start = offsetOf(text, f.line(), f.column());
                result = result.substring(0, start) + f.replacement() + result.substring(start + f.found().length());
            }
        }
        return result;
    }

    private static Pattern wordPattern(String quoted, boolean caseInsensitive) {
        int flags = caseInsensitive ? Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE : 0;
        return Pattern.compile("(?<![\\p{L}\\p{N}])" + quoted + "(?![\\p{L}\\p{N}])", flags);
    }

    private static Finding positioned(String text, int offset, String found, String message, String replacement) {
        int line = 1;
        int lineStart = 0;
        for (int i = 0; i < offset; i++) {
            if (text.charAt(i) == '\n') {
                line++;
                lineStart = i + 1;
            }
        }
        return new Finding(line, offset - lineStart + 1, found, message, replacement);
    }

    private static int offsetOf(String text, int line, int column) {
        int current = 1;
        int index = 0;
        while (current < line) {
            index = text.indexOf('\n', index) + 1;
            current++;
        }
        return index + column - 1;
    }
}
