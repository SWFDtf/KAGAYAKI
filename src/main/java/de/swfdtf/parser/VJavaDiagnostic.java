package de.swfdtf.parser;

import java.util.List;
import java.util.Objects;

/**
 * Strukturierte Diagnose der vJava-Kernsprache (Typprüfung, Modulsystem, Bytecode-Emitter).
 *
 * @param code       maschinenlesbarer Diagnosecode
 * @param severity   Schweregrad
 * @param message    menschenlesbare Meldung
 * @param sourceFile Quelldatei
 * @param line       1-basierte Zeile (0 = unbekannt)
 * @param column     1-basierte Spalte (0 = unbekannt)
 */
public record VJavaDiagnostic(Code code, Severity severity, String message, String sourceFile, int line, int column) {

    /** Diagnosecodes der vJava-Kernsprache. */
    public enum Code {
        /** Zwei Typen lassen sich nicht vereinheitlichen. */
        TYPE_MISMATCH,
        /** Unbekannter Bezeichner. */
        UNKNOWN_SYMBOL,
        /** Unbekannter Typname. */
        UNKNOWN_TYPE,
        /** Unbekanntes Feld eines Records/Structs. */
        UNKNOWN_FIELD,
        /** Feldzugriff auf einen nicht eindeutig bestimmbaren Typ. */
        AMBIGUOUS_FIELD,
        /** Falsche Anzahl an Argumenten oder Typargumenten. */
        ARITY_MISMATCH,
        /** Rekursiver (unendlicher) Typ, Occurs-Check verletzt. */
        INFINITE_TYPE,
        /** Zuweisung an unveränderliche Variable oder Record-Feld. */
        IMMUTABLE_ASSIGNMENT,
        /** {@code match} über einen {@code sealed}-Typ deckt nicht alle Varianten ab. */
        NON_EXHAUSTIVE_MATCH,
        /** {@code await} außerhalb einer {@code async def}. */
        AWAIT_OUTSIDE_ASYNC,
        /** {@code await} an einer nicht unterstützten Position (nur auf Statement-Ebene erlaubt). */
        AWAIT_POSITION,
        /** Doppelt deklariertes Symbol. */
        DUPLICATE_SYMBOL,
        /** Zirkuläre Modulabhängigkeit. */
        CYCLIC_MODULE_IMPORT,
        /** Importiertes Modul existiert nicht. */
        UNKNOWN_MODULE,
        /** Zwei Einheiten deklarieren denselben Modulnamen. */
        DUPLICATE_MODULE,
        /** Zugriff auf ein nicht exportiertes Symbol eines anderen Moduls. */
        SYMBOL_NOT_EXPORTED,
        /** Funktion kann nicht in Bytecode übersetzt werden. */
        UNSUPPORTED_BYTECODE,
        /** Typargument erfüllt eine Trait-Schranke nicht (Meldung nennt die fehlende Trait-Signatur). */
        UNSATISFIED_TYPE_BOUND,
        /** Zugriff auf einen optionalen Typ {@code T?} ohne Null-Prüfung. */
        NULLABLE_DEREF,
        /** {@code @tailrec}-Funktion enthält einen rekursiven Aufruf, der nicht in Endposition steht. */
        INVALID_TAILREC,
        /** {@code impl}-Block lässt eine Pflichtmethode des Traits ohne Default-Implementierung aus. */
        MISSING_TRAIT_METHOD,
        /** Unzulässige Verwendung von Typ-Aliasen, Union-Typen oder Newtypes. */
        INVALID_TYPE_DECLARATION,
        /** {@code ?} in einer Funktion ohne {@code Result}/{@code Option}-Rückgabe ({@code #1057}). */
        INVALID_TRY_OPERATOR,
        /** {@code match}-Zweig, den frühere Zweige vollständig abdecken ({@code #1063}). */
        UNREACHABLE_MATCH_ARM,
        /** Methodenname für einen Typ mehrfach durch {@code extend}/{@code impl} definiert ({@code #1055}). */
        AMBIGUOUS_METHOD,
        /** Tabs und Leerzeichen in der Einrückung gemischt ({@code #5332}). */
        MIXED_INDENTATION,
        /** Ausrückung passt zu keinem offenen Block ({@code #5332}). */
        INCONSISTENT_DEDENT,
        /** {@code @pure}-Funktion schreibt globalen Zustand ({@code #1070}). */
        IMPURE_IN_PURE_FN,
        /** {@code impl} eines fremden Traits für einen fremden Typ ({@code #1112}). */
        ORPHAN_IMPL_FORBIDDEN,
        /** Aufruf mit einem Effekt, den der Aufrufer nicht deklariert ({@code #1113}). */
        UNDECLARED_EFFECT,
        /** Konstante verletzt einen Refinement-Typ ({@code #1114}). */
        REFINEMENT_OUT_OF_RANGE,
        /** Aufruf einer mit {@code @deprecated} markierten Funktion ({@code #1069}). */
        DEPRECATED_SYMBOL,
        /** Kognitive Komplexität einer Funktion überschreitet den Schwellwert ({@code #1167}). */
        HIGH_COGNITIVE_COMPLEXITY
    }

    /** Schweregrad einer Diagnose. */
    public enum Severity {
        /** Fehler: Übersetzung schlägt fehl. */
        ERROR,
        /** Warnung: Übersetzung läuft weiter. */
        WARNING
    }

    /**
     * Normalisiert Pflichtfelder.
     *
     * @param code       Diagnosecode
     * @param severity   Schweregrad
     * @param message    Meldung
     * @param sourceFile Quelldatei
     * @param line       Zeile
     * @param column     Spalte
     */
    public VJavaDiagnostic {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(severity, "severity");
        message = message != null ? message : "";
        sourceFile = sourceFile != null ? sourceFile : "<unknown>";
    }

    /**
     * Erzeugt eine Fehlerdiagnose an einer Quellposition.
     *
     * @param code    Diagnosecode
     * @param message Meldung
     * @param pos     Quellposition (darf {@code null} sein)
     * @return Diagnose
     */
    public static VJavaDiagnostic error(Code code, String message, VJavaCoreAst.Pos pos) {
        return of(code, Severity.ERROR, message, pos);
    }

    /**
     * Erzeugt eine Warnung an einer Quellposition.
     *
     * @param code    Diagnosecode
     * @param message Meldung
     * @param pos     Quellposition (darf {@code null} sein)
     * @return Diagnose
     */
    public static VJavaDiagnostic warning(Code code, String message, VJavaCoreAst.Pos pos) {
        return of(code, Severity.WARNING, message, pos);
    }

    private static VJavaDiagnostic of(Code code, Severity severity, String message, VJavaCoreAst.Pos pos) {
        if (pos == null) {
            return new VJavaDiagnostic(code, severity, message, "<unknown>", 0, 0);
        }
        return new VJavaDiagnostic(code, severity, message, pos.sourceFile(), pos.line(), pos.column());
    }

    /**
     * Prüft, ob die Liste mindestens einen Fehler enthält.
     *
     * @param diagnostics Diagnosen
     * @return {@code true}, wenn ein {@link Severity#ERROR} enthalten ist
     */
    public static boolean hasErrors(List<VJavaDiagnostic> diagnostics) {
        for (VJavaDiagnostic d : diagnostics) {
            if (d.severity() == Severity.ERROR) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String toString() {
        return sourceFile + ":" + line + ":" + column + ": " + severity + " " + code + ": " + message;
    }

    /** Ausnahme, die eine fehlgeschlagene Übersetzung mit allen Diagnosen transportiert. */
    public static final class CompilationFailure extends RuntimeException {
        private static final long serialVersionUID = 1L;

        /** Diagnosen der fehlgeschlagenen Übersetzung. */
        private final transient List<VJavaDiagnostic> diagnostics;

        /**
         * Erzeugt die Ausnahme.
         *
         * @param diagnostics Diagnosen
         */
        public CompilationFailure(List<VJavaDiagnostic> diagnostics) {
            super("vJava-Übersetzung fehlgeschlagen:\n" + joinLines(diagnostics));
            this.diagnostics = List.copyOf(diagnostics);
        }

        /**
         * Liefert die Diagnosen.
         *
         * @return unveränderliche Diagnoseliste
         */
        public List<VJavaDiagnostic> diagnostics() {
            return diagnostics;
        }

        private static String joinLines(List<VJavaDiagnostic> diagnostics) {
            StringBuilder sb = new StringBuilder();
            for (VJavaDiagnostic d : diagnostics) {
                sb.append(d).append('\n');
            }
            return sb.toString();
        }
    }
}
