package de.swfdtf.lsp;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Barrierefreie Diagnosetexte für Screenreader ({@code #5382}).
 *
 * <p>Jede Diagnose wird als ein eigenständiger Satz mit Schweregrad, Position und Meldung ausgegeben. Symbole wie
 * Pfeile, Warnzeichen oder Emojis entfernt {@link #plain(String)}, damit die Vorlese-Software keine Zeichen
 * ansagt, die sie nicht verständlich ausspricht. Die Zusammenfassung pro Datei nennt zuerst die Anzahl und danach
 * die Aufteilung nach Schweregrad.</p>
 *
 * <p>Die Klasse prüft nur den Text. Ein tatsächlicher Screenreader-Lauf ist hier nicht möglich.</p>
 */
final class AccessibleDiagnostics {

    private AccessibleDiagnostics() {
    }

    /**
     * Beschreibt eine einzelne Diagnose als vollständigen Satz.
     *
     * @param diagnostic Diagnose mit 1-basierter Zeile und Spalte
     * @return Satz wie {@code Fehler in Zeile 3, Spalte 1: Meldung.}
     */
    static String describe(AnalysisDatabase.Diagnostic diagnostic) {
        Objects.requireNonNull(diagnostic, "diagnostic must not be null");
        return severityWord(diagnostic.severity()) + " in Zeile " + diagnostic.line() + ", Spalte "
                + diagnostic.column() + ": " + plain(diagnostic.message()) + ".";
    }

    /**
     * Fasst die Diagnosen einer Datei in einem Satz zusammen.
     *
     * @param fileName    Dateiname ohne Pfad
     * @param diagnostics Diagnosen der Datei
     * @return Zusammenfassung, etwa {@code Datei main.vjava: 3 Probleme, davon 1 Fehler und 2 Warnungen.}
     */
    static String fileSummary(String fileName, List<AnalysisDatabase.Diagnostic> diagnostics) {
        Objects.requireNonNull(fileName, "fileName must not be null");
        Objects.requireNonNull(diagnostics, "diagnostics must not be null");
        if (diagnostics.isEmpty()) {
            return "Datei " + plain(fileName) + ": keine Probleme.";
        }
        int errors = 0;
        int warnings = 0;
        int hints = 0;
        for (AnalysisDatabase.Diagnostic d : diagnostics) {
            switch (d.severity()) {
                case ERROR -> errors++;
                case WARNING -> warnings++;
                default -> hints++;
            }
        }
        return String.format(Locale.ROOT, "Datei %s: %d %s, davon %d %s, %d %s und %d %s.", plain(fileName),
                diagnostics.size(), diagnostics.size() == 1 ? "Problem" : "Probleme",
                errors, "Fehler", warnings, warnings == 1 ? "Warnung" : "Warnungen",
                hints, hints == 1 ? "Hinweis" : "Hinweise");
    }

    /**
     * Entfernt Zeichen, die Vorlese-Software nicht sinnvoll ausspricht, und fasst Leerraum zusammen.
     *
     * @param text Rohtext
     * @return Text nur aus Buchstaben, Ziffern und einfacher Interpunktion
     */
    static String plain(String text) {
        Objects.requireNonNull(text, "text must not be null");
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isLetterOrDigit(c) || ".,:;!?()-'\"".indexOf(c) >= 0) {
                out.append(c);
            } else if (Character.isWhitespace(c) || c == '_' || c == '/' || c == '`' || c == '\u00a0') {
                out.append(' ');
            }
        }
        return out.toString().replaceAll("\\s+", " ").strip();
    }

    private static String severityWord(AnalysisDatabase.Severity severity) {
        return switch (severity) {
            case ERROR -> "Fehler";
            case WARNING -> "Warnung";
            default -> "Hinweis";
        };
    }
}
