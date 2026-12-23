package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Kontextbezogene Plattformhinweise für Videoreferenzen im vJava-Quelltext ({@code #5572}).
 *
 * <p>Erkannt werden Dateinamen in String-Literalen, deren Endung im Browser nicht zuverlässig abspielbar ist
 * ({@code .mkv}, {@code .avi}, {@code .wmv}, {@code .flv}, {@code .mov}). Die Prüfung ist eine textuelle
 * Heuristik: sie kennt weder den Codec innerhalb des Containers noch die Zielplattform im Detail.</p>
 */
public final class PlatformCodecHints {

    /**
     * Hinweis zu einer Fundstelle.
     *
     * @param file      Anzeigename der Datei
     * @param line      Zeilennummer ab 1
     * @param extension gefundene Dateiendung
     * @param message   Hinweistext
     */
    public record Hint(String file, int line, String extension, String message) {
    }

    private static final Pattern NON_WEB_VIDEO = Pattern.compile(
            "\"[^\"\\\\]*\\.(mkv|avi|wmv|flv|mov)\"", Pattern.CASE_INSENSITIVE);

    private PlatformCodecHints() {
    }

    /**
     * Sucht nicht webfähige Videoreferenzen in einem Quelltext.
     *
     * @param fileName Anzeigename der Datei für die Hinweise
     * @param source   vollständiger Quelltext
     * @return Hinweise in Zeilenreihenfolge, leer wenn keine Referenz gefunden wurde
     */
    public static List<Hint> scanSource(String fileName, String source) {
        Objects.requireNonNull(fileName, "fileName");
        Objects.requireNonNull(source, "source");
        List<Hint> hints = new ArrayList<>();
        String[] lines = source.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            Matcher matcher = NON_WEB_VIDEO.matcher(lines[i]);
            while (matcher.find()) {
                String extension = matcher.group(1).toLowerCase(Locale.ROOT);
                hints.add(new Hint(fileName, i + 1, extension,
                        "Videoformat ." + extension + " wird im Web nicht unterstützt; "
                                + "WebM oder MP4 (H.264) verwenden"));
            }
        }
        return hints;
    }
}
