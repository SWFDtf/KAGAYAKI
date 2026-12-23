package de.swfdtf.lsp;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.TreeSet;
import java.util.function.Function;

/**
 * Planung der Workspace-Diagnosen ({@code workspace/diagnostic}, {@code #5361}). Geöffnete Dokumente kommen vor allen
 * anderen Dateien, in der Reihenfolge, in der sie geöffnet wurden; die übrigen Dateien folgen alphabetisch. Jede
 * berechnete Datei wird sofort an einen Empfänger gemeldet, damit der Server ab der ersten Datei Teilergebnisse
 * streamen kann.
 */
final class WorkspaceDiagnosticScheduler {

    /**
     * Diagnosen einer Datei.
     *
     * @param uri         Dokument-URI
     * @param diagnostics Diagnosen der Datei
     */
    record FileReport(String uri, List<AnalysisDatabase.Diagnostic> diagnostics) {
    }

    /** Empfänger der Teilergebnisse; darf Ein-/Ausgabefehler weiterreichen. */
    @FunctionalInterface
    interface Sink {
        /**
         * Nimmt das Ergebnis einer Datei entgegen, sobald es berechnet ist.
         *
         * @param report Ergebnis der Datei
         * @throws IOException bei Übertragungsfehlern
         */
        void accept(FileReport report) throws IOException;
    }

    private WorkspaceDiagnosticScheduler() {
    }

    /**
     * Bestimmt die Berechnungsreihenfolge.
     *
     * @param files      alle Dateien des Arbeitsbereichs
     * @param openInOrder geöffnete Dokumente in Öffnungsreihenfolge
     * @return geöffnete Dateien zuerst, danach die übrigen alphabetisch; jede Datei genau einmal
     */
    static List<String> order(Collection<String> files, Collection<String> openInOrder) {
        TreeSet<String> rest = new TreeSet<>(files);
        List<String> out = new ArrayList<>(files.size());
        for (String uri : openInOrder) {
            if (rest.remove(uri)) {
                out.add(uri);
            }
        }
        out.addAll(rest);
        return out;
    }

    /**
     * Berechnet die Dateien in der gegebenen Reihenfolge und meldet jede sofort an den Empfänger.
     *
     * @param ordered Reihenfolge aus {@link #order(Collection, Collection)}
     * @param compute Berechnung der Diagnosen je Datei
     * @param sink    Empfänger der Teilergebnisse
     * @return alle Ergebnisse in der Reihenfolge der Berechnung
     * @throws IOException wenn der Empfänger scheitert; die Berechnung endet dann
     */
    static List<FileReport> run(List<String> ordered, Function<String, List<AnalysisDatabase.Diagnostic>> compute,
                                Sink sink) throws IOException {
        List<FileReport> out = new ArrayList<>(ordered.size());
        for (String uri : ordered) {
            FileReport report = new FileReport(uri, compute.apply(uri));
            sink.accept(report);
            out.add(report);
        }
        return out;
    }
}
