package de.swfdtf.tools;

import java.util.List;
import java.util.Objects;

/**
 * Positionsgenaue Diagnose des VJava-Werkzeugs (Lint, Compiler, Export).
 *
 * <p>Gemeinsamer Datentyp für {@link DiagnosticRenderer}, {@link SarifExporter} und {@link VJavaLintEngine}.
 *
 * @param code     Diagnosecode, etwa {@code VJ0001} aus dem {@link DiagnosticCatalog}
 * @param ruleId   Regelkennung für Konfiguration und Unterdrückung, etwa {@code unused}
 * @param severity Schweregrad
 * @param message  menschenlesbare Meldung
 * @param file     Dateipfad, projektrelativ mit {@code /} als Trenner
 * @param span     betroffener Bereich in der Datei
 * @param notes    zusätzliche Hinweise (als {@code note:}-Zeilen ausgegeben)
 * @param helps    Lösungsvorschläge (als {@code help:}-Zeilen ausgegeben)
 */
public record VJavaDiagnostic(
        String code,
        String ruleId,
        VJavaLinter.Severity severity,
        String message,
        String file,
        Span span,
        List<String> notes,
        List<String> helps) {

    /**
     * Prüft Pflichtfelder und kopiert die Hinweislisten.
     *
     * @param code     Diagnosecode
     * @param ruleId   Regelkennung
     * @param severity Schweregrad
     * @param message  Meldung
     * @param file     Dateipfad
     * @param span     Bereich
     * @param notes    Hinweise
     * @param helps    Lösungsvorschläge
     */
    public VJavaDiagnostic {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(ruleId, "ruleId");
        Objects.requireNonNull(severity, "severity");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(span, "span");
        notes = notes == null ? List.of() : List.copyOf(notes);
        helps = helps == null ? List.of() : List.copyOf(helps);
    }

    /**
     * Position im Quelltext. Zeilen und Spalten sind 1-basiert, das Ende ist inklusiv.
     *
     * @param startLine   erste betroffene Zeile
     * @param startColumn erste betroffene Spalte
     * @param endLine     letzte betroffene Zeile
     * @param endColumn   letzte betroffene Spalte (inklusiv)
     */
    public record Span(int startLine, int startColumn, int endLine, int endColumn) {

        /**
         * Prüft, dass die Spanne innerhalb der Datei beginnt und nicht rückwärts verläuft.
         *
         * @throws IllegalArgumentException bei ungültigen Positionen
         */
        public Span {
            if (startLine < 1 || startColumn < 1 || endColumn < 1 || endLine < startLine
                    || (endLine == startLine && endColumn < startColumn)) {
                throw new IllegalArgumentException("Ungültige Spanne: " + startLine + ":" + startColumn
                        + "-" + endLine + ":" + endColumn);
            }
        }

        /**
         * Liefert eine Ein-Zeichen-Spanne am Zeilenanfang.
         *
         * @param line 1-basierte Zeile
         * @return Spanne auf Spalte 1
         */
        public static Span line(int line) {
            return new Span(line, 1, line, 1);
        }
    }
}
