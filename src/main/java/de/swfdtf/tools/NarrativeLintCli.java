package de.swfdtf.tools;

import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Kommandozeilen-Einstieg des Narrative-Linters ({@code #4250}), genutzt vom Gradle-Task {@code checkNarrative}.
 *
 * <p>Exitcodes: {@code 0} ohne Fehler (Warnungen sind erlaubt), {@code 1} mit mindestens einem Fehler,
 * {@code 2} bei Aufrufs- oder Lesefehlern.</p>
 */
public final class NarrativeLintCli {

    /** Exitcode ohne Fehler. */
    public static final int EXIT_OK = 0;
    /** Exitcode bei mindestens einem Fehler. */
    public static final int EXIT_ERRORS = 1;
    /** Exitcode bei Aufrufs- oder Lesefehlern. */
    public static final int EXIT_USAGE = 2;

    /** Nicht instanziierbar. */
    private NarrativeLintCli() {
    }

    /**
     * Führt den Linter aus und schreibt Diagnosen samt Zusammenfassung.
     *
     * @param args    genau ein Argument: Projektverzeichnis
     * @param out     Ausgabe für Diagnosen und Zusammenfassung
     * @param err     Ausgabe für Aufrufs- und Lesefehler
     * @return Exitcode, siehe Klassenbeschreibung
     */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        if (args == null || args.length != 1) {
            err.println("Aufruf: NarrativeLintCli <projektverzeichnis>");
            return EXIT_USAGE;
        }
        Path root = Path.of(args[0]).toAbsolutePath().normalize();
        if (!Files.isDirectory(root)) {
            err.println("Projektverzeichnis nicht gefunden: " + root);
            return EXIT_USAGE;
        }
        NarrativeLinter.Report report;
        try {
            report = NarrativeLinter.lint(root);
        } catch (RuntimeException ex) {
            err.println("Narrative lint abgebrochen: " + ex.getMessage());
            return EXIT_USAGE;
        }
        for (NarrativeLinter.Diagnostic d : report.diagnostics()) {
            out.println("[" + d.severity() + "] " + d.code() + " " + d.sourceFile() + ":" + d.lineNumber()
                    + ": " + d.message());
        }
        out.println(report.summary());
        return report.hasErrors() ? EXIT_ERRORS : EXIT_OK;
    }

    /**
     * Startpunkt für {@code java -cp … de.swfdtf.tools.NarrativeLintCli <projektverzeichnis>}.
     *
     * @param args Projektverzeichnis
     */
    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }
}
