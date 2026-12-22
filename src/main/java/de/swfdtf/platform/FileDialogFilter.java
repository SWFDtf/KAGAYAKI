package de.swfdtf.platform;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Dateifilter für Öffnen- und Speichern-Dialoge ({@code #5454}, {@code #5453}).
 *
 * @param description Beschreibung im Dialog, z. B. {@code vJava-Skripte}
 * @param patterns    Glob-Muster der Form {@code *.endung}
 */
public record FileDialogFilter(String description, List<String> patterns) {

    /** Filter für vJava-Skripte ({@code *.vjava}). */
    public static final FileDialogFilter VJAVA = new FileDialogFilter("vJava-Skripte", List.of("*.vjava"));

    /** Prüft die Angaben und kopiert die Muster. */
    public FileDialogFilter {
        Objects.requireNonNull(description, "description");
        patterns = List.copyOf(patterns);
        if (patterns.isEmpty()) {
            throw new IllegalArgumentException("Mindestens ein Muster erforderlich");
        }
        for (String p : patterns) {
            if (!p.startsWith("*.") || p.length() < 3 || p.indexOf(' ') >= 0) {
                throw new IllegalArgumentException("Muster muss die Form *.endung haben: " + p);
            }
        }
    }

    /**
     * Liefert die Endungen ohne Stern und Punkt in Kleinbuchstaben.
     *
     * @return z. B. {@code [vjava]}
     */
    public List<String> extensions() {
        return patterns.stream().map(p -> p.substring(2).toLowerCase(Locale.ROOT)).toList();
    }

    /**
     * Prüft, ob ein Dateiname zum Filter passt (ohne Beachtung der Groß- und Kleinschreibung).
     *
     * @param fileName Dateiname
     * @return {@code true} bei Übereinstimmung
     */
    public boolean accepts(String fileName) {
        String lower = fileName.toLowerCase(Locale.ROOT);
        return extensions().stream().anyMatch(e -> lower.endsWith("." + e));
    }
}
