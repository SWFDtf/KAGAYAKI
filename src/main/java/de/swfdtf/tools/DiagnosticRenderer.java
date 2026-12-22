package de.swfdtf.tools;

import java.util.List;
import java.util.function.Function;

/**
 * Rendert {@link VJavaDiagnostic}s als Terminal-Text im Stil von {@code rustc}: Kopfzeile, Code-Ausschnitt,
 * Unterstreichung ({@code ^}) bei einzeiligen Spannen, Randmarkierung ({@code /} und {@code |}) bei mehrzeiligen
 * Spannen sowie {@code = note:}- und {@code = help:}-Zeilen.
 *
 * <p>Farben sind optional über ANSI-Sequenzen; ohne Farbe ist die Ausgabe reiner Text.
 */
public final class DiagnosticRenderer {

    private static final String RESET = "\u001b[0m";
    private static final String BOLD = "\u001b[1m";
    private static final String RED = "\u001b[1;31m";
    private static final String YELLOW = "\u001b[1;33m";
    private static final String CYAN = "\u001b[1;36m";
    private static final String BLUE = "\u001b[1;34m";

    private DiagnosticRenderer() {
    }

    /**
     * Rendert eine Diagnose.
     *
     * @param diagnostic Diagnose
     * @param lines      Zeilen der Quelldatei; Zeile 1 ist der erste Eintrag, fehlende Zeilen erscheinen leer
     * @param color      {@code true} für ANSI-Farben
     * @return mehrzeiliger Text mit abschließendem Zeilenumbruch
     */
    public static String render(VJavaDiagnostic diagnostic, List<String> lines, boolean color) {
        VJavaDiagnostic.Span span = diagnostic.span();
        int width = String.valueOf(span.endLine()).length();
        String pad = " ".repeat(width);
        String accent = paint(severityColor(diagnostic.severity()), color);
        StringBuilder out = new StringBuilder();
        out.append(accent).append(paint(BOLD, color)).append(severityLabel(diagnostic.severity()))
                .append('[').append(diagnostic.code()).append("]:")
                .append(paint(RESET, color)).append(' ')
                .append(paint(BOLD, color)).append(diagnostic.message()).append(paint(RESET, color)).append('\n');
        out.append(pad).append(" --> ").append(diagnostic.file()).append(':').append(span.startLine())
                .append(':').append(span.startColumn()).append('\n');
        out.append(pad).append(" |\n");
        if (span.startLine() == span.endLine()) {
            appendSingleLine(out, span, lines, width, accent, color);
        } else {
            appendMultiLine(out, span, lines, width, accent, color);
        }
        for (String note : diagnostic.notes()) {
            out.append(pad).append(" = ").append(paint(CYAN, color)).append("note")
                    .append(paint(RESET, color)).append(": ").append(note).append('\n');
        }
        for (String help : diagnostic.helps()) {
            out.append(pad).append(" = ").append(paint(BLUE, color)).append("help")
                    .append(paint(RESET, color)).append(": ").append(help).append('\n');
        }
        return out.toString();
    }

    /**
     * Rendert mehrere Diagnosen mit einer Zusammenfassung am Ende.
     *
     * @param diagnostics  Diagnosen in Ausgabereihenfolge
     * @param sourceLoader liefert die Zeilen einer Datei (projektrelativer Pfad)
     * @param color        {@code true} für ANSI-Farben
     * @return vollständiger Text inklusive Zusammenfassung
     */
    public static String renderAll(List<VJavaDiagnostic> diagnostics, Function<String, List<String>> sourceLoader,
                                   boolean color) {
        StringBuilder out = new StringBuilder();
        int errors = 0;
        int warnings = 0;
        for (VJavaDiagnostic d : diagnostics) {
            out.append(render(d, sourceLoader.apply(d.file()), color)).append('\n');
            if (d.severity() == VJavaLinter.Severity.ERROR) {
                errors++;
            } else if (d.severity() == VJavaLinter.Severity.WARNING) {
                warnings++;
            }
        }
        out.append(errors).append(" Fehler, ").append(warnings).append(" Warnungen\n");
        return out.toString();
    }

    private static void appendSingleLine(StringBuilder out, VJavaDiagnostic.Span span, List<String> lines, int width,
                                         String accent, boolean color) {
        String text = lineText(lines, span.startLine());
        out.append(lineNumber(span.startLine(), width)).append(" | ").append(text).append('\n');
        int from = span.startColumn();
        int to = Math.min(span.endColumn(), Math.max(from, text.length()));
        int length = Math.max(1, to - from + 1);
        out.append(" ".repeat(width)).append(" | ").append(" ".repeat(from - 1))
                .append(accent).append("^".repeat(length)).append(paint(RESET, color)).append('\n');
    }

    private static void appendMultiLine(StringBuilder out, VJavaDiagnostic.Span span, List<String> lines, int width,
                                        String accent, boolean color) {
        for (int line = span.startLine(); line <= span.endLine(); line++) {
            String marker = line == span.startLine() ? "/" : "|";
            out.append(lineNumber(line, width)).append(" | ").append(marker).append(' ')
                    .append(lineText(lines, line)).append('\n');
        }
        out.append(" ".repeat(width)).append(" | |").append("_".repeat(span.endColumn()))
                .append(accent).append('^').append(paint(RESET, color)).append('\n');
    }

    private static String lineText(List<String> lines, int oneBased) {
        if (oneBased < 1 || oneBased > lines.size()) {
            return "";
        }
        return lines.get(oneBased - 1);
    }

    private static String lineNumber(int line, int width) {
        String number = String.valueOf(line);
        return " ".repeat(width - number.length()) + number;
    }

    private static String severityLabel(VJavaLinter.Severity severity) {
        return switch (severity) {
            case ERROR -> "error";
            case WARNING -> "warning";
            case INFO -> "info";
        };
    }

    private static String severityColor(VJavaLinter.Severity severity) {
        return switch (severity) {
            case ERROR -> RED;
            case WARNING -> YELLOW;
            case INFO -> CYAN;
        };
    }

    private static String paint(String sequence, boolean color) {
        return color ? sequence : "";
    }
}
