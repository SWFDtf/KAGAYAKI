package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Erzeugt SMT-LIB-Obligationen (Logik {@code QF_LIA}) für Indexgrenzen {@code arr[i]} einer Schleife über
 * {@code lo <= i < hi} (Ziel {@code #1202}, Teil 1).
 *
 * <p>Die Obligation ist beweisbar, wenn ihre Negation unerfüllbar ist: es gibt kein {@code i} mit
 * {@code lo <= i < hi}, für das {@code 0 <= i < len} verletzt ist. Ein Modell des Solvers ist das Gegenbeispiel.
 * Der Compiler nutzt die Ergebnisse noch nicht, um Bounds-Checks zu entfernen; dafür fehlt die Integration in die
 * Kontrollfluss-IR. Ein Solver ist nicht eingebunden; die Ausgabe wird extern (etwa mit {@code z3 -in}) geprüft.
 */
final class SmtBoundsObligation {

    private SmtBoundsObligation() {
    }

    /**
     * Ergebnis eines Solverlaufs.
     */
    enum Verdict {
        /** Die Negation ist unerfüllbar, der Index liegt immer innerhalb der Grenzen. */
        PROVEN,
        /** Ein Gegenbeispiel existiert. */
        COUNTEREXAMPLE,
        /** Der Solver hat weder {@code sat} noch {@code unsat} gemeldet. */
        UNKNOWN
    }

    /**
     * Erzeugt das SMT-LIB-Skript der Obligation.
     *
     * @param declarations Deklarationen freier Konstanten, etwa {@code (declare-const n Int)}
     * @param assumptions Annahmen als SMT-Terme, etwa {@code (>= n 0)}
     * @param lower untere Schleifengrenze als SMT-Term (einschließend)
     * @param upper obere Schleifengrenze als SMT-Term (ausschließend)
     * @param length Länge des indizierten Arrays als SMT-Term
     * @return vollständiges Skript mit {@code check-sat} und {@code get-model}
     */
    static String script(List<String> declarations, List<String> assumptions, String lower, String upper,
                         String length) {
        List<String> lines = new ArrayList<>();
        lines.add("(set-logic QF_LIA)");
        lines.addAll(declarations);
        lines.add("(declare-const i Int)");
        for (String assumption : assumptions) {
            lines.add("(assert " + assumption + ")");
        }
        lines.add(String.format(Locale.ROOT, "(assert (and (<= %s i) (< i %s)))", lower, upper));
        lines.add(String.format(Locale.ROOT, "(assert (not (and (<= 0 i) (< i %s))))", length));
        lines.add("(check-sat)");
        lines.add("(get-model)");
        return String.join("\n", lines) + "\n";
    }

    /**
     * Ordnet die erste Zeile der Solver-Ausgabe einem Ergebnis zu.
     *
     * @param solverOutput Ausgabe des Solvers
     * @return Ergebnis
     */
    static Verdict verdictOf(String solverOutput) {
        String first = solverOutput.lines().map(String::strip).filter(line -> !line.isEmpty())
                .findFirst().orElse("");
        return switch (first) {
            case "unsat" -> Verdict.PROVEN;
            case "sat" -> Verdict.COUNTEREXAMPLE;
            default -> Verdict.UNKNOWN;
        };
    }
}
